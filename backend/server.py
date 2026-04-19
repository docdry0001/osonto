from fastapi import FastAPI, APIRouter, HTTPException
from fastapi.responses import PlainTextResponse
from dotenv import load_dotenv
from starlette.middleware.cors import CORSMiddleware
from motor.motor_asyncio import AsyncIOMotorClient
import os
import logging
from pathlib import Path
from pydantic import BaseModel, Field
from typing import Any, Dict, List, Optional
import uuid
from datetime import datetime, timezone

from osint_agent import run_osint, report_to_markdown, classify_target


ROOT_DIR = Path(__file__).parent
load_dotenv(ROOT_DIR / '.env')

mongo_url = os.environ['MONGO_URL']
client = AsyncIOMotorClient(mongo_url)
db = client[os.environ['DB_NAME']]

app = FastAPI(title="Stryker-Modern API")
api_router = APIRouter(prefix="/api")


# ---------------------------------------------------------------------------
# Baseline
# ---------------------------------------------------------------------------
class StatusCheck(BaseModel):
    id: str = Field(default_factory=lambda: str(uuid.uuid4()))
    client_name: str
    timestamp: datetime = Field(default_factory=lambda: datetime.now(timezone.utc))


class StatusCheckCreate(BaseModel):
    client_name: str


@api_router.get("/")
async def root():
    return {"message": "Stryker-Modern API", "status": "ok"}


@api_router.post("/status", response_model=StatusCheck)
async def create_status_check(input: StatusCheckCreate):
    status_obj = StatusCheck(**input.dict())
    await db.status_checks.insert_one(status_obj.dict())
    return status_obj


@api_router.get("/status", response_model=List[StatusCheck])
async def get_status_checks():
    rows = await db.status_checks.find({}, {"_id": 0}).to_list(1000)
    return [StatusCheck(**r) for r in rows]


# ---------------------------------------------------------------------------
# OSINT
# ---------------------------------------------------------------------------
class OsintScanRequest(BaseModel):
    target: str = Field(..., min_length=1, max_length=256)


class OsintScanSummary(BaseModel):
    id: str
    target: str
    kind: str
    created_at: datetime
    confidence_level: Optional[str] = None


class OsintScanResponse(BaseModel):
    id: str
    target: str
    kind: str
    created_at: datetime
    plan: List[str]
    report: Dict[str, Any]
    raw_signals: List[Dict[str, Any]]
    extracted: Dict[str, Any]


@api_router.post("/osint/classify")
async def osint_classify(payload: OsintScanRequest):
    return {"target": payload.target, "kind": classify_target(payload.target)}


@api_router.post("/osint/scan", response_model=OsintScanResponse)
async def osint_scan(payload: OsintScanRequest):
    target = payload.target.strip()
    if not target:
        raise HTTPException(status_code=400, detail="target must not be empty")
    try:
        result = await run_osint(target)
    except Exception as exc:
        logger.exception("OSINT run failed")
        raise HTTPException(status_code=502, detail=f"OSINT agent error: {exc.__class__.__name__}")

    doc = {
        "id": result.scan_id,
        "target": result.target,
        "kind": result.kind,
        "created_at": datetime.now(timezone.utc),
        "plan": result.plan,
        "raw_signals": result.raw_signals,
        "extracted": result.extracted,
        "report": result.report,
    }
    await db.osint_scans.insert_one(doc.copy())
    doc.pop("_id", None)
    return OsintScanResponse(**doc)


@api_router.get("/osint/history", response_model=List[OsintScanSummary])
async def osint_history(limit: int = 50):
    cursor = db.osint_scans.find(
        {}, {"_id": 0, "id": 1, "target": 1, "kind": 1, "created_at": 1, "report.confidence_level": 1}
    ).sort("created_at", -1).limit(max(1, min(limit, 200)))
    out: List[OsintScanSummary] = []
    async for row in cursor:
        conf = None
        if isinstance(row.get("report"), dict):
            conf = row["report"].get("confidence_level")
        out.append(OsintScanSummary(
            id=row["id"],
            target=row["target"],
            kind=row["kind"],
            created_at=row["created_at"],
            confidence_level=conf,
        ))
    return out


@api_router.get("/osint/scan/{scan_id}", response_model=OsintScanResponse)
async def osint_get(scan_id: str):
    row = await db.osint_scans.find_one({"id": scan_id}, {"_id": 0})
    if not row:
        raise HTTPException(status_code=404, detail="scan not found")
    return OsintScanResponse(**row)


@api_router.get("/osint/export/{scan_id}", response_class=PlainTextResponse)
async def osint_export(scan_id: str):
    row = await db.osint_scans.find_one({"id": scan_id}, {"_id": 0})
    if not row:
        raise HTTPException(status_code=404, detail="scan not found")
    md = report_to_markdown(row["target"], row["kind"], row.get("report", {}))
    return PlainTextResponse(content=md, media_type="text/markdown")


@api_router.delete("/osint/scan/{scan_id}")
async def osint_delete(scan_id: str):
    res = await db.osint_scans.delete_one({"id": scan_id})
    return {"deleted": res.deleted_count}


# ---------------------------------------------------------------------------
# Wiring
# ---------------------------------------------------------------------------
app.include_router(api_router)

app.add_middleware(
    CORSMiddleware,
    allow_credentials=True,
    allow_origins=["*"],
    allow_methods=["*"],
    allow_headers=["*"],
)

logging.basicConfig(
    level=logging.INFO,
    format='%(asctime)s - %(name)s - %(levelname)s - %(message)s',
)
logger = logging.getLogger(__name__)


@app.on_event("shutdown")
async def shutdown_db_client():
    client.close()
