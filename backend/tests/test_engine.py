"""Unit tests for comparison, classification and protection scoring."""
from datetime import datetime, timezone

from app.analysis import changed_wording, explanation_for, numbers, severity_for
from app.fetcher import split_rule_blocks, hash_text
from app.firms import CATEGORY_KEYWORDS, classify
from app.models import Account, Firm, RuleItem
from app.protection import assess_firm
from sqlalchemy import create_engine
from sqlalchemy.orm import Session
from app.db import Base


def test_classify_risk_text():
    assert classify("Maximum risk per trade is 1% of the account balance") == "RISK_MANAGEMENT"
    assert classify("Payout is processed every second Friday after KYC") == "PAYOUT"
    assert classify("Trading during high impact news is restricted") == "NEWS_TRADING"


def test_split_blocks_keeps_rule_like_lines():
    text = (
        "Welcome to the homepage. This sentence is only marketing text about our firm.\n"
        "Maximum risk per trade is 1% of the initial account balance and it is enforced.\n"
        "Payout requests are reviewed within three business days after the KYC check.\n"
    )
    blocks = split_rule_blocks(text)
    assert any("risk per trade" in b.lower() for b in blocks)
    assert any("payout" in b.lower() for b in blocks)


def test_changed_wording_marks_old_and_new():
    wording = changed_wording("The daily drawdown limit is 3%.", "The daily drawdown limit is 4%.")
    assert "-" in wording and "+" in wording
    assert "3%" in wording and "4%" in wording


def test_number_extraction_and_explanation():
    assert numbers("limit 4%") == ["4%"]
    text = explanation_for("modified", "PAYOUT", "paid after 3 days", "paid after 5 days")
    assert "3" in text and "5" in text


def test_severity_rules():
    assert severity_for("modified", "PAYOUT") == "high"
    assert severity_for("removed", "RISK_MANAGEMENT") == "high"
    assert severity_for("added", "GENERAL") == "info"


def test_protection_is_grey_without_data():
    engine = create_engine("sqlite://")
    Base.metadata.create_all(engine)
    with Session(engine) as db:
        firm = Firm(slug="tanst", name="Test Firm", website="https://example.com",
                    trustpilot_domain="example.com", accent="#000000")
        db.add(firm)
        db.flush()
        db.add(Account(firm_id=firm.id, label="Standard Two Step", program="Standard Two Step",
                       capital=50000, stage="funded", reward_cycle="biweekly"))
        db.commit()
        row = assess_firm(db, firm)
        assert row["status"] == "GREY"
        assert row["trading_compliance_verified"] is False
        assert "guaranteed" in row["disclaimer"]


def test_hash_is_stable():
    assert hash_text("a rule") == hash_text("a rule")
    assert hash_text("a rule") != hash_text("a rule ")
