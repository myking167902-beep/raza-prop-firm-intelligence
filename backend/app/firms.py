"""The five funded accounts and their official documentation sources.

Source URLs are seeded from each firm's public site. The discovery step during a
monitor run adds more official pages it finds through the site's own sitemap or
its help centre links, so the registry is a starting point, not a hard limit.
"""

FIRMS = [
    {
        "slug": "fundingpips",
        "name": "FundingPips",
        "website": "https://fundingpips.com",
        "trustpilot_domain": "fundingpips.com",
        "accent": "#2563EB",
        "accounts": [
            {
                "label": "Standard Two Step",
                "program": "Standard Two Step",
                "capital": 50000,
                "daily_drawdown_pct": 3.0,
                "max_drawdown_pct": 6.0,
                "stage": "funded",
                "reward_cycle": "biweekly",
                "plan": None,
            }
        ],
        "sources": [
            ("https://fundingpips.com/", "homepage", "Official homepage"),
            ("https://fundingpips.com/terms-and-conditions", "terms", "Terms and Conditions"),
            ("https://fundingpips.com/faq", "faq", "Official FAQ"),
            ("https://help.fundingpips.com/", "help_centre", "Help centre"),
            ("https://help.fundingpips.com/en/", "help_centre", "Help centre index"),
            ("https://fundingpips.com/rules", "rules", "Trading rules"),
        ],
    },
    {
        "slug": "fundednext",
        "name": "FundedNext",
        "website": "https://fundednext.com",
        "trustpilot_domain": "fundednext.com",
        "accent": "#0EA5E9",
        "accounts": [
            {
                "label": "Stellar Two Step",
                "program": "Stellar Two Step",
                "capital": 50000,
                "daily_drawdown_pct": 5.0,
                "max_drawdown_pct": 10.0,
                "stage": "funded",
                "reward_cycle": "biweekly",
                "plan": None,
            }
        ],
        "sources": [
            ("https://fundednext.com/", "homepage", "Official homepage"),
            ("https://fundednext.com/terms-and-conditions", "terms", "Terms and Conditions"),
            ("https://fundednext.com/faq", "faq", "Official FAQ"),
            ("https://help.fundednext.com/", "help_centre", "Help centre"),
            ("https://fundednext.com/stellar-2-step", "program", "Stellar Two Step programme"),
        ],
    },
    {
        "slug": "the5ers",
        "name": "The5ers",
        "website": "https://the5ers.com",
        "trustpilot_domain": "the5ers.com",
        "accent": "#F59E0B",
        "accounts": [
            {
                "label": "High Stakes Two Step Classic",
                "program": "High Stakes Two Step Classic",
                "capital": 50000,
                "daily_drawdown_pct": 5.0,
                "max_drawdown_pct": 10.0,
                "stage": "funded",
                "reward_cycle": "biweekly",
                "plan": None,
            }
        ],
        "sources": [
            ("https://the5ers.com/", "homepage", "Official homepage"),
            ("https://the5ers.com/terms-and-conditions/", "terms", "Terms and Conditions"),
            ("https://the5ers.com/faq/", "faq", "Official FAQ"),
            ("https://help.the5ers.com/", "help_centre", "Help centre"),
            ("https://the5ers.com/high-stakes/", "program", "High Stakes programme"),
        ],
    },
    {
        "slug": "alpha-capital",
        "name": "Alpha Capital Group",
        "website": "https://alphacapitalgroup.uk",
        "trustpilot_domain": "alphacapitalgroup.uk",
        "accent": "#8B5CF6",
        "accounts": [
            {
                "label": "Alpha Pro Two Step - 10%",
                "program": "Alpha Pro Two Step",
                "capital": 50000,
                "daily_drawdown_pct": 5.0,
                "max_drawdown_pct": 10.0,
                "stage": "funded",
                "reward_cycle": "biweekly",
                "plan": "10%",
            }
        ],
        "sources": [
            ("https://alphacapitalgroup.uk/", "homepage", "Official homepage"),
            ("https://alphacapitalgroup.uk/terms-and-conditions", "terms", "Terms and Conditions"),
            ("https://alphacapitalgroup.uk/faq", "faq", "Official FAQ"),
            ("https://help.alphacapitalgroup.uk/", "help_centre", "Help centre"),
            ("https://alphacapitalgroup.uk/alpha-pro", "program", "Alpha Pro programme"),
        ],
    },
    {
        "slug": "maven",
        "name": "Maven",
        "website": "https://maventrading.com",
        "trustpilot_domain": "maventrading.com",
        "accent": "#10B981",
        "accounts": [
            {
                "label": "Standard Two Step",
                "program": "Standard Two Step",
                "capital": 20000,
                "daily_drawdown_pct": 4.0,
                "max_drawdown_pct": 8.0,
                "stage": "funded",
                "reward_cycle": "biweekly",
                "plan": None,
            }
        ],
        "sources": [
            ("https://maventrading.com/", "homepage", "Official homepage"),
            ("https://maventrading.com/terms-and-conditions", "terms", "Terms and Conditions"),
            ("https://maventrading.com/faq", "faq", "Official FAQ"),
            ("https://help.maventrading.com/", "help_centre", "Help centre"),
        ],
    },
]

CATEGORY_KEYWORDS = {
    "RISK_MANAGEMENT": [
        "risk per trade", "risk management", "maximum risk", "risk per idea",
        "risk per position", "1% risk", "2% risk", "lot size", "position size",
        "combined risk", "exposure", "correlated", "stop loss", "stop-loss",
    ],
    "NEWS_TRADING": [
        "news trading", "high impact news", "high-impact news", "economic calendar",
        "news event", "news window", "red folder", "medium impact",
    ],
    "HOLDING_RULES": [
        "holding", "hold the trade", "overnight", "weekend", "swap", "rollover",
        "market closure", "holiday",
    ],
    "PAYOUT": [
        "payout", "withdrawal", "profit split", "reward", "biweekly", "bi-weekly",
        "payout cycle", "kyc", "verification", "processing time", "refund",
    ],
    "TRADING_RESTRICTIONS": [
        "hedging", "copy trading", "copier", "expert advisor", "ea ", "bot",
        "automated trading", "prohibited", "forbidden", "gambling", "martingale",
        "grid", "latency", "arbitrage", "scalping", "consistency",
    ],
    "CONSISTENCY": [
        "consistency", "consistent", "profit concentration", "one trade",
    ],
    "ACCOUNT_SECURITY": [
        "ip address", "vpn", "device", "account sharing", "sharing your account",
        "login", "two-factor",
    ],
    "TERMS": [
        "terms", "agreement", "termination", "breach", "liability", "amend",
    ],
}


def classify(text: str) -> str:
    low = text.lower()
    best, best_hits = "GENERAL", 0
    for category, keys in CATEGORY_KEYWORDS.items():
        hits = sum(1 for k in keys if k in low)
        if hits > best_hits:
            best, best_hits = category, hits
    return best


ACCOUNT_APPLICABILITY = {
    "fundingpips": "FundingPips Standard Two Step $50K Master",
    "fundednext": "FundedNext Stellar Two Step $50K Master",
    "the5ers": "The5ers High Stakes Two Step Classic $50K Master",
    "alpha-capital": "Alpha Capital Alpha Pro Two Step (10%) $50K Master",
    "maven": "Maven Standard Two Step $20K Master",
}
