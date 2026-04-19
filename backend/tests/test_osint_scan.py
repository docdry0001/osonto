"""OSINT scan end-to-end tests – create, fetch, export, delete, history."""
import pytest


class TestOsintScan:
    """Runs a real Claude Sonnet 4.5 scan end-to-end and reuses the id."""

    scan_id: str = ""

    def test_scan_empty_target_rejected(self, api_client, base_url):
        r = api_client.post(
            f"{base_url}/api/osint/scan", json={"target": ""}, timeout=30
        )
        assert r.status_code in (400, 422), r.text

    def test_scan_creates_report(self, api_client, base_url):
        # Real LLM run — allow up to 3 minutes.
        r = api_client.post(
            f"{base_url}/api/osint/scan",
            json={"target": "torvalds"},
            timeout=180,
        )
        assert r.status_code == 200, r.text
        data = r.json()

        # Top-level contract
        for key in ("id", "target", "kind", "created_at", "plan", "report"):
            assert key in data, f"missing key: {key}"
        assert data["target"] == "torvalds"
        assert data["kind"] == "username"
        assert isinstance(data["plan"], list) and len(data["plan"]) >= 1
        assert "_id" not in data, "MongoDB _id must not leak"

        # Report contract
        rep = data["report"]
        for key in (
            "executive_summary",
            "possible_profiles",
            "public_mentions",
            "correlated_data",
            "confidence_level",
            "sources",
        ):
            assert key in rep, f"report missing: {key}"
        assert isinstance(rep["executive_summary"], str)
        assert rep["executive_summary"].strip(), "executive_summary is empty"

        TestOsintScan.scan_id = data["id"]

    def test_history_contains_scan(self, api_client, base_url):
        assert TestOsintScan.scan_id, "scan_id not set by previous test"
        r = api_client.get(f"{base_url}/api/osint/history", timeout=30)
        assert r.status_code == 200, r.text
        rows = r.json()
        assert isinstance(rows, list) and len(rows) >= 1
        ids = [row["id"] for row in rows]
        assert TestOsintScan.scan_id in ids
        for row in rows:
            assert "_id" not in row

    def test_get_scan_by_id(self, api_client, base_url):
        assert TestOsintScan.scan_id
        r = api_client.get(
            f"{base_url}/api/osint/scan/{TestOsintScan.scan_id}", timeout=30
        )
        assert r.status_code == 200, r.text
        data = r.json()
        assert data["id"] == TestOsintScan.scan_id
        assert "_id" not in data
        assert data["report"]["executive_summary"]

    def test_get_scan_unknown_id_404(self, api_client, base_url):
        r = api_client.get(
            f"{base_url}/api/osint/scan/not-a-real-id-xyz", timeout=15
        )
        assert r.status_code == 404

    def test_export_markdown(self, api_client, base_url):
        assert TestOsintScan.scan_id
        r = api_client.get(
            f"{base_url}/api/osint/export/{TestOsintScan.scan_id}", timeout=30
        )
        assert r.status_code == 200, r.text
        md = r.text
        assert "# OSINT Report" in md
        assert "## Executive Summary" in md
        assert "## Possible Profiles" in md
        assert "## Confidence Level" in md
        assert "text/markdown" in r.headers.get("content-type", "")

    def test_export_unknown_id_404(self, api_client, base_url):
        r = api_client.get(
            f"{base_url}/api/osint/export/not-a-real-id-xyz", timeout=15
        )
        assert r.status_code == 404

    def test_delete_and_then_404(self, api_client, base_url):
        assert TestOsintScan.scan_id
        r = api_client.delete(
            f"{base_url}/api/osint/scan/{TestOsintScan.scan_id}", timeout=15
        )
        assert r.status_code == 200, r.text
        assert r.json() == {"deleted": 1}

        r2 = api_client.get(
            f"{base_url}/api/osint/scan/{TestOsintScan.scan_id}", timeout=15
        )
        assert r2.status_code == 404
