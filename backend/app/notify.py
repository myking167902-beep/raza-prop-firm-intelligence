"""Optional push delivery to Android devices through Firebase Cloud Messaging.

The app also polls /api/v1/notifications through WorkManager, so push works
without any Firebase key. FCM is used when a service account file is configured.
"""
from __future__ import annotations

import json
import time
from pathlib import Path

import httpx

from .config import get_settings

settings = get_settings()
_token_cache: dict[str, object] = {"token": None, "expires": 0.0}


def _access_token() -> str | None:
    path = settings.fcm_service_account_json
    if not path or not Path(path).exists():
        return None
    now = time.time()
    if _token_cache["token"] and float(_token_cache["expires"]) > now + 60:
        return str(_token_cache["token"])
    try:
        from google.auth.transport.requests import Request
        from google.oauth2 import service_account
        creds = service_account.Credentials.from_service_account_file(
            path, scopes=["https://www.googleapis.com/auth/firebase.messaging"]
        )
        creds.refresh(Request())
        _token_cache["token"] = creds.token
        _token_cache["expires"] = now + 3000
        return creds.token
    except Exception:  # noqa: BLE001
        return None


def send_push(device_token: str, title: str, body: str, data: dict | None = None) -> bool:
    token = _access_token()
    project = settings.fcm_project_id
    if not token or not project or not device_token:
        return False
    payload = {
        "message": {
            "token": device_token,
            "notification": {"title": title, "body": body},
            "data": {k: str(v) for k, v in (data or {}).items()},
            "android": {"priority": "high"},
        }
    }
    try:
        r = httpx.post(
            f"https://fcm.googleapis.com/v1/projects/{project}/messages:send",
            headers={"Authorization": f"Bearer {token}"},
            json=payload, timeout=20,
        )
        return r.status_code < 300
    except Exception:  # noqa: BLE001
        return False


def describe() -> dict:
    path = settings.fcm_service_account_json
    return {
        "fcm_configured": bool(path and Path(path).exists()),
        "polling_fallback": True,
        "ai_configured": settings.ai_enabled,
    }
