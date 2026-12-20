from __future__ import annotations

import logging
from contextlib import asynccontextmanager

from apscheduler.schedulers.asyncio import AsyncIOScheduler
from apscheduler.triggers.cron import CronTrigger
from fastapi import FastAPI
from fastapi.middleware.cors import CORSMiddleware

from . import community, monitor, trustpilot
from .config import get_settings
from .db import init_db
from .reports import router as reports_router
from .router import router
from .seed import seed

logging.basicConfig(level=logging.INFO, format="%(asctime)s %(levelname)s %(name)s %(message)s")
log = logging.getLogger("raza")
settings = get_settings()


@asynccontextmanager
async def lifespan(app: FastAPI):
    init_db()
    seed()
    scheduler = AsyncIOScheduler(timezone=settings.timezone)
    scheduler.add_job(
        monitor.run_official_monitoring,
        CronTrigger(hour=settings.daily_rule_hour, minute=settings.daily_rule_minute,
                    timezone=settings.timezone),
        kwargs={"trigger": "schedule"},
        id="official_daily", replace_existing=True, max_instances=1, coalesce=True,
    )
    scheduler.add_job(
        trustpilot.run_trustpilot,
        CronTrigger(day_of_week=settings.weekly_trustpilot_day,
                    hour=settings.weekly_trustpilot_hour,
                    minute=settings.weekly_trustpilot_minute,
                    timezone=settings.timezone),
        kwargs={"trigger": "schedule"},
        id="trustpilot_weekly", replace_existing=True, max_instances=1, coalesce=True,
    )
    scheduler.start()
    log.info("Scheduler started: daily 09:00 PKT, Monday 10:00 PKT")
    app.state.scheduler = scheduler
    yield
    scheduler.shutdown(wait=False)


app = FastAPI(title="RAZA Prop Firm Intelligence API", version="1.0.0", lifespan=lifespan)
app.add_middleware(
    CORSMiddleware, allow_origins=["*"], allow_methods=["*"], allow_headers=["*"],
)
app.include_router(router)
app.include_router(reports_router)


@app.get("/health")
def health():
    return {"status": "ok", "service": "raza-prop-firm-intelligence", "version": "1.0.0"}


@app.post("/api/v1/monitor/run")
async def run_monitor(kind: str = "official"):
    if kind == "official":
        return await monitor.run_official_monitoring(trigger="manual")
    if kind == "trustpilot":
        return await trustpilot.run_trustpilot(trigger="manual")
    if kind == "community":
        return await community.run_community(trigger="manual")
    return {"error": "kind must be official, trustpilot or community"}
