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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.raza.propfirm.ui.components.GlassSurface
import com.raza.propfirm.ui.components.PillLabel
import com.raza.propfirm.ui.components.SectionTitle
import com.raza.propfirm.ui.components.prettyDate
import com.raza.propfirm.ui.theme.RazaColors
import com.raza.propfirm.vm.MainViewModel
import com.raza.propfirm.vm.UiState

@Composable
fun SettingsScreen(state: UiState, vm: MainViewModel, motion: Boolean) {
    val prefs = vm.prefs
    var baseUrl by remember { mutableStateOf(prefs.baseUrl) }
    var apiKey by remember { mutableStateOf(prefs.apiKey) }
    val uriHandler = LocalUriHandler.current

    LazyColumn(
        Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 6.dp),
    ) {
        item {
            Spacer(Modifier.statusBarsPadding())
            Spacer(Modifier.height(10.dp))
            Text("SETTINGS", color = RazaColors.Text, fontSize = 22.sp,
                fontWeight = FontWeight.Bold, letterSpacing = 4.sp)
            Text("Monitoring · connection · appearance", color = RazaColors.TextDim, fontSize = 10.sp)
            Spacer(Modifier.height(16.dp))
        }

        item {
            GlassSurface(accent = RazaColors.Electric) {
                Text("BACKEND CONNECTION", color = RazaColors.Cyan, fontSize = 9.sp,
                    fontWeight = FontWeight.Bold, letterSpacing = 1.6.sp)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = baseUrl, onValueChange = { baseUrl = it },
                    label = { Text("Backend URL", fontSize = 11.sp) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                    colors = fieldColors(), modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = apiKey, onValueChange = { apiKey = it },
                    label = { Text("API key (optional)", fontSize = 11.sp) },
                    singleLine = true, colors = fieldColors(), modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ActionButton("SAVE & REFRESH", RazaColors.Electric) {
                        vm.saveConnection(baseUrl, apiKey)
                    }
                    ActionButton("TEST PDF", RazaColors.Gold) {
                        val url = baseUrl.trimEnd('/') + "/api/v1/reports/weekly.pdf"
                        runCatching { uriHandler.openUri(url) }
                            .onFailure { vm.saveConnection(baseUrl, apiKey) }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    "Use http://10.0.2.2:8000 for the Android emulator, or the public " +
                        "address of your FastAPI deployment.",
                    color = RazaColors.TextDim, fontSize = 9.5.sp, lineHeight = 13.sp,
                )
            }
            Spacer(Modifier.height(14.dp))
        }

        item {
            GlassSurface(accent = RazaColors.Gold) {
                Text("MONITORING", color = RazaColors.Gold, fontSize = 9.sp,
                    fontWeight = FontWeight.Bold, letterSpacing = 1.6.sp)
                Spacer(Modifier.height(8.dp))
                InfoRow("Official sweep", state.monitor?.schedules?.get("official") ?: "daily 09:00 PKT")
                InfoRow("Review sweep", state.monitor?.schedules?.get("trustpilot") ?: "weekly Monday 10:00 PKT")
                InfoRow("Time zone", state.monitor?.schedules?.get("timezone") ?: "Asia/Karachi")
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ActionButton("OFFICIAL NOW", RazaColors.Electric, enabled = state.runningJob == null) {
                        vm.runMonitor("official")
                    }
                    ActionButton("REVIEWS NOW", RazaColors.Gold, enabled = state.runningJob == null) {
                        vm.runMonitor("trustpilot")
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ActionButton("COMMUNITY", RazaColors.Cyan, enabled = state.runningJob == null) {
                        vm.runMonitor("community")
                    }
                    ActionButton("REFRESH DATA", RazaColors.Grey) { vm.refresh() }
                }
                if (state.runningJob != null) {
                    Spacer(Modifier.height(8.dp))
                    Text("Running ${state.runningJob} sweep on the backend…",
                        color = RazaColors.Cyan, fontSize = 10.sp)
                }
            }
            Spacer(Modifier.height(14.dp))
        }

        item {
            GlassSurface(accent = RazaColors.Cyan) {
                Text("NOTIFICATIONS", color = RazaColors.Cyan, fontSize = 9.sp,
                    fontWeight = FontWeight.Bold, letterSpacing = 1.6.sp)
                Spacer(Modifier.height(6.dp))
                ToggleRow("Official rule changes", prefs.notifyOfficial) {
                    vm.setNotifyOfficial(it)
                }
                ToggleRow("Trustpilot warnings", prefs.notifyTrustpilot) {
                    vm.setNotifyTrustpilot(it)
                }
                ToggleRow("Monitoring status", prefs.notifyMonitor) {
                    vm.setNotifyMonitor(it)
                }
                ToggleRow("Background sync (6h)", prefs.backgroundSync) {
                    vm.setBackgroundSync(it)
                    vm.refresh()
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    "Alerts are pulled by Android WorkManager, so they arrive with the app closed. " +
                        "Firebase Cloud Messaging can be added on the backend without an app change.",
                    color = RazaColors.TextDim, fontSize = 9.5.sp, lineHeight = 13.sp,
                )
            }
            Spacer(Modifier.height(14.dp))
        }

        item {
            GlassSurface(accent = RazaColors.Electric) {
                Text("APPEARANCE", color = RazaColors.Cyan, fontSize = 9.sp,
                    fontWeight = FontWeight.Bold, letterSpacing = 1.6.sp)
                ToggleRow("Reduce motion", prefs.reduceMotion) { vm.setReduceMotion(it) }
                Text(
                    if (motion) "Animations on. The sphere runs at a constant 60 FPS target."
                    else "Animations reduced. The sphere is static to save battery.",
                    color = RazaColors.TextDim, fontSize = 10.sp,
                )
            }
            Spacer(Modifier.height(14.dp))
        }

        item {
            SectionTitle("Source health", accent = RazaColors.Gold)
            Spacer(Modifier.height(8.dp))
        }
        items(state.sources, key = { it.firmSlug + it.url }) { source ->
            GlassSurface(accent = if (source.lastStatus == "ok") RazaColors.Green else RazaColors.Red) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("${source.firmSlug.replace("-", " ")} · ${source.label}",
                            color = RazaColors.Text, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        Text(
                            if (source.lastStatus == "ok") "Verified ${prettyDate(source.lastOkAt)}"
                            else "Access issue: ${source.lastError?.take(110) ?: "not checked"}",
                            color = if (source.lastStatus == "ok") RazaColors.TextDim else RazaColors.Yellow,
                            fontSize = 9.sp, lineHeight = 12.sp,
                        )
                    }
                    PillLabel(
                        if (source.lastStatus == "ok") "OK" else "BLOCKED",
                        if (source.lastStatus == "ok") RazaColors.Green else RazaColors.Red,
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
        }

        item {
            Spacer(Modifier.height(10.dp))
            SectionTitle("Recent monitor runs", accent = RazaColors.Cyan)
            Spacer(Modifier.height(8.dp))
        }
        items(state.monitor?.runs ?: emptyList(), key = { it.id }) { run ->
            GlassSurface(accent = if (run.status == "ok") RazaColors.Green else RazaColors.Yellow) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(run.kind.uppercase(), color = RazaColors.Cyan, fontSize = 9.sp,
                        fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp, modifier = Modifier.weight(1f))
                    Text(run.status.uppercase(), color = RazaColors.TextDim, fontSize = 9.sp)
                }
                Spacer(Modifier.height(5.dp))
                Text(
                    "${run.sourcesChecked} checked · ${run.sourcesFailed} access issue(s) · " +
                        "${run.changesDetected} change(s)",
                    color = RazaColors.Text, fontSize = 11.sp,
                )
                Text("${run.trigger} · ${prettyDate(run.finishedAt ?: run.startedAt)}",
                    color = RazaColors.TextDim, fontSize = 9.sp)
            }
            Spacer(Modifier.height(8.dp))
        }

        item {
            Spacer(Modifier.height(6.dp))
            GlassSurface(accent = RazaColors.Grey) {
                Text("ABOUT", color = RazaColors.TextDim, fontSize = 9.sp, letterSpacing = 1.6.sp)
                Spacer(Modifier.height(6.dp))
                Text("RAZA PROP FIRM INTELLIGENCE · v1.0.0", color = RazaColors.Text,
                    fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(6.dp))
                Text(
                    "Firm: FundingPips, FundedNext, The5ers, Alpha Capital Group, Maven. " +
                        "Total funded capital $220,000. This app shows officially verified text, " +
                        "detected changes and public community reports. It does not guarantee payouts " +
                        "and does not verify live trading compliance.",
                    color = RazaColors.TextDim, fontSize = 10.sp, lineHeight = 14.sp,
                )
                Spacer(Modifier.height(6.dp))
                Text("Last sync: ${prettyDate(state.lastSync?.let {
                    java.time.Instant.ofEpochMilli(it).toString()
                })}", color = RazaColors.TextDim, fontSize = 9.sp)
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun fieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = RazaColors.Electric,
    unfocusedBorderColor = Color.White.copy(alpha = 0.15f),
    focusedTextColor = RazaColors.Text,
    unfocusedTextColor = RazaColors.Text,
    focusedLabelColor = RazaColors.Cyan,
    unfocusedLabelColor = RazaColors.TextDim,
    cursorColor = RazaColors.Cyan,
)

@Composable
private fun InfoRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
        Text(label, color = RazaColors.TextDim, fontSize = 10.sp, modifier = Modifier.weight(1f))
        Text(value, color = RazaColors.Text, fontSize = 10.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, color = RazaColors.Text, fontSize = 12.sp, modifier = Modifier.weight(1f))
        Switch(
            checked = checked, onCheckedChange = onChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = RazaColors.Obsidian,
                checkedTrackColor = RazaColors.Cyan,
                uncheckedThumbColor = RazaColors.TextDim,
                uncheckedTrackColor = Color.White.copy(alpha = 0.08f),
            ),
        )
    }
}

@Composable
private fun ActionButton(
    text: String,
    accent: Color,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    Box(
        Modifier
            .height(36.dp)
            .clip(RoundedCornerShape(11.dp))
            .background(accent.copy(alpha = if (enabled) 0.16f else 0.05f))
            .border(1.dp, accent.copy(alpha = if (enabled) 0.55f else 0.2f), RoundedCornerShape(11.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = if (enabled) accent else RazaColors.TextDim, fontSize = 9.sp,
            fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
    }
}
