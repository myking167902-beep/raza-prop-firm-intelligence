package com.raza.propfirm.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.HourglassEmpty
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.raza.propfirm.data.FirmCardDto
import com.raza.propfirm.ui.components.AnimatedNumber
import com.raza.propfirm.ui.components.BrandHeader
import com.raza.propfirm.ui.components.GlassSurface
import com.raza.propfirm.ui.components.IntelligenceSphere
import com.raza.propfirm.ui.components.KeyValue
import com.raza.propfirm.ui.components.Monogram
import com.raza.propfirm.ui.components.SectionTitle
import com.raza.propfirm.ui.components.SphereMode
import com.raza.propfirm.ui.components.StatTile
import com.raza.propfirm.ui.components.StatusPill
import com.raza.propfirm.ui.components.formatMoney
import com.raza.propfirm.ui.components.prettyDate
import com.raza.propfirm.ui.theme.RazaColors
import com.raza.propfirm.ui.theme.accentColor
import com.raza.propfirm.vm.SphereModeKind
import com.raza.propfirm.vm.UiState

@Composable
fun HomeScreen(
    state: UiState,
    motion: Boolean,
    onOpenFirm: (String) -> Unit,
    onRefresh: () -> Unit,
    onAlerts: () -> Unit,
    onMonitor: (String) -> Unit,
) {
    val dashboard = state.dashboard
    LazyColumn(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 6.dp),
    ) {
        item {
            Spacer(Modifier.statusBarsPadding())
            Spacer(Modifier.height(8.dp))
            BrandHeader(
                unread = state.unread,
                subtitle = "FUNDED ACCOUNT COMMAND CENTRE",
                onAlerts = onAlerts,
                onRefresh = onRefresh,
                refreshing = state.refreshing,
            )
        }

        item {
            Spacer(Modifier.height(20.dp))
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    "RAZA PROP FIRM",
                    color = RazaColors.Text, fontSize = 22.sp, fontWeight = FontWeight.Bold,
                    letterSpacing = 4.sp, textAlign = TextAlign.Center,
                )
                Text(
                    "INTELLIGENCE",
                    color = RazaColors.Gold, fontSize = 26.sp, fontWeight = FontWeight.Bold,
                    letterSpacing = 9.sp, textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    "YOUR FUNDED ACCOUNTS. YOUR RULES. YOUR PROTECTION.",
                    color = RazaColors.TextDim, fontSize = 9.sp, letterSpacing = 1.6.sp,
                    textAlign = TextAlign.Center,
                )
            }
        }

        item {
            Spacer(Modifier.height(10.dp))
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                IntelligenceSphere(
                    mode = when (state.sphereMode) {
                        SphereModeKind.MONITORING -> SphereMode.MONITORING
                        SphereModeKind.ALERT -> SphereMode.ALERT
                        SphereModeKind.COMPLETE -> SphereMode.COMPLETE
                        SphereModeKind.IDLE -> SphereMode.IDLE
                    },
                    animate = motion,
                    size = 236.dp,
                )
                Column(
                    Modifier.fillMaxWidth().padding(top = 136.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        "TOTAL FUNDED CAPITAL",
                        color = RazaColors.TextDim, fontSize = 9.sp, letterSpacing = 2.sp,
                    )
                    AnimatedNumber(dashboard?.totalFundedCapital ?: 0.0)
                    Text(
                        when (state.sphereMode) {
                            SphereModeKind.MONITORING -> "MONITORING IN PROGRESS"
                            SphereModeKind.ALERT -> "ATTENTION REQUIRED"
                            SphereModeKind.COMPLETE -> "INTELLIGENCE SYNCHRONISED"
                            SphereModeKind.IDLE -> "STANDBY"
                        },
                        color = RazaColors.Cyan, fontSize = 9.sp, letterSpacing = 1.6.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }

        item {
            Spacer(Modifier.height(6.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatTile(
                    label = "Active accounts",
                    value = "${dashboard?.activeFundedAccounts ?: 5}",
                    accent = RazaColors.Cyan,
                    icon = Icons.Outlined.Shield,
                    modifier = Modifier.weight(1f),
                )
                StatTile(
                    label = "Official monitoring",
                    value = if (dashboard?.officialMonitoring?.state == "live") "LIVE" else "SCHEDULED",
                    accent = RazaColors.Electric,
                    icon = Icons.Outlined.HourglassEmpty,
                    modifier = Modifier.weight(1f),
                )
            }
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatTile(
                    label = "Trustpilot",
                    value = "WEEKLY",
                    accent = RazaColors.Gold,
                    modifier = Modifier.weight(1f),
                )
                StatTile(
                    label = "New updates",
                    value = "${dashboard?.newOfficialUpdates ?: 0}",
                    accent = RazaColors.Gold,
                    icon = Icons.Outlined.NotificationsActive,
                    modifier = Modifier.weight(1f),
                )
                StatTile(
                    label = "Community",
                    value = "${dashboard?.newCommunityWarnings ?: 0}",
                    accent = RazaColors.Red,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        item {
            Spacer(Modifier.height(14.dp))
            GlassSurface(accent = RazaColors.Cyan) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.CheckCircle, null, tint = RazaColors.Green, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(7.dp))
                    KeyValue(
                        "Last successful check",
                        prettyDate(dashboard?.lastSuccessfulCheck),
                        Modifier.weight(1f),
                    )
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    KeyValue(
                        "Official sweep",
                        dashboard?.officialMonitoring?.schedule ?: "09:00 PKT daily",
                        Modifier.weight(1f),
                    )
                    KeyValue(
                        "Review sweep",
                        dashboard?.trustpilotMonitoring?.schedule ?: "Monday 10:00 PKT",
                        Modifier.weight(1f),
                    )
                }
                if (state.error != null) {
                    Spacer(Modifier.height(10.dp))
                    Text(state.error, color = RazaColors.Yellow, fontSize = 11.sp, lineHeight = 15.sp)
                }
            }
        }

        item {
            Spacer(Modifier.height(18.dp))
            SectionTitle("Funded accounts", accent = RazaColors.Gold)
            Spacer(Modifier.height(8.dp))
        }

        items(dashboard?.firms ?: emptyList(), key = { it.slug }) { firm ->
            FirmCard(firm = firm, motion = motion, onClick = { onOpenFirm(firm.slug) })
            Spacer(Modifier.height(12.dp))
        }

        if (dashboard == null) {
            item {
                GlassSurface(accent = RazaColors.Grey) {
                    Text(
                        if (state.loading) "Connecting to the intelligence backend…"
                        else "No data yet. Set the backend URL in Settings and refresh.",
                        color = RazaColors.TextDim, fontSize = 13.sp,
                    )
                }
                Spacer(Modifier.height(12.dp))
            }
        }

        item {
            Spacer(Modifier.height(6.dp))
            Text(
                "Account configurations are fixed to your five funded accounts. " +
                    "Rule text, changes and reviews come only from the sources the backend could verify.",
                color = RazaColors.TextDim, fontSize = 10.sp, lineHeight = 14.sp,
            )
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
fun FirmCard(firm: FirmCardDto, motion: Boolean, onClick: () -> Unit) {
    val accent = accentColor(firm.accent)
    GlassSurface(accent = accent, onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Monogram(firm.name, accent)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(firm.name, color = RazaColors.Text, fontSize = 15.sp, fontWeight = FontWeight.Bold,
                    letterSpacing = 0.4.sp)
                Text(
                    "${firm.account?.program ?: "Funded"} · ${formatMoney(firm.account?.capital ?: 0.0)}",
                    color = RazaColors.TextDim, fontSize = 11.sp,
                )
            }
            StatusPill(firm.protectionStatus)
        }
        Spacer(Modifier.height(14.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(Brush.horizontalGradient(listOf(accent.copy(alpha = 0.5f), Color.Transparent)))
        )
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            KeyValue("Master status", if (firm.account?.stage == "funded") "FUNDED" else "EVALUATION",
                Modifier.weight(1f), RazaColors.Green)
            KeyValue("Reward", firm.account?.rewardCycle?.replaceFirstChar { it.uppercase() } ?: "Biweekly",
                Modifier.weight(1f))
            KeyValue("Sources", "${firm.sourcesOk}/${firm.sourcesTotal}",
                Modifier.weight(0.7f), if (firm.sourcesOk > 0) RazaColors.Text else RazaColors.Yellow)
        }
        Spacer(Modifier.height(12.dp))
        Text(
            "Last verified: ${prettyDate(firm.lastVerified)}",
            color = RazaColors.TextDim, fontSize = 10.sp,
        )
        val update = firm.latestUpdate
        if (update != null) {
            Spacer(Modifier.height(8.dp))
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(accent.copy(alpha = 0.10f))
                    .padding(10.dp),
                verticalAlignment = Alignment.Top,
            ) {
                Box(
                    Modifier
                        .padding(top = 3.dp)
                        .size(6.dp)
                        .clip(RoundedCornerShape(50))
                        .background(if (update.severity == "high") RazaColors.Red else RazaColors.Cyan)
                )
                Spacer(Modifier.width(8.dp))
                Column {
                    Text(
                        update.category.replace("_", " ") + " · " + update.changeType.uppercase(),
                        color = RazaColors.Text, fontSize = 9.sp, fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp,
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(update.summary, color = RazaColors.TextDim, fontSize = 11.sp, lineHeight = 15.sp,
                        maxLines = 3)
                }
            }
        } else {
            Spacer(Modifier.height(8.dp))
            Text(
                "No official change recorded yet. Latest verified rules are available inside.",
                color = RazaColors.TextDim, fontSize = 10.sp,
            )
        }
    }
}
