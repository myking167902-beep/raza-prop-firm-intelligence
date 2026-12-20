package com.raza.propfirm.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class AccountDto(
    val label: String = "",
    val program: String = "",
    val stage: String = "funded",
    val capital: Double = 0.0,
    val currency: String = "USD",
    @SerialName("daily_drawdown_pct") val dailyDrawdownPct: Double? = null,
    @SerialName("max_drawdown_pct") val maxDrawdownPct: Double? = null,
    val plan: String? = null,
    @SerialName("reward_cycle") val rewardCycle: String = "biweekly",
)

@Serializable
data class UpdateDto(
    val category: String = "",
    @SerialName("change_type") val changeType: String = "",
    @SerialName("detected_at") val detectedAt: String? = null,
    val summary: String = "",
    val severity: String = "info",
)

@Serializable
data class FirmCardDto(
    val slug: String = "",
    val name: String = "",
    val accent: String = "#2F7BFF",
    val website: String = "",
    @SerialName("trustpilot_domain") val trustpilotDomain: String = "",
    val account: AccountDto? = null,
    @SerialName("protection_status") val protectionStatus: String = "GREY",
    @SerialName("last_verified") val lastVerified: String? = null,
    @SerialName("latest_update") val latestUpdate: UpdateDto? = null,
    @SerialName("sources_total") val sourcesTotal: Int = 0,
    @SerialName("sources_ok") val sourcesOk: Int = 0,
)

@Serializable
data class MonitorDto(
    val state: String = "scheduled",
    val schedule: String = "",
    @SerialName("last_success") val lastSuccess: String? = null,
)

@Serializable
data class DashboardDto(
    val brand: String = "RAZA PROP FIRM INTELLIGENCE",
    val tagline: String = "YOUR FUNDED ACCOUNTS. YOUR RULES. YOUR PROTECTION.",
    @SerialName("total_funded_capital") val totalFundedCapital: Double = 0.0,
    @SerialName("active_funded_accounts") val activeFundedAccounts: Int = 0,
    @SerialName("official_monitoring") val officialMonitoring: MonitorDto = MonitorDto(),
    @SerialName("trustpilot_monitoring") val trustpilotMonitoring: MonitorDto = MonitorDto(),
    @SerialName("new_official_updates") val newOfficialUpdates: Int = 0,
    @SerialName("new_community_warnings") val newCommunityWarnings: Int = 0,
    @SerialName("last_successful_check") val lastSuccessfulCheck: String? = null,
    val firms: List<FirmCardDto> = emptyList(),
    val disclaimer: String = "",
)

@Serializable
data class ReasonDto(val level: String = "GREEN", val text: String = "")

@Serializable
data class ChecklistDto(
    val category: String = "",
    @SerialName("documented_rules") val documentedRules: Int = 0,
    @SerialName("rule_state") val ruleState: String = "",
    val sample: String? = null,
    @SerialName("source_url") val sourceUrl: String? = null,
)

@Serializable
data class ProtectionDto(
    @SerialName("firm_slug") val firmSlug: String = "",
    @SerialName("firm_name") val firmName: String = "",
    val status: String = "GREY",
    val reasons: List<ReasonDto> = emptyList(),
    val coverage: Map<String, Int> = emptyMap(),
    val checklist: List<ChecklistDto> = emptyList(),
    @SerialName("last_verified") val lastVerified: String? = null,
    @SerialName("trading_compliance_verified") val tradingComplianceVerified: Boolean = false,
    val disclaimer: String = "",
    val accounts: List<AccountDto> = emptyList(),
    @SerialName("recent_changes") val recentChanges: List<HistoryItemDto> = emptyList(),
)

@Serializable
data class HistoryItemDto(
    val id: Int = 0,
    val category: String = "",
    @SerialName("change_type") val changeType: String = "",
    val severity: String = "info",
    @SerialName("detected_at") val detectedAt: String? = null,
    @SerialName("source_url") val sourceUrl: String? = null,
    val summary: String = "",
)

@Serializable
data class RuleDto(
    val category: String = "",
    val body: String = "",
    @SerialName("source_url") val sourceUrl: String = "",
    @SerialName("first_seen") val firstSeen: String? = null,
    @SerialName("last_seen") val lastSeen: String? = null,
    val active: Boolean = true,
)

@Serializable
data class SourceDto(
    val url: String = "",
    val label: String = "",
    val kind: String = "",
    @SerialName("last_status") val lastStatus: String = "pending",
    @SerialName("last_ok_at") val lastOkAt: String? = null,
    @SerialName("last_error") val lastError: String? = null,
)

@Serializable
data class ChangeDto(
    val id: Int = 0,
    val category: String = "",
    @SerialName("change_type") val changeType: String = "",
    @SerialName("previous_text") val previousText: String? = null,
    @SerialName("new_text") val newText: String? = null,
    @SerialName("changed_wording") val changedWording: String? = null,
    @SerialName("detected_at") val detectedAt: String? = null,
    @SerialName("source_url") val sourceUrl: String = "",
    val explanation: String = "",
    val impact: String = "",
    @SerialName("recommended_action") val recommendedAction: String = "",
    val severity: String = "info",
    val verification: String = "",
    @SerialName("account_applicability") val accountApplicability: String = "",
)

@Serializable
data class ReviewDto(
    val rating: Int = 0,
    val title: String = "",
    val body: String = "",
    @SerialName("published_at") val publishedAt: String? = null,
    val url: String = "",
    val stage: String = "unclear",
    val tags: String = "",
    @SerialName("company_replied") val companyReplied: Boolean = false,
)

@Serializable
data class TrustpilotBlockDto(
    val status: String = "not_collected",
    val summary: String? = null,
    val patterns: String? = null,
    @SerialName("reviews_found") val reviewsFound: Int = 0,
    val negative: Int = 0,
    @SerialName("payout_complaints") val payoutComplaints: Int = 0,
    @SerialName("risk_complaints") val riskComplaints: Int = 0,
    @SerialName("closure_complaints") val closureComplaints: Int = 0,
    @SerialName("delay_complaints") val delayComplaints: Int = 0,
    @SerialName("trust_score") val trustScore: Double? = null,
    @SerialName("collected_at") val collectedAt: String? = null,
    val reviews: List<ReviewDto> = emptyList(),
)

@Serializable
data class CommunityDto(
    val platform: String = "reddit",
    val title: String = "",
    val body: String = "",
    val url: String = "",
    @SerialName("published_at") val publishedAt: String? = null,
    val tags: String = "",
    val classification: String = "unverified_community_report",
)

@Serializable
data class FirmDetailDto(
    val slug: String = "",
    val name: String = "",
    val accent: String = "#2F7BFF",
    val website: String = "",
    @SerialName("trustpilot_domain") val trustpilotDomain: String = "",
    val account: AccountDto? = null,
    val protection: ProtectionDto = ProtectionDto(),
    val rules: List<RuleDto> = emptyList(),
    val sources: List<SourceDto> = emptyList(),
    val changes: List<ChangeDto> = emptyList(),
    val trustpilot: TrustpilotBlockDto = TrustpilotBlockDto(),
    val community: List<CommunityDto> = emptyList(),
)

@Serializable
data class AlertDto(
    val id: Int = 0,
    @SerialName("firm_id") val firmId: Int? = null,
    val kind: String = "",
    val title: String = "",
    val body: String = "",
    val severity: String = "info",
    @SerialName("created_at") val createdAt: String? = null,
    val read: Boolean = false,
)

@Serializable
data class TrustpilotReportDto(
    @SerialName("firm_slug") val firmSlug: String = "",
    @SerialName("firm_name") val firmName: String = "",
    val status: String = "",
    val summary: String? = null,
    val patterns: String? = null,
    @SerialName("reviews_found") val reviewsFound: Int = 0,
    val negative: Int = 0,
    @SerialName("payout_complaints") val payoutComplaints: Int = 0,
    @SerialName("risk_complaints") val riskComplaints: Int = 0,
    @SerialName("closure_complaints") val closureComplaints: Int = 0,
    @SerialName("delay_complaints") val delayComplaints: Int = 0,
    @SerialName("trust_score") val trustScore: Double? = null,
    @SerialName("collected_at") val collectedAt: String? = null,
)

@Serializable
data class MonitorStatusDto(
    val schedules: Map<String, String> = emptyMap(),
    val runs: List<RunDto> = emptyList(),
    val integrations: Map<String, Boolean> = emptyMap(),
)

@Serializable
data class RunDto(
    val id: Int = 0,
    val kind: String = "",
    val trigger: String = "",
    val status: String = "",
    @SerialName("started_at") val startedAt: String? = null,
    @SerialName("finished_at") val finishedAt: String? = null,
    @SerialName("sources_checked") val sourcesChecked: Int = 0,
    @SerialName("sources_failed") val sourcesFailed: Int = 0,
    @SerialName("changes_detected") val changesDetected: Int = 0,
    val detail: String = "",
)
