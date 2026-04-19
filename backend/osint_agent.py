"""
OSINT Agent powered by Claude Sonnet 4.5 via emergentintegrations.

The agent runs a 5-step pipeline:
  1. Plan search queries from a target
  2. Collect data (simulated public endpoints, replaceable with real HTTP)
  3. Extract entities
  4. Correlate matches
  5. Generate a structured report

All LLM calls go through emergentintegrations.LlmChat so the universal
EMERGENT_LLM_KEY works out of the box.
"""
from __future__ import annotations

import json
import logging
import os
import re
import uuid
from dataclasses import dataclass
from typing import Any, Dict, List, Optional

import httpx
from emergentintegrations.llm.chat import LlmChat, UserMessage

logger = logging.getLogger(__name__)

MODEL_PROVIDER = "anthropic"
MODEL_NAME = "claude-sonnet-4-5-20250929"

# ---------------------------------------------------------------------------
# Target classification
# ---------------------------------------------------------------------------
EMAIL_RE = re.compile(r"^[^@\s]+@[^@\s]+\.[^@\s]+$")
DOMAIN_RE = re.compile(r"^(?!-)[A-Za-z0-9-]{1,63}(\.[A-Za-z0-9-]{1,63})+$")
USERNAME_RE = re.compile(r"^[A-Za-z0-9_.-]{2,32}$")


def classify_target(target: str) -> str:
    target = target.strip()
    if EMAIL_RE.match(target):
        return "email"
    if DOMAIN_RE.match(target):
        return "domain"
    if USERNAME_RE.match(target) and " " not in target:
        return "username"
    return "name"


# ---------------------------------------------------------------------------
# Data collection layer (simulated – replaceable by real HTTP fetchers)
# ---------------------------------------------------------------------------
SOCIAL_PLATFORMS = [
    ("GitHub", "https://github.com/{}"),
    ("Twitter/X", "https://x.com/{}"),
    ("Reddit", "https://www.reddit.com/user/{}"),
    ("Instagram", "https://www.instagram.com/{}"),
    ("Mastodon", "https://mastodon.social/@{}"),
    ("Keybase", "https://keybase.io/{}"),
]


async def _probe(url: str, timeout: float = 4.0) -> Dict[str, Any]:
    """Issue a HEAD/GET and report observable signals (no scraping)."""
    try:
        async with httpx.AsyncClient(
            timeout=timeout,
            follow_redirects=True,
            headers={"User-Agent": "StrykerOSINT/1.0 (+research)"},
        ) as client:
            r = await client.get(url)
            return {
                "url": url,
                "status": r.status_code,
                "final_url": str(r.url),
                "bytes": len(r.content or b""),
                "title": _extract_title(r.text) if r.text else None,
            }
    except Exception as exc:  # pragma: no cover - network
        return {"url": url, "status": None, "error": str(exc.__class__.__name__)}


def _extract_title(html: str) -> Optional[str]:
    m = re.search(r"<title[^>]*>(.*?)</title>", html, re.IGNORECASE | re.DOTALL)
    if not m:
        return None
    return re.sub(r"\s+", " ", m.group(1)).strip()[:140]


async def collect_public_signals(target: str, kind: str) -> List[Dict[str, Any]]:
    """Collect lightweight, legal signals. For emails/domains/names we only
    build search-engine queries; for usernames we probe public profile URLs."""
    signals: List[Dict[str, Any]] = []

    if kind == "username":
        for label, tmpl in SOCIAL_PLATFORMS:
            signals.append({
                "source": label,
                "kind": "profile_probe",
                **(await _probe(tmpl.format(target))),
            })

    # Always add search-engine queries so the agent has textual anchors.
    queries = _search_queries(target, kind)
    for q in queries:
        signals.append({
            "source": "search",
            "kind": "query",
            "query": q,
            "engines": [
                f"https://duckduckgo.com/?q={httpx.QueryParams({'q': q})['q']}",
                f"https://www.google.com/search?q={httpx.QueryParams({'q': q})['q']}",
            ],
        })

    return signals


def _search_queries(target: str, kind: str) -> List[str]:
    t = target.strip()
    if kind == "email":
        local = t.split("@")[0]
        return [f'"{t}"', f'"{local}" leak', f'"{t}" site:pastebin.com']
    if kind == "domain":
        return [f'site:{t}', f'"{t}" whois', f'"{t}" dns', f'"{t}" breach']
    if kind == "username":
        return [f'"{t}"', f'"{t}" github', f'"{t}" reddit', f'"{t}" blog']
    return [f'"{t}"', f'"{t}" linkedin', f'"{t}" cv', f'"{t}" interview']


# ---------------------------------------------------------------------------
# LLM agent reasoning steps
# ---------------------------------------------------------------------------
def _extract_json(text: str) -> Any:
    """Extract the first JSON object/array found in ``text``."""
    text = text.strip()
    # Fenced code block
    m = re.search(r"```(?:json)?\s*(\{.*?\}|\[.*?\])\s*```", text, re.DOTALL)
    if m:
        text = m.group(1)
    # Fallback: first brace to last brace
    start = min(
        [i for i in (text.find("{"), text.find("[")) if i != -1] or [0]
    )
    end = max(text.rfind("}"), text.rfind("]"))
    if start >= 0 and end > start:
        text = text[start : end + 1]
    return json.loads(text)


async def _llm(session_id: str, system: str, user: str) -> str:
    api_key = os.environ.get("EMERGENT_LLM_KEY")
    if not api_key:
        raise RuntimeError("EMERGENT_LLM_KEY is not set")
    chat = LlmChat(
        api_key=api_key,
        session_id=session_id,
        system_message=system,
    ).with_model(MODEL_PROVIDER, MODEL_NAME)
    return await chat.send_message(UserMessage(text=user))


SYSTEM_PLANNER = (
    "You are an OSINT planner. Produce only JSON. "
    "Output a JSON object with key 'queries' listing 4-6 concise, high-signal "
    "search queries tailored to the target kind (username/email/domain/name). "
    "Include one pivot query and one breach/leak query. No prose."
)

SYSTEM_EXTRACTOR = (
    "You extract structured entities from raw OSINT signals. Output only JSON "
    "with keys: possible_profiles (list of {platform,url,username,confidence}), "
    "mentions (list of {text,source,url}), entities (list of "
    "{type,value,confidence}). confidence is one of verified|likely|unverified."
)

SYSTEM_REPORTER = (
    "You are a senior OSINT analyst. Given a target and structured findings, "
    "write a concise factual report as JSON with keys: "
    "executive_summary (string, <= 120 words), "
    "possible_profiles (list of {platform,url,username,confidence}), "
    "public_mentions (list of {text,source,url}), "
    "correlated_data (list of {fact,evidence,confidence}), "
    "confidence_level (one of low|medium|high with 1-sentence rationale), "
    "sources (list of urls used). "
    "Use only information present in the input. Never fabricate. "
    "Mark every item with confidence verified|likely|unverified."
)


@dataclass
class OsintRunResult:
    scan_id: str
    target: str
    kind: str
    plan: List[str]
    raw_signals: List[Dict[str, Any]]
    extracted: Dict[str, Any]
    report: Dict[str, Any]


async def run_osint(target: str) -> OsintRunResult:
    scan_id = str(uuid.uuid4())
    kind = classify_target(target)
    logger.info("OSINT start id=%s target=%s kind=%s", scan_id, target, kind)

    # 1. Plan
    plan_raw = await _llm(
        session_id=f"osint-plan-{scan_id}",
        system=SYSTEM_PLANNER,
        user=json.dumps({"target": target, "kind": kind}),
    )
    try:
        plan_obj = _extract_json(plan_raw)
        plan: List[str] = list(plan_obj.get("queries", []))[:6]
    except Exception:
        plan = _search_queries(target, kind)

    # 2. Collect
    signals = await collect_public_signals(target, kind)
    # Attach LLM-planned queries as extra signals so the extractor sees them.
    for q in plan:
        signals.append({"source": "planner", "kind": "query", "query": q})

    # 3. Extract
    extract_raw = await _llm(
        session_id=f"osint-extract-{scan_id}",
        system=SYSTEM_EXTRACTOR,
        user=json.dumps({"target": target, "kind": kind, "signals": signals}),
    )
    try:
        extracted = _extract_json(extract_raw)
    except Exception as exc:
        logger.warning("extractor JSON parse failed: %s", exc)
        extracted = {"possible_profiles": [], "mentions": [], "entities": []}

    # 4. Correlate + 5. Report (done in a single call for efficiency)
    report_raw = await _llm(
        session_id=f"osint-report-{scan_id}",
        system=SYSTEM_REPORTER,
        user=json.dumps({
            "target": target,
            "kind": kind,
            "plan": plan,
            "signals": signals,
            "extracted": extracted,
        }),
    )
    try:
        report = _extract_json(report_raw)
    except Exception as exc:
        logger.warning("reporter JSON parse failed: %s", exc)
        report = {
            "executive_summary": (
                f"Automated analysis for '{target}' produced no structured "
                "output. Treat all findings as unverified."
            ),
            "possible_profiles": extracted.get("possible_profiles", []),
            "public_mentions": extracted.get("mentions", []),
            "correlated_data": [],
            "confidence_level": "low – parser fallback",
            "sources": [s.get("url") or s.get("query") for s in signals if s.get("url") or s.get("query")],
        }

    return OsintRunResult(
        scan_id=scan_id,
        target=target,
        kind=kind,
        plan=plan,
        raw_signals=signals,
        extracted=extracted,
        report=report,
    )


# ---------------------------------------------------------------------------
# Markdown export
# ---------------------------------------------------------------------------
def report_to_markdown(target: str, kind: str, report: Dict[str, Any]) -> str:
    def tag(c: Optional[str]) -> str:
        c = (c or "unverified").lower()
        return {"verified": "[VERIFIED]", "likely": "[LIKELY]"}.get(c, "[UNVERIFIED]")

    lines: List[str] = []
    lines.append(f"# OSINT Report — {target}")
    lines.append(f"_Target kind: **{kind}**_\n")
    lines.append("## Executive Summary")
    lines.append(report.get("executive_summary", "").strip() or "_No summary._")
    lines.append("")

    lines.append("## Possible Profiles")
    profiles = report.get("possible_profiles") or []
    if not profiles:
        lines.append("_None identified._")
    for p in profiles:
        lines.append(
            f"- {tag(p.get('confidence'))} **{p.get('platform','?')}** — "
            f"`{p.get('username','?')}` → {p.get('url','-')}"
        )
    lines.append("")

    lines.append("## Public Mentions")
    mentions = report.get("public_mentions") or []
    if not mentions:
        lines.append("_None identified._")
    for m in mentions:
        lines.append(
            f"- *{m.get('source','?')}* — {m.get('text','').strip()[:200]} "
            f"({m.get('url','-')})"
        )
    lines.append("")

    lines.append("## Correlated Data")
    corr = report.get("correlated_data") or []
    if not corr:
        lines.append("_None._")
    for c in corr:
        lines.append(
            f"- {tag(c.get('confidence'))} {c.get('fact','').strip()} — "
            f"evidence: {c.get('evidence','').strip()}"
        )
    lines.append("")

    lines.append("## Confidence Level")
    lines.append(str(report.get("confidence_level", "low")))
    lines.append("")

    lines.append("## Sources")
    for s in report.get("sources") or []:
        lines.append(f"- {s}")

    return "\n".join(lines) + "\n"
