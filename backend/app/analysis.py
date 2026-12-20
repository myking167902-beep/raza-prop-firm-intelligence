"""Deterministic change explanation and impact analysis.

Works without any paid AI API. If OPENAI_API_KEY is configured, monitor.py may
optionally pass the diff through the AI explainer; the deterministic text stays
as the fallback and as the recorded ground truth.
"""
from __future__ import annotations

import difflib
import re

CATEGORY_LABELS = {
    "RISK_MANAGEMENT": "Risk management",
    "NEWS_TRADING": "News trading",
    "HOLDING_RULES": "Holding rules",
    "PAYOUT": "Payout policy",
    "TRADING_RESTRICTIONS": "Trading restrictions",
    "CONSISTENCY": "Consistency requirement",
    "ACCOUNT_SECURITY": "Account security",
    "TERMS": "Terms and conditions",
    "GENERAL": "General",
}

CATEGORY_IMPACT = {
    "RISK_MANAGEMENT": (
        "Your open risk per trade and combined exposure must stay inside the new wording. "
        "A breach is a documented ground for payout rejection or account review."
    ),
    "NEWS_TRADING": (
        "Check whether the restricted window or the list of affected events changed. "
        "Trades opened or closed inside a restricted window can void a payout cycle."
    ),
    "HOLDING_RULES": (
        "Confirm any minimum or maximum holding time. Overnight, weekend and swap "
        "conditions directly affect positions held across the biweekly boundary."
    ),
    "PAYOUT": (
        "This controls when and how the biweekly reward is paid. Re-read the eligibility, "
        "profit split, minimum days and KYC conditions before you request the payout."
    ),
    "TRADING_RESTRICTIONS": (
        "Prohibited strategies, hedging, copy trading and EA rules are enforced on funded "
        "accounts. A prohibited pattern can cancel a reward cycle."
    ),
    "CONSISTENCY": (
        "Consistency rules limit how much of the profit may come from one trade or one day. "
        "Review the distribution of your profit before the payout request."
    ),
    "ACCOUNT_SECURITY": (
        "Device, IP and account-sharing conditions can trigger a review of the funded account."
    ),
    "TERMS": (
        "The general agreement changed. Read the exact wording; the firm can apply it to "
        "existing funded accounts."
    ),
    "GENERAL": "Read the exact wording and check whether it touches your funded account.",
}

CATEGORY_ACTION = {
    "RISK_MANAGEMENT": "Recalculate risk per trade and total exposure on the $50K account before the next entry.",
    "NEWS_TRADING": "Keep the official restricted window in front of you and avoid new entries inside it.",
    "HOLDING_RULES": "Review open positions before the weekend and before the payout request.",
    "PAYOUT": "Check the payout request date against the new conditions and prepare KYC documents.",
    "TRADING_RESTRICTIONS": "Confirm that no active strategy falls inside the new prohibited list.",
    "CONSISTENCY": "Spread profit across more trading days if the new wording demands it.",
    "ACCOUNT_SECURITY": "Use one device and one stable connection for this funded account.",
    "TERMS": "Open the official page and read the changed section in full.",
    "GENERAL": "Open the official source and confirm the change.",
}


def changed_wording(previous: str | None, new: str | None) -> str:
    if not previous or not new:
        return ""
    prev_words = previous.split()
    new_words = new.split()
    matcher = difflib.SequenceMatcher(None, prev_words, new_words)
    parts: list[str] = []
    for tag, i1, i2, j1, j2 in matcher.get_opcodes():
        if tag == "equal":
            continue
        removed = " ".join(prev_words[i1:i2])
        added = " ".join(new_words[j1:j2])
        if removed:
            parts.append(f"- {removed}")
        if added:
            parts.append(f"+ {added}")
    return "\n".join(parts)[:1500]


def severity_for(change_type: str, category: str) -> str:
    if change_type == "removed" and category in {"PAYOUT", "RISK_MANAGEMENT", "NEWS_TRADING"}:
        return "high"
    if category in {"PAYOUT", "RISK_MANAGEMENT", "NEWS_TRADING", "TRADING_RESTRICTIONS"}:
        return "high" if change_type != "added" else "medium"
    return "medium" if change_type == "modified" else "info"


def numbers(text: str | None) -> list[str]:
    if not text:
        return []
    return re.findall(r"\d+(?:\.\d+)?\s*%?", text)


def explanation_for(change_type: str, category: str, previous: str | None, new: str | None) -> str:
    label = CATEGORY_LABELS.get(category, category.title())
    if change_type == "added":
        return f"A new {label.lower()} statement was published."
    if change_type == "removed":
        return f"A previously published {label.lower()} statement is no longer on the page."
    prev_nums, new_nums = numbers(previous), numbers(new)
    if prev_nums != new_nums:
        return (
            f"The {label.lower()} wording changed and the numbers changed from "
            f"{', '.join(prev_nums) or 'none'} to {', '.join(new_nums) or 'none'}."
        )
    return f"The {label.lower()} wording was edited without a change in the published numbers."


def impact_for(category: str) -> str:
    return CATEGORY_IMPACT.get(category, CATEGORY_IMPACT["GENERAL"])


def action_for(category: str) -> str:
    return CATEGORY_ACTION.get(category, CATEGORY_ACTION["GENERAL"])


async def ai_explanation(previous: str | None, new: str | None, firm: str, account: str) -> str | None:
    from .config import get_settings
    settings = get_settings()
    if not settings.ai_enabled:
        return None
    import httpx
    prompt = (
        "You are a compliance analyst for a funded prop firm trader. In 3 short sentences, "
        "state what changed and how it affects a payout. Do not invent rules.\n"
        f"Firm: {firm}\nAccount: {account}\nPrevious: {previous}\nNew: {new}"
    )
    try:
        async with httpx.AsyncClient(timeout=25) as client:
            r = await client.post(
                f"{settings.openai_base_url.rstrip('/')}/chat/completions",
                headers={"Authorization": f"Bearer {settings.openai_api_key}"},
                json={
                    "model": settings.openai_model,
                    "messages": [{"role": "user", "content": prompt}],
                    "temperature": 0.1,
                },
            )
            r.raise_for_status()
            return r.json()["choices"][0]["message"]["content"].strip()
    except Exception:  # noqa: BLE001
        return None
