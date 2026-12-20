"""HTTP retrieval, readable-text extraction and rule-block splitting.

No browser automation is required for most firms. When a site blocks plain
requests the fetcher retries with a realistic browser profile, then falls back
to the public index path (r.jina.ai reader) and finally to the Wayback Machine
snapshot. Every failure is recorded; nothing is ever invented.
"""
from __future__ import annotations

import hashlib
import re
from dataclasses import dataclass

import httpx
from bs4 import BeautifulSoup

from .config import get_settings
from .firms import classify

settings = get_settings()

BROWSER_HEADERS = {
    "User-Agent": (
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 "
        "(KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"
    ),
    "Accept": "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8",
    "Accept-Language": "en-US,en;q=0.9",
    "Cache-Control": "no-cache",
}

MIN_BLOCK = 40
MAX_BLOCK = 1200
RULE_SIGNAL = re.compile(
    r"(risk|drawdown|payout|withdraw|profit split|news|hold|overnight|weekend|"
    r"hedg|copy trad|expert advisor|ea\b|consisten|prohibit|kyc|verif|rule|"
    r"term|breach|terminat|scalp|swap|leverage|lot|restrict|review)",
    re.I,
)


@dataclass
class FetchResult:
    ok: bool
    url: str
    status: int
    text: str
    method: str
    error: str | None = None


def _clean_html(html: str) -> str:
    soup = BeautifulSoup(html, "lxml")
    for tag in soup(["script", "style", "noscript", "svg", "nav", "footer"]):
        tag.decompose()
    for tag in soup.find_all(["h1", "h2", "h3", "h4", "p", "li", "td"]):
        tag.append("\n")
    text = soup.get_text("\n")
    lines = [re.sub(r"\s+", " ", ln).strip() for ln in text.splitlines()]
    lines = [ln for ln in lines if len(ln) > 1]
    # Drop duplicated boilerplate lines.
    seen, out = set(), []
    for ln in lines:
        key = ln.lower()
        if key in seen:
            continue
        seen.add(key)
        out.append(ln)
    return "\n".join(out)


async def fetch(url: str) -> FetchResult:
    timeout = settings.request_timeout_seconds
    proxy = settings.http_proxy or None
    async with httpx.AsyncClient(
        timeout=timeout, follow_redirects=True, proxy=proxy, headers=BROWSER_HEADERS
    ) as client:
        direct_status = 0
        try:
            r = await client.get(url)
            direct_status = r.status_code
            if r.status_code < 400 and len(r.text) > 500:
                return FetchResult(True, url, r.status_code, _clean_html(r.text), "direct")
            first_error = f"HTTP {r.status_code}"
        except Exception as exc:  # noqa: BLE001
            first_error = f"{type(exc).__name__}: {exc}"

    # A real 404 means the official page does not exist. Do not substitute a
    # reader or archive page for it, or a wrong rule would be recorded.
    if direct_status == 404:
        return FetchResult(False, url, 404, "", "failed", "HTTP 404 (official page not found)")

    BLOCKED = {0, 401, 403, 406, 429, 451, 500, 502, 503, 520, 521, 522, 524}

    # Alternative official-reading path: public text renderer (indexed copy).
    reader = f"https://r.jina.ai/{url}"
    try:
        async with httpx.AsyncClient(timeout=timeout, follow_redirects=True) as client:
            r = await client.get(reader)
            body = r.text or ""
            looks_like_error = any(
                marker in body.lower()
                for marker in ("404 not found", "page not found", "does not exist")
            )
            if direct_status in BLOCKED and r.status_code < 400 and len(body) > 500 and not looks_like_error:
                return FetchResult(True, url, r.status_code, _clean_plain(body), "reader")
    except Exception as exc:  # noqa: BLE001
        reader_error = f"{type(exc).__name__}: {exc}"
    else:
        reader_error = f"HTTP {r.status_code}"

    # Last resort: a public archived snapshot of the same official page.
    archive = f"https://archive.org/wayback/available?url={url}"
    try:
        async with httpx.AsyncClient(timeout=timeout) as client:
            r = await client.get(archive)
            data = r.json()
        snapshot = (data.get("archived_snapshots") or {}).get("closest") or {}
        if snapshot.get("available") and snapshot.get("url"):
            async with httpx.AsyncClient(timeout=timeout, follow_redirects=True) as client:
                snap = await client.get(snapshot["url"])
                if snap.status_code < 400:
                    return FetchResult(
                        True, url, snap.status_code,
                        _clean_html(snap.text), f"archive:{snapshot.get('timestamp', '')}",
                    )
    except Exception as exc:  # noqa: BLE001
        archive_error = f"{type(exc).__name__}: {exc}"
    else:
        archive_error = "no snapshot"

    return FetchResult(
        False, url, 0, "",
        "failed",
        f"{first_error} | reader: {reader_error} | archive: {archive_error}",
    )


def _clean_plain(text: str) -> str:
    lines = [re.sub(r"\s+", " ", ln).strip() for ln in text.splitlines()]
    return "\n".join(ln for ln in lines if len(ln) > 1)


def split_rule_blocks(text: str) -> list[str]:
    """Split readable text into rule-sized blocks that mention a monitored area."""
    raw = re.split(r"\n{1,}", text)
    blocks, buffer = [], ""
    for line in raw:
        if len(line) < 3:
            continue
        if len(buffer) + len(line) < MAX_BLOCK and not line.endswith("."):
            buffer = f"{buffer} {line}".strip()
            continue
        candidate = f"{buffer} {line}".strip() if buffer else line
        buffer = ""
        if len(candidate) >= MIN_BLOCK and RULE_SIGNAL.search(candidate):
            blocks.append(candidate[:MAX_BLOCK])
    if buffer and len(buffer) >= MIN_BLOCK and RULE_SIGNAL.search(buffer):
        blocks.append(buffer[:MAX_BLOCK])

    # Deduplicate and cap to keep the comparison fast and stable.
    seen, unique = set(), []
    for b in blocks:
        h = hashlib.sha256(b.lower().encode()).hexdigest()[:16]
        if h in seen:
            continue
        seen.add(h)
        unique.append(b)
    return unique[:400]


def hash_text(text: str) -> str:
    return hashlib.sha256(text.encode("utf-8")).hexdigest()


def block_category(block: str) -> str:
    return classify(block)
