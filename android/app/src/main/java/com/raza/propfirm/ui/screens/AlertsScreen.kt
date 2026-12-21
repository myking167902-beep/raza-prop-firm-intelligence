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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.raza.propfirm.ui.components.EmptyState
import com.raza.propfirm.ui.components.GlassSurface
import com.raza.propfirm.ui.components.prettyDate
import com.raza.propfirm.ui.theme.RazaColors
import com.raza.propfirm.vm.UiState

@Composable
fun AlertsScreen(
    state: UiState,
    onMarkRead: (Int) -> Unit,
    onMarkAll: () -> Unit,
) {
    LazyColumn(
        Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 6.dp),
    ) {
        item {
            Spacer(Modifier.statusBarsPadding())
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("ALERTS", color = RazaColors.Text, fontSize = 22.sp,
                        fontWeight = FontWeight.Bold, letterSpacing = 4.sp)
                    Text("${state.unread} unread · official and community intelligence",
                        color = RazaColors.TextDim, fontSize = 10.sp)
                }
                if (state.unread > 0) {
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(RazaColors.Electric.copy(alpha = 0.18f))
                            .border(1.dp, RazaColors.Electric.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                            .clickable(onClick = onMarkAll)
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                    ) {
                        Text("MARK ALL", color = RazaColors.Cyan, fontSize = 9.sp,
                            fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }

        items(state.alerts, key = { it.id }) { alert ->
            val accent = when (alert.severity) {
                "high" -> RazaColors.Red
                "medium" -> RazaColors.Yellow
                else -> RazaColors.Cyan
            }
            GlassSurface(accent = if (alert.read) RazaColors.Grey else accent,
                onClick = { if (!alert.read) onMarkRead(alert.id) }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier
                            .size(7.dp)
                            .clip(RoundedCornerShape(50))
                            .background(if (alert.read) RazaColors.Grey else accent)
                    )
                    Spacer(Modifier.size(8.dp))
                    Text(
                        alert.kind.replace("_", " ").uppercase(),
                        color = if (alert.read) RazaColors.TextDim else accent,
                        fontSize = 8.5.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp,
                        modifier = Modifier.weight(1f),
                    )
                    Text(prettyDate(alert.createdAt), color = RazaColors.TextDim, fontSize = 8.5.sp)
                }
                Spacer(Modifier.height(8.dp))
                Text(alert.title, color = RazaColors.Text, fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold, lineHeight = 17.sp)
                Spacer(Modifier.height(4.dp))
                Text(alert.body, color = RazaColors.TextDim, fontSize = 11.sp, lineHeight = 15.sp)
                if (!alert.read) {
                    Spacer(Modifier.height(8.dp))
                    Text("TAP TO MARK READ", color = RazaColors.TextDim, fontSize = 8.sp,
                        letterSpacing = 1.sp)
                }
            }
            Spacer(Modifier.height(10.dp))
        }

        if (state.alerts.isEmpty()) {
            item {
                EmptyState(
                    "No alerts yet",
                    "Rule changes and weekly review patterns appear here. Background sync checks the backend every six hours.",
                    RazaColors.Cyan,
                )
            }
            item { Spacer(Modifier.height(12.dp)) }
            item {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(120.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(Brush.verticalGradient(listOf(RazaColors.Electric.copy(alpha = 0.16f), Color.Transparent))),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("ALERT FEED STANDBY", color = RazaColors.TextDim, fontSize = 9.sp,
                        letterSpacing = 2.sp)
                }
            }
        }
        item { Spacer(Modifier.height(24.dp)) }
    }
}
