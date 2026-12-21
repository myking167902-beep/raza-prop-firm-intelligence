package com.raza.propfirm.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.raza.propfirm.data.ChangeDto
import com.raza.propfirm.ui.components.ChangeBanner
import com.raza.propfirm.ui.components.EmptyState
import com.raza.propfirm.ui.components.GlassSurface
import com.raza.propfirm.ui.components.StatusPill
import com.raza.propfirm.ui.theme.RazaColors
import com.raza.propfirm.ui.theme.statusColor
import com.raza.propfirm.ui.components.prettyDate
import com.raza.propfirm.vm.UiState

@Composable
fun IntelligenceScreen(
    state: UiState,
    onOpenFirm: (String) -> Unit,
    onMarkAllRead: () -> Unit,
) {
    val sections = listOf("PAYOUT PROTECTION", "TRUSTPILOT", "COMMUNITY", "RULE HISTORY")
    var tab by remember { mutableIntStateOf(0) }

    Column(Modifier.fillMaxWidth()) {
        Spacer(Modifier.statusBarsPadding())
        Column(Modifier.padding(horizontal = 18.dp)) {
            Spacer(Modifier.height(10.dp))
            Text("INTELLIGENCE", color = RazaColors.Text, fontSize = 22.sp,
                fontWeight = FontWeight.Bold, letterSpacing = 4.sp)
            Text(
                "Official rules · weekly reviews · documented changes",
                color = RazaColors.TextDim, fontSize = 10.sp, letterSpacing = 1.2.sp,
            )
            Spacer(Modifier.height(14.dp))
            com.raza.propfirm.ui.components.SegmentedTabs(
                tabs = listOf("PROTECTION", "TRUSTPILOT", "COMMUNITY", "HISTORY"),
                selected = tab, onSelect = { tab = it },
            )
            Spacer(Modifier.height(12.dp))
        }

        LazyColumn(
            Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 2.dp),
        ) {
            when (tab) {
                0 -> {
                    items(state.protection, key = { it.firmSlug }) { p ->
                        GlassSurface(
                            accent = statusColor(p.status), onClick = { onOpenFirm(p.firmSlug) },
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(p.firmName, color = RazaColors.Text, fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold)
                                    Text(
                                        p.accounts.firstOrNull()?.let {
                                            "${it.label} · ${'$'}${"%,.0f".format(it.capital)}"
                                        } ?: "Funded account",
                                        color = RazaColors.TextDim, fontSize = 11.sp,
                                    )
                                }
                                StatusPill(p.status)
                            }
                            Spacer(Modifier.height(10.dp))
                            p.reasons.take(3).forEach { reason ->
                                Row(Modifier.padding(vertical = 3.dp)) {
                                    Box(
                                        Modifier.padding(top = 5.dp).size(5.dp)
                                            .clip(RoundedCornerShape(50))
                                            .background(statusColor(reason.level))
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(reason.text, color = RazaColors.TextDim, fontSize = 11.sp,
                                        lineHeight = 15.sp)
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            Text(
                                "Trading compliance: not independently verified · Last verified ${prettyDate(p.lastVerified)}",
                                color = RazaColors.TextDim, fontSize = 9.sp,
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                    }
                    if (state.protection.isEmpty()) {
                        item {
                            EmptyState(
                                "No protection data",
                                "Run an official monitoring sweep from Settings. Status stays GREY until official text is verified.",
                                RazaColors.Grey,
                            )
                        }
                    }
                }
                1 -> {
                    items(state.trustpilot, key = { it.firmSlug }) { report ->
                        GlassSurface(accent = RazaColors.Gold, onClick = { onOpenFirm(report.firmSlug) }) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(report.firmName, color = RazaColors.Text, fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold)
                                    Text(
                                        report.summary ?: "No weekly report collected yet.",
                                        color = RazaColors.TextDim, fontSize = 11.sp, lineHeight = 15.sp,
                                    )
                                }
                                if (report.status == "ok") StatusPill("GREEN")
                                else StatusPill("GREY")
                            }
                            if (report.patterns != null) {
                                Spacer(Modifier.height(10.dp))
                                ChangeBanner(report.patterns, "YELLOW")
                            }
                            Spacer(Modifier.height(10.dp))
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Metric("Reviews", "${report.reviewsFound}", Modifier.weight(1f))
                                Metric("Negative", "${report.negative}", Modifier.weight(1f), RazaColors.Red)
                                Metric("Payout", "${report.payoutComplaints}", Modifier.weight(1f), RazaColors.Yellow)
                                Metric("Risk", "${report.riskComplaints}", Modifier.weight(1f), RazaColors.Yellow)
                            }
                            Spacer(Modifier.height(8.dp))
                            Text(
                                "Collected ${prettyDate(report.collectedAt)} · community reports are not official confirmation",
                                color = RazaColors.TextDim, fontSize = 9.sp,
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                    }
                    if (state.trustpilot.isEmpty()) {
                        item { EmptyState("Trustpilot not collected", "The weekly job runs Monday 10:00 PKT. If Trustpilot blocks the request the report shows SOURCE UNAVAILABLE.", RazaColors.Grey) }
                    }
                }
                2 -> {
                    items(state.community, key = { it.url }) { report ->
                        GlassSurface(accent = RazaColors.Electric) {
                            Text(report.title, color = RazaColors.Text, fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold)
                            Spacer(Modifier.height(5.dp))
                            Text(report.body.take(260), color = RazaColors.TextDim, fontSize = 11.sp,
                                lineHeight = 15.sp)
                            Spacer(Modifier.height(8.dp))
                            Text(
                                "UNVERIFIED COMMUNITY REPORT · ${report.platform.uppercase()} · ${prettyDate(report.publishedAt)}",
                                color = RazaColors.Yellow, fontSize = 8.5.sp, letterSpacing = 0.8.sp,
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(report.url, color = RazaColors.ElectricSoft, fontSize = 9.sp, maxLines = 1)
                        }
                        Spacer(Modifier.height(12.dp))
                    }
                    if (state.community.isEmpty()) {
                        item { EmptyState("Community feed empty", "Run a community sweep from Settings. Reports are stored with their original link and date.", RazaColors.Grey) }
                    }
                }
                else -> {
                    items(state.changes, key = { it.id }) { change ->
                        ChangeCard(change)
                        Spacer(Modifier.height(12.dp))
                    }
                    if (state.changes.isEmpty()) {
                        item { EmptyState("No changes stored", "The daily comparison at 09:00 PKT stores every added, modified and removed rule. The first crawl is a baseline.", RazaColors.Grey) }
                    }
                }
            }
            item { Spacer(Modifier.height(20.dp)) }
        }
    }
}

@Composable
fun Metric(label: String, value: String, modifier: Modifier = Modifier, color: Color = RazaColors.Text) {
    Column(
        modifier
            .clip(RoundedCornerShape(10.dp))
            .background(Color.White.copy(alpha = 0.04f))
            .padding(8.dp),
    ) {
        Text(label.uppercase(), color = RazaColors.TextDim, fontSize = 8.sp, letterSpacing = 0.8.sp)
        Text(value, color = color, fontSize = 15.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun ChangeCard(change: ChangeDto) {
    GlassSurface(accent = statusColor(if (change.severity == "high") "YELLOW" else "GREEN")) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                change.category.replace("_", " "),
                color = RazaColors.Cyan, fontSize = 9.sp, fontWeight = FontWeight.Bold,
                letterSpacing = 1.2.sp, modifier = Modifier.weight(1f),
            )
            Text(change.changeType.uppercase(), color = RazaColors.Gold, fontSize = 9.sp,
                fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
        }
        Spacer(Modifier.height(8.dp))
        Text(change.explanation, color = RazaColors.Text, fontSize = 13.sp, lineHeight = 18.sp)
        if (change.previousText != null) {
            Spacer(Modifier.height(8.dp))
            Text("PREVIOUS", color = RazaColors.TextDim, fontSize = 8.sp, letterSpacing = 1.sp)
            Text(change.previousText, color = RazaColors.TextDim, fontSize = 11.sp, lineHeight = 15.sp,
                maxLines = 4)
        }
        if (change.newText != null) {
            Spacer(Modifier.height(6.dp))
            Text("UPDATED", color = RazaColors.TextDim, fontSize = 8.sp, letterSpacing = 1.sp)
            Text(change.newText, color = RazaColors.Text, fontSize = 11.sp, lineHeight = 15.sp,
                maxLines = 4)
        }
        Spacer(Modifier.height(8.dp))
        Text(change.impact, color = RazaColors.Yellow, fontSize = 11.sp, lineHeight = 15.sp)
        Spacer(Modifier.height(6.dp))
        Text(
            "Action: ${change.recommendedAction}",
            color = RazaColors.TextDim, fontSize = 10.sp, lineHeight = 14.sp,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            "${prettyDate(change.detectedAt)} · ${change.verification.replace("_", " ")} · " +
                change.accountApplicability,
            color = RazaColors.TextDim, fontSize = 8.5.sp, lineHeight = 12.sp,
        )
        Spacer(Modifier.height(3.dp))
        Text(change.sourceUrl, color = RazaColors.ElectricSoft, fontSize = 8.5.sp, maxLines = 1)
    }
}
