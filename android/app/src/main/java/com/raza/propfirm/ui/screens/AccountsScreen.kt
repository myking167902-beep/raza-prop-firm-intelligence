package com.raza.propfirm.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.raza.propfirm.ui.components.BrandHeader
import com.raza.propfirm.ui.components.GlassSurface
import com.raza.propfirm.ui.components.KeyValue
import com.raza.propfirm.ui.components.SectionTitle
import com.raza.propfirm.ui.components.formatMoney
import com.raza.propfirm.ui.components.prettyDate
import com.raza.propfirm.ui.theme.RazaColors
import com.raza.propfirm.vm.UiState

@Composable
fun AccountsScreen(
    state: UiState,
    motion: Boolean,
    onOpenFirm: (String) -> Unit,
    onRefresh: () -> Unit,
) {
    val dashboard = state.dashboard
    LazyColumn(
        Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 6.dp),
    ) {
        item {
            Spacer(Modifier.statusBarsPadding())
            Spacer(Modifier.height(8.dp))
            BrandHeader(
                unread = state.unread, subtitle = "FIVE FUNDED ACCOUNTS",
                onAlerts = {}, onRefresh = onRefresh, refreshing = state.refreshing,
            )
            Spacer(Modifier.height(18.dp))
            SectionTitle("Portfolio", accent = RazaColors.Gold)
            Spacer(Modifier.height(8.dp))
            GlassSurface(accent = RazaColors.Gold) {
                Text("TOTAL FUNDED CAPITAL", color = RazaColors.TextDim, fontSize = 9.sp, letterSpacing = 2.sp)
                Spacer(Modifier.height(4.dp))
                Text(
                    formatMoney(dashboard?.totalFundedCapital ?: 0.0),
                    color = RazaColors.Text, fontSize = 32.sp, fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.height(10.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KeyValue("Accounts", "${dashboard?.activeFundedAccounts ?: 0}", Modifier.weight(1f))
                    KeyValue("Stage", "FUNDED / MASTER", Modifier.weight(1f))
                    KeyValue("Rewards", "BIWEEKLY", Modifier.weight(1f))
                }
            }
            Spacer(Modifier.height(18.dp))
            SectionTitle("Account intelligence", accent = RazaColors.Cyan)
            Spacer(Modifier.height(8.dp))
        }

        items(dashboard?.firms ?: emptyList(), key = { it.slug }) { firm ->
            FirmCard(firm = firm, motion = motion, onClick = { onOpenFirm(firm.slug) })
            Spacer(Modifier.height(12.dp))
        }

        item {
            if (dashboard == null) {
                GlassSurface(accent = RazaColors.Grey) {
                    Text("Accounts load from the backend. Set the server address in Settings.",
                        color = RazaColors.TextDim, fontSize = 13.sp)
                }
            } else {
                Text(
                    "Live trading compliance is not verified. These cards show documented account " +
                        "configuration and the newest verified official text only.",
                    color = RazaColors.TextDim, fontSize = 10.sp, lineHeight = 14.sp,
                )
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}
