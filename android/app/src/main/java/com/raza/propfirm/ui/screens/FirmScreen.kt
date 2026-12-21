package com.raza.propfirm.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.raza.propfirm.data.FirmDetailDto
import com.raza.propfirm.ui.components.ChangeBanner
import com.raza.propfirm.ui.components.EmptyState
import com.raza.propfirm.ui.components.GlassSurface
import com.raza.propfirm.ui.components.IntelligenceSphere
import com.raza.propfirm.ui.components.Monogram
import com.raza.propfirm.ui.components.SphereMode
import com.raza.propfirm.ui.components.StatusPill
import com.raza.propfirm.ui.components.formatMoney
import com.raza.propfirm.ui.components.prettyDate
import com.raza.propfirm.ui.theme.RazaColors
import com.raza.propfirm.ui.theme.accentColor
import com.raza.propfirm.ui.theme.statusColor
import com.raza.propfirm.vm.UiState

@Composable
fun FirmScreen(
    state: UiState,
    slug: String,
    motion: Boolean,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
) {
    val detail = state.firmDetails[slug]
    var tab by remember { mutableIntStateOf(0) }
    LaunchedEffect(slug) { tab = 0 }

    val tabs = listOf("OVERVIEW", "RULES", "PAYOUT", "REVIEWS", "HISTORY")
    LazyColumn(
        Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 6.dp),
    ) {
        item {
            Spacer(Modifier.statusBarsPadding())
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.White.copy(alpha = 0.06f))
                        .border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(12.dp))
                        .clickable(onClick = onBack),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back",
                        tint = RazaColors.Text, modifier = Modifier.size(18.dp))
                }
                Spacer(Modifier.width(12.dp))
                if (detail != null) {
                    Monogram(detail.name, accentColor(detail.accent), 38)
                    Spacer(Modifier.width(10.dp))
                }
                Column(Modifier.weight(1f)) {
                    Text(
                        detail?.name ?: slug.replace("-", " ").replaceFirstChar { it.uppercase() },
                        color = RazaColors.Text, fontSize = 17.sp, fontWeight = FontWeight.Bold,
                    )
                    Text(
                        detail?.account?.let { "${it.program} · ${formatMoney(it.capital)} · MASTER" }
                            ?: "Loading intelligence…",
                        color = RazaColors.TextDim, fontSize = 10.sp, lineHeight = 13.sp,
                    )
                }
                StatusPill(detail?.protection?.status ?: "GREY")
            }
            Spacer(Modifier.height(12.dp))
            com.raza.propfirm.ui.components.SegmentedTabs(tabs, tab, { tab = it })
            Spacer(Modifier.height(12.dp))
        }

        if (detail == null) {
            item {
                GlassSurface(accent = RazaColors.Grey) {
                    Text(
                        state.error ?: "Collecting this firm's intelligence from the backend…",
                        color = RazaColors.TextDim, fontSize = 13.sp,
                    )
                }
            }
        } else {
            when (tab) {
                0 -> overviewItems(detail, motion)
                1 -> {
                    if (detail.rules.isEmpty()) {
                        item {
                            EmptyState(
                                "No verified rules stored",
                                "No official rule text has been extracted for this firm yet. " +
                                    "Run an official sweep; nothing is invented here.",
                                RazaColors.Grey,
                            )
                        }
                    }
                    val grouped = detail.rules.groupBy { it.category }
                    grouped.forEach { (category, rules) ->
                        item {
                            Text(
                                category.replace("_", " "),
                                color = RazaColors.Cyan, fontSize = 9.sp, fontWeight = FontWeight.Bold,
                                letterSpacing = 1.6.sp, modifier = Modifier.padding(vertical = 8.dp),
                            )
                        }
                        items(rules, key = { it.body.hashCode() + it.category.hashCode() }) { rule ->
                            GlassSurface(accent = RazaColors.Electric) {
                                Text(rule.body, color = RazaColors.Text, fontSize = 12.sp, lineHeight = 17.sp)
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    "Verified ${prettyDate(rule.lastSeen)}",
                                    color = RazaColors.TextDim, fontSize = 9.sp,
                                )
                            }
                            Spacer(Modifier.height(10.dp))
                        }
                    }
                }
                2 -> {
                    item {
                        GlassSurface(accent = statusColor(detail.protection.status)) {
                            Text("PAYOUT PROTECTION CENTRE", color = RazaColors.Gold,
                                fontSize = 9.sp, letterSpacing = 1.8.sp, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(6.dp))
                            Text(
                                detail.protection.status,
                                color = statusColor(detail.protection.status),
                                fontSize = 24.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp,
                            )
                            Spacer(Modifier.height(8.dp))
                            detail.protection.reasons.forEach { reason ->
                                Text("• ${reason.text}", color = RazaColors.TextDim, fontSize = 11.sp,
                                    lineHeight = 15.sp, modifier = Modifier.padding(vertical = 2.dp))
                            }
                            Spacer(Modifier.height(10.dp))
                            Text(detail.protection.disclaimer, color = RazaColors.Yellow,
                                fontSize = 10.sp, lineHeight = 14.sp)
                        }
                        Spacer(Modifier.height(12.dp))
                    }
                    items(detail.protection.checklist, key = { it.category }) { row ->
                        GlassSurface(accent = RazaColors.Gold) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    row.category.replace("_", " "),
                                    color = RazaColors.Text, fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f),
                                )
                                Text(
                                    if (row.documentedRules > 0) "${row.documentedRules} documented"
                                    else "NO OFFICIAL STATEMENT FOUND",
                                    color = if (row.documentedRules > 0) RazaColors.Green else RazaColors.Grey,
                                    fontSize = 9.sp,
                                )
                            }
                            row.sample?.let {
                                Spacer(Modifier.height(6.dp))
                                Text(it, color = RazaColors.TextDim, fontSize = 11.sp, lineHeight = 15.sp)
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                    }
                }
                3 -> {
                    val tp = detail.trustpilot
                    item {
                        GlassSurface(accent = RazaColors.Gold) {
                            Text(
                                when (tp.status) {
                                    "ok" -> "WEEKLY REPORT COLLECTED"
                                    "source_unavailable" -> "SOURCE UNAVAILABLE"
                                    else -> "NOT COLLECTED YET"
                                },
                                color = RazaColors.Gold, fontSize = 9.sp, letterSpacing = 1.6.sp,
                                fontWeight = FontWeight.Bold,
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                tp.summary ?: "The weekly Trustpilot sweep runs Monday 10:00 PKT. " +
                                    "If the platform blocks access, no review data is stored.",
                                color = RazaColors.TextDim, fontSize = 12.sp, lineHeight = 16.sp,
                            )
                            tp.patterns?.let {
                                Spacer(Modifier.height(10.dp))
                                ChangeBanner(it, "YELLOW")
                            }
                            Spacer(Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Metric("Found", "${tp.reviewsFound}", Modifier.weight(1f))
                                Metric("Negative", "${tp.negative}", Modifier.weight(1f), RazaColors.Red)
                                Metric("Payout", "${tp.payoutComplaints}", Modifier.weight(1f), RazaColors.Yellow)
                                Metric("Closure", "${tp.closureComplaints}", Modifier.weight(1f), RazaColors.Yellow)
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                    }
                    items(tp.reviews, key = { it.url + it.title }) { review ->
                        GlassSurface(accent = if (review.rating <= 2) RazaColors.Red else RazaColors.Green) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("${review.rating}★", color = RazaColors.Gold, fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold)
                                Spacer(Modifier.width(8.dp))
                                Text(review.title, color = RazaColors.Text, fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                                if (review.companyReplied) {
                                    Text("REPLIED", color = RazaColors.Green, fontSize = 8.sp,
                                        fontWeight = FontWeight.Bold)
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(review.body, color = RazaColors.TextDim, fontSize = 11.sp, lineHeight = 15.sp)
                            Spacer(Modifier.height(6.dp))
                            Text(
                                "${review.stage.replace("_", " ").uppercase()} · ${prettyDate(review.publishedAt)} · customer experience",
                                color = RazaColors.Grey, fontSize = 8.5.sp,
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(review.url, color = RazaColors.ElectricSoft, fontSize = 8.5.sp, maxLines = 1)
                        }
                        Spacer(Modifier.height(10.dp))
                    }
                }
                else -> {
                    items(detail.changes, key = { it.id }) { change ->
                        ChangeCard(com.raza.propfirm.data.ChangeDto(
                            id = change.id, category = change.category, changeType = change.changeType,
                            previousText = change.previousText, newText = change.newText,
                            changedWording = change.changedWording, detectedAt = change.detectedAt,
                            sourceUrl = change.sourceUrl, explanation = change.explanation,
                            impact = change.impact, recommendedAction = change.recommendedAction,
                            severity = change.severity, verification = change.verification,
                            accountApplicability = change.accountApplicability,
                        ))
                        Spacer(Modifier.height(10.dp))
                    }
                    if (detail.changes.isEmpty()) {
                        item {
                            EmptyState("No historical change", "Every detected edit is stored permanently. "
                                + "An empty history means the official text has not changed since the first crawl.",
                                RazaColors.Grey)
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(20.dp)) }
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.overviewItems(
    detail: FirmDetailDto, motion: Boolean,
) {
    item {
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            IntelligenceSphere(
                mode = if (detail.protection.status == "RED") SphereMode.ALERT else SphereMode.IDLE,
                animate = motion, size = 180.dp,
            )
        }
        Spacer(Modifier.height(8.dp))
        GlassSurface(accent = RazaColors.Gold) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                com.raza.propfirm.ui.components.KeyValue(
                    "Capital", formatMoney(detail.account?.capital ?: 0.0), Modifier.weight(1f))
                com.raza.propfirm.ui.components.KeyValue(
                    "Stage", if (detail.account?.stage == "funded") "MASTER / FUNDED" else "EVALUATION",
                    Modifier.weight(1f), RazaColors.Green)
            }
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                com.raza.propfirm.ui.components.KeyValue(
                    "Reward cycle",
                    detail.account?.rewardCycle?.replaceFirstChar { it.uppercase() } ?: "Biweekly",
                    Modifier.weight(1f))
                com.raza.propfirm.ui.components.KeyValue(
                    "Daily drawdown",
                    detail.account?.dailyDrawdownPct?.let { "$it%" } ?: "Not listed in seed",
                    Modifier.weight(1f))
                com.raza.propfirm.ui.components.KeyValue(
                    "Plan", detail.account?.plan ?: "Standard", Modifier.weight(0.7f))
            }
        }
        Spacer(Modifier.height(12.dp))
        GlassSurface(accent = RazaColors.Cyan) {
            Text("OFFICIAL SOURCE HEALTH", color = RazaColors.Cyan, fontSize = 9.sp,
                letterSpacing = 1.6.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            detail.sources.forEach { source ->
                Row(Modifier.padding(vertical = 4.dp), verticalAlignment = Alignment.Top) {
                    Box(
                        Modifier.padding(top = 5.dp).size(6.dp).clip(RoundedCornerShape(50))
                            .background(
                                when (source.lastStatus) {
                                    "ok" -> RazaColors.Green
                                    "access_issue" -> RazaColors.Red
                                    else -> RazaColors.Grey
                                }
                            )
                    )
                    Spacer(Modifier.width(8.dp))
                    Column(Modifier.weight(1f)) {
                        Text(source.label, color = RazaColors.Text, fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold)
                        Text(
                            if (source.lastStatus == "ok")
                                "Verified ${prettyDate(source.lastOkAt)}"
                            else "SOURCE ACCESS ISSUE · ${source.lastError?.take(90) ?: "not checked yet"}",
                            color = if (source.lastStatus == "ok") RazaColors.TextDim else RazaColors.Yellow,
                            fontSize = 9.sp, lineHeight = 12.sp,
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
    }
    items(detail.community.take(5), key = { it.url }) { report ->
        GlassSurface(accent = RazaColors.Electric) {
            Text(report.title, color = RazaColors.Text, fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(4.dp))
            Text(report.body.take(220), color = RazaColors.TextDim, fontSize = 11.sp, lineHeight = 15.sp)
            Spacer(Modifier.height(5.dp))
            Text("UNVERIFIED COMMUNITY REPORT · ${prettyDate(report.publishedAt)}",
                color = RazaColors.Yellow, fontSize = 8.5.sp)
        }
        Spacer(Modifier.height(10.dp))
    }
    item {
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(Color.White.copy(alpha = 0.04f))
                .clickable {
                    runCatching {
                        // Handled by caller-level link opener where available.
                    }
                }
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Outlined.OpenInNew, null, tint = RazaColors.TextDim, modifier = Modifier.size(13.dp))
            Spacer(Modifier.width(6.dp))
            Text(detail.website, color = RazaColors.TextDim, fontSize = 10.sp)
        }
        Spacer(Modifier.height(10.dp))
    }
}
