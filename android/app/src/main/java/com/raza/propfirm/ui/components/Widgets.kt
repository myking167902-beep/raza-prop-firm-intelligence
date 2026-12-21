package com.raza.propfirm.ui.components

import android.text.format.DateUtils
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.raza.propfirm.ui.theme.RazaColors
import com.raza.propfirm.ui.theme.statusColor
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

fun formatMoney(value: Double): String =
    "$" + "%,.0f".format(value)

fun prettyDate(iso: String?): String {
    if (iso.isNullOrBlank()) return "Not verified yet"
    return runCatching {
        val instant = Instant.parse(iso)
        val local = instant.atZone(ZoneId.systemDefault())
        val fmt = DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm")
        val suffix = local.format(fmt)
        if (Duration.between(instant, Instant.now()).toDays() < 7) {
            val relative = DateUtils.getRelativeTimeSpanString(
                instant.toEpochMilli(), System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS
            )
            "$suffix · $relative"
        } else suffix
    }.getOrElse { iso.take(16).replace("T", " ") }
}

/** Animated count-up number for the capital figure. */
@Composable
fun AnimatedNumber(value: Double, modifier: Modifier = Modifier, prefix: String = "$") {
    var target by remember { mutableFloatStateOf(0f) }
    val animated by animateFloatAsState(
        targetValue = if (target == 0f) 0f else value.toFloat(),
        animationSpec = tween(1100), label = "countup",
    )
    androidx.compose.runtime.LaunchedEffect(value) { target = value.toFloat() }
    Text(
        prefix + "%,.0f".format(animated.roundToInt().toDouble()),
        modifier = modifier,
        color = RazaColors.Text,
        fontSize = 38.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.sp,
    )
}

@Composable
fun StatTile(
    label: String,
    value: String,
    accent: Color = RazaColors.Electric,
    icon: ImageVector? = null,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White.copy(alpha = 0.045f))
            .border(1.dp, Color.White.copy(alpha = 0.07f), RoundedCornerShape(16.dp))
            .padding(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(13.dp))
                Spacer(Modifier.width(5.dp))
            }
            Text(label.uppercase(), color = RazaColors.TextDim, fontSize = 8.5.sp,
                fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp, maxLines = 1)
        }
        Spacer(Modifier.height(6.dp))
        Text(value, color = RazaColors.Text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold,
            maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
fun BrandHeader(
    unread: Int,
    subtitle: String,
    onAlerts: () -> Unit,
    onRefresh: () -> Unit,
    refreshing: Boolean,
) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .size(42.dp)
                .clip(RoundedCornerShape(13.dp))
                .background(Brush.linearGradient(listOf(RazaColors.Electric.copy(alpha = 0.6f), Color(0xFF08101F))))
                .border(1.dp, RazaColors.Gold.copy(alpha = 0.5f), RoundedCornerShape(13.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Text("R", color = RazaColors.Gold, fontWeight = FontWeight.Bold, fontSize = 20.sp)
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text("RAZA", color = RazaColors.Text, fontSize = 16.sp, fontWeight = FontWeight.Bold,
                letterSpacing = 3.sp)
            Text(subtitle, color = RazaColors.TextDim, fontSize = 9.sp, letterSpacing = 1.4.sp,
                maxLines = 1)
        }
        IconAction(
            icon = Icons.Outlined.Notifications,
            badge = unread,
            onClick = onAlerts,
        )
        Spacer(Modifier.width(8.dp))
        IconAction(
            icon = Icons.Outlined.Refresh,
            badge = 0,
            spinning = refreshing,
            onClick = onRefresh,
        )
    }
}

@Composable
fun IconAction(
    icon: ImageVector,
    badge: Int,
    onClick: () -> Unit,
    spinning: Boolean = false,
) {
    val rotation by animateFloatAsState(
        targetValue = if (spinning) 360f else 0f,
        animationSpec = tween(900), label = "spin",
    )
    Box(
        Modifier
            .size(40.dp)
            .clip(RoundedCornerShape(13.dp))
            .background(Color.White.copy(alpha = 0.05f))
            .border(1.dp, Color.White.copy(alpha = 0.09f), RoundedCornerShape(13.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            icon, contentDescription = null, tint = RazaColors.Text,
            modifier = Modifier.size(19.dp).rotate(rotation),
        )
        if (badge > 0) {
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .size(16.dp)
                    .clip(RoundedCornerShape(50))
                    .background(RazaColors.Red),
                contentAlignment = Alignment.Center,
            ) {
                Text(if (badge > 9) "9+" else "$badge", color = Color.White, fontSize = 8.sp,
                    fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun EmptyState(title: String, body: String, accent: Color = RazaColors.Grey) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Color.White.copy(alpha = 0.03f))
            .border(1.dp, accent.copy(alpha = 0.25f), RoundedCornerShape(20.dp))
            .padding(20.dp),
    ) {
        Text(title.uppercase(), color = accent, fontSize = 11.sp, fontWeight = FontWeight.Bold,
            letterSpacing = 1.4.sp)
        Spacer(Modifier.height(6.dp))
        Text(body, color = RazaColors.TextDim, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
fun ChangeBanner(text: String, level: String) {
    val color = statusColor(level)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(color.copy(alpha = 0.10f))
            .border(1.dp, color.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
            .padding(12.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Icon(
            Icons.Outlined.WarningAmber,
            contentDescription = null, tint = color, modifier = Modifier.size(15.dp),
        )
        Spacer(Modifier.width(8.dp))
        Text(text, color = RazaColors.Text, fontSize = 12.sp, lineHeight = 17.sp)
    }
}

@Composable
fun SegmentedTabs(
    tabs: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White.copy(alpha = 0.04f))
            .border(1.dp, Color.White.copy(alpha = 0.06f), RoundedCornerShape(14.dp))
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        tabs.forEachIndexed { index, label ->
            val active = index == selected
            Box(
                Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(11.dp))
                    .background(
                        if (active) Brush.verticalGradient(
                            listOf(RazaColors.Electric.copy(alpha = 0.35f), Color.Transparent)
                        ) else Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent))
                    )
                    .clickable { onSelect(index) }
                    .padding(vertical = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    label,
                    color = if (active) RazaColors.Text else RazaColors.TextDim,
                    fontSize = 10.sp, fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
fun AnimatedSwitcher(key: String, content: @Composable () -> Unit) {
    AnimatedContent(
        targetState = key,
        transitionSpec = {
            (fadeIn(tween(260)) + slideInVertically(tween(260)) { it / 18 })
                .togetherWith(fadeOut(tween(160)) + slideOutVertically(tween(160)) { -it / 24 })
        },
        label = "switch",
    ) { content() }
}
