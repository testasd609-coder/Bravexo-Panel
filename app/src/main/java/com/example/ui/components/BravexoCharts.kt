package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.CompareArrows
import androidx.compose.material.icons.automirrored.outlined.ShowChart
import androidx.compose.material.icons.outlined.AdsClick
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Percent
import androidx.compose.material.icons.outlined.PhoneInTalk
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ChartDisplayMode
import com.example.data.ClientPanelSnapshot
import com.example.data.TelemetryMetric
import com.example.data.TelemetryPoint
import com.example.data.TelemetryRange
import com.example.ui.i18n.AppStrings
import com.example.ui.theme.BravexoColors
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Bravexo 4K Growth Telemetry interactive chart card ("Widoczność, Ruch i Konwersje w Czasie").
 * Mirrors bravexo.pl's range controls (7D/14D/30D), chart modes (Hybryda/Porównanie/Słupki/Trend 7D),
 * 5 metric selector pills, touch-to-inspect crosshair, and authentic empty state when awaiting GSC data.
 */
@Composable
fun GrowthTelemetryChartCard(
    snapshot: ClientPanelSnapshot,
    selectedRange: TelemetryRange,
    selectedMode: ChartDisplayMode,
    selectedMetric: TelemetryMetric,
    onSelectRange: (TelemetryRange) -> Unit,
    onSelectMode: (ChartDisplayMode) -> Unit,
    onSelectMetric: (TelemetryMetric) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = BravexoColors.current
    val strings = AppStrings.current

    val displayedPoints = remember(snapshot.telemetryPoints, selectedRange) {
        if (snapshot.telemetryPoints.size <= selectedRange.days) {
            snapshot.telemetryPoints
        } else {
            snapshot.telemetryPoints.takeLast(selectedRange.days)
        }
    }

    val hasLiveData = displayedPoints.isNotEmpty()
    val isLiveMetricState = hasLiveData || !snapshot.telemetryAwaitingGsc
    var inspectedIndex by remember(displayedPoints, selectedMetric, selectedMode) {
        mutableIntStateOf((displayedPoints.lastIndex).coerceAtLeast(0))
    }

    val statusText = remember(snapshot.telemetryStatusLabel, isLiveMetricState, strings) {
        when {
            snapshot.telemetryStatusLabel.isNotBlank() -> snapshot.telemetryStatusLabel
            isLiveMetricState -> strings.telemetryLiveBadge
            else -> strings.telemetryAwaitingBadge
        }
    }

    BravexoGlassCard(
        modifier = modifier.testTag("growth_telemetry_card"),
        borderColor = palette.borderGlow.copy(alpha = 0.52f),
        contentPadding = PaddingValues(18.dp),
    ) {
        // Eyebrow + live status badges
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BravexoBadgePill(
                text = strings.telemetryEyebrow,
                dotColor = palette.primary,
            )
            BravexoBadgePill(
                text = statusText,
                dotColor = if (isLiveMetricState) palette.emerald else palette.amber,
                containerColor = if (isLiveMetricState) palette.emeraldSoft else palette.cardElevated,
                borderColor = if (isLiveMetricState) palette.emeraldBorder else palette.borderSubtle,
                textColor = if (isLiveMetricState) palette.emerald else palette.textSecondary,
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = strings.telemetryTitle,
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = palette.textPrimary,
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = "${snapshot.projectName.ifBlank { "Bravexo" }} · ${snapshot.projectDomain.ifBlank { "bravexo.pl" }} · ${strings.telemetrySubtitle}",
            style = MaterialTheme.typography.bodySmall,
            color = palette.textSecondary,
        )

        Spacer(modifier = Modifier.height(14.dp))

        // Range pills (7D / 14D / 30D) + Chart display mode chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Segmented Range Picker
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(palette.inputBg)
                    .border(1.dp, palette.borderSubtle, RoundedCornerShape(14.dp))
                    .padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                TelemetryRange.entries.forEach { range ->
                    val active = range == selectedRange
                    Box(
                        modifier = Modifier
                            .testTag("telemetry_range_${range.label.lowercase()}")
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (active) palette.primary else Color.Transparent)
                            .clickable(role = Role.RadioButton) { onSelectRange(range) }
                            .padding(horizontal = 11.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = range.label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            ),
                            color = if (active) palette.onCta else palette.textSecondary,
                        )
                    }
                }
            }

            // Chart Mode Pills
            val modeOptions = listOf(
                Triple(ChartDisplayMode.HYBRID, strings.telemetryModeHybrid, Icons.Outlined.Layers),
                Triple(ChartDisplayMode.COMPARISON, strings.telemetryModeCompare, Icons.AutoMirrored.Outlined.CompareArrows),
                Triple(ChartDisplayMode.BARS, strings.telemetryModeBars, Icons.Outlined.BarChart),
                Triple(ChartDisplayMode.TREND_7D, strings.telemetryModeTrend, Icons.AutoMirrored.Outlined.ShowChart),
            )
            modeOptions.forEach { (mode, label, icon) ->
                val active = mode == selectedMode
                Surface(
                    onClick = { onSelectMode(mode) },
                    modifier = Modifier.testTag("telemetry_mode_${mode.name.lowercase()}"),
                    shape = RoundedCornerShape(12.dp),
                    color = if (active) palette.pillBg else palette.inputBg,
                    border = BorderStroke(
                        1.dp,
                        if (active) palette.primaryBright.copy(alpha = 0.75f) else palette.borderSubtle,
                    ),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = if (active) palette.primaryBright else palette.textMuted,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            ),
                            color = if (active) palette.primaryBright else palette.textSecondary,
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // 5 Interactive Metric Selector Cards
        val metricItems = listOf(
            MetricPillData(TelemetryMetric.IMPRESSIONS, strings.telemetryMetricImpressions, snapshot.visibility30d, Icons.Outlined.Visibility, palette.primary),
            MetricPillData(TelemetryMetric.CLICKS, strings.telemetryMetricClicks, snapshot.googleClicks30d, Icons.Outlined.AdsClick, palette.primaryBright),
            MetricPillData(TelemetryMetric.CTR, strings.telemetryMetricCtr, snapshot.ctrPercent, Icons.Outlined.Percent, palette.amber),
            MetricPillData(TelemetryMetric.POSITION, strings.telemetryMetricPosition, snapshot.avgPosition, Icons.Outlined.Search, palette.textPrimary),
            MetricPillData(TelemetryMetric.LEADS, strings.telemetryMetricLeads, snapshot.leadsPhones30d, Icons.Outlined.PhoneInTalk, palette.emerald),
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            metricItems.forEach { item ->
                val active = item.metric == selectedMetric
                Surface(
                    onClick = { onSelectMetric(item.metric) },
                    modifier = Modifier.testTag("telemetry_metric_${item.metric.name.lowercase()}"),
                    shape = RoundedCornerShape(14.dp),
                    color = if (active) palette.pillBg else palette.inputBg,
                    border = BorderStroke(
                        width = if (active) 1.3.dp else 1.dp,
                        color = if (active) item.accent else palette.borderSubtle,
                    ),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(item.accent.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = item.icon,
                                contentDescription = null,
                                tint = item.accent,
                                modifier = Modifier.size(15.dp),
                            )
                        }
                        Column {
                            Text(
                                text = item.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textSecondary,
                                maxLines = 1,
                            )
                            Text(
                                text = item.value,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = palette.textPrimary,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        if (!hasLiveData && snapshot.telemetryAwaitingGsc) {
            TelemetryEmptyCanvasBox(
                title = strings.telemetryEmptyTitle,
                body = strings.telemetryEmptyBody,
            )
        } else if (!hasLiveData) {
            LiveKpiSummaryBarsChart(
                snapshot = snapshot,
                selectedMetric = selectedMetric,
            )
        } else {
            val activeAccent = metricItems.firstOrNull { it.metric == selectedMetric }?.accent ?: palette.primary
            val safeIdx = inspectedIndex.coerceIn(0, displayedPoints.lastIndex)
            val inspectedPoint = displayedPoints[safeIdx]

            // Inspected Day Header / Legend Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(palette.inputBg)
                    .border(1.dp, palette.borderSubtle, RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (selectedMode == ChartDisplayMode.COMPARISON) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        LegendDot(color = palette.primary, label = strings.telemetryMetricImpressions)
                        LegendDot(color = palette.primaryBright, label = strings.telemetryMetricClicks)
                        LegendDot(color = palette.emerald, label = strings.telemetryMetricLeads)
                    }
                } else {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(activeAccent),
                        )
                        Text(
                            text = inspectedPoint.label,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.textSecondary,
                        )
                    }
                    Text(
                        text = formatMetricValue(inspectedPoint.valueFor(selectedMetric), selectedMetric),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = activeAccent,
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Interactive Canvas Chart
            InteractiveTelemetryCanvas(
                points = displayedPoints,
                mode = selectedMode,
                metric = selectedMetric,
                accentColor = activeAccent,
                secondaryColor = palette.primaryBright,
                tertiaryColor = palette.emerald,
                gridColor = palette.borderSubtle,
                inspectedIndex = safeIdx,
                onInspectIndex = { inspectedIndex = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(206.dp),
            )

            Spacer(modifier = Modifier.height(8.dp))

            // X-axis Labels (start / middle / end)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = displayedPoints.first().label,
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textMuted,
                )
                if (displayedPoints.size >= 3) {
                    Text(
                        text = displayedPoints[displayedPoints.size / 2].label,
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textMuted,
                    )
                }
                Text(
                    text = displayedPoints.last().label,
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textMuted,
                )
            }
        }
    }
}

private data class MetricPillData(
    val metric: TelemetryMetric,
    val label: String,
    val value: String,
    val icon: ImageVector,
    val accent: Color,
)

@Composable
private fun LegendDot(color: Color, label: String) {
    val palette = BravexoColors.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(color),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = palette.textSecondary,
            maxLines = 1,
        )
    }
}

private fun parseDisplayMetricNumber(raw: String): Float {
    val low = raw.lowercase(Locale.US)
    val mult = when {
        low.contains("tys") || Regex("""\d\s*k\b""").containsMatchIn(low) -> 1000f
        Regex("""\d\s*m\b""").containsMatchIn(low) -> 1_000_000f
        else -> 1f
    }
    val cleaned = raw.replace(" ", "").replace(",", ".").replace(Regex("[^0-9.]"), "")
    return (cleaned.toFloatOrNull() ?: 0f) * mult
}

@Composable
private fun LiveKpiSummaryBarsChart(
    snapshot: ClientPanelSnapshot,
    selectedMetric: TelemetryMetric,
) {
    val palette = BravexoColors.current
    val strings = AppStrings.current

    val imp = parseDisplayMetricNumber(snapshot.visibility30d)
    val clk = parseDisplayMetricNumber(snapshot.googleClicks30d)
    val ctr = parseDisplayMetricNumber(snapshot.ctrPercent)
    val leads = parseDisplayMetricNumber(snapshot.leadsPhones30d)

    val bars = listOf(
        Triple(strings.telemetryMetricImpressions, snapshot.visibility30d, Triple(imp, palette.primary, TelemetryMetric.IMPRESSIONS)),
        Triple(strings.telemetryMetricClicks, snapshot.googleClicks30d, Triple(clk, palette.primaryBright, TelemetryMetric.CLICKS)),
        Triple(strings.telemetryMetricCtr, snapshot.ctrPercent, Triple(ctr, palette.amber, TelemetryMetric.CTR)),
        Triple(strings.telemetryMetricLeads, snapshot.leadsPhones30d, Triple(leads, palette.emerald, TelemetryMetric.LEADS)),
    )

    var animateBars by remember(snapshot.lastSyncedAt) { mutableStateOf(false) }
    LaunchedEffect(snapshot.lastSyncedAt) { animateBars = true }
    val fillProgress by animateFloatAsState(
        targetValue = if (animateBars) 1f else 0f,
        animationSpec = tween(durationMillis = 600, easing = FastOutSlowInEasing),
        label = "live_kpi_bars",
    )

    val maxBarVal = maxOf(imp, clk, leads, 1f)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(palette.inputBg.copy(alpha = 0.72f))
            .border(1.dp, palette.borderSubtle, RoundedCornerShape(16.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        bars.forEach { (label, displayValue, meta) ->
            val (numericVal, color, metricType) = meta
            val isHighlighted = metricType == selectedMetric
            val targetFraction = when (metricType) {
                TelemetryMetric.CTR -> (numericVal / 25f).coerceIn(0.06f, 1f)
                else -> if (numericVal <= 0f) 0.04f else (numericVal / maxBarVal).coerceIn(0.10f, 1f)
            } * fillProgress

            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = if (isHighlighted) FontWeight.Bold else FontWeight.Medium,
                        ),
                        color = if (isHighlighted) palette.textPrimary else palette.textSecondary,
                    )
                    Text(
                        text = displayValue,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = color,
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(palette.cardElevated),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(targetFraction.coerceIn(0.02f, 1f))
                            .height(10.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(color.copy(alpha = 0.45f), color),
                                )
                            ),
                    )
                }
            }
        }
    }
}

@Composable
private fun TelemetryEmptyCanvasBox(
    title: String,
    body: String,
) {
    val palette = BravexoColors.current
    val dashColor = palette.borderGlow.copy(alpha = 0.45f)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(176.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(palette.inputBg.copy(alpha = 0.72f))
            .drawBehind {
                val stroke = Stroke(
                    width = 1.4.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f),
                )
                drawRoundRect(
                    color = dashColor,
                    cornerRadius = CornerRadius(16.dp.toPx(), 16.dp.toPx()),
                    style = stroke,
                )
            }
            .padding(20.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(palette.primary.copy(alpha = 0.14f))
                    .border(1.dp, palette.borderGlow.copy(alpha = 0.5f), RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Outlined.AutoAwesome,
                    contentDescription = null,
                    tint = palette.primary,
                    modifier = Modifier.size(22.dp),
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = palette.textPrimary,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(5.dp))
            Text(
                text = body,
                style = MaterialTheme.typography.bodySmall,
                color = palette.textMuted,
                textAlign = TextAlign.Center,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun InteractiveTelemetryCanvas(
    points: List<TelemetryPoint>,
    mode: ChartDisplayMode,
    metric: TelemetryMetric,
    accentColor: Color,
    secondaryColor: Color,
    tertiaryColor: Color,
    gridColor: Color,
    inspectedIndex: Int,
    onInspectIndex: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = BravexoColors.current
    var animKey by remember { mutableIntStateOf(0) }
    LaunchedEffect(mode, metric, points.size) {
        animKey++
    }
    var revealTarget by remember(animKey) { mutableStateOf(0f) }
    LaunchedEffect(animKey) { revealTarget = 1f }
    val progress by animateFloatAsState(
        targetValue = revealTarget,
        animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing),
        label = "chart_reveal",
    )

    val values = remember(points, metric) { points.map { it.valueFor(metric) } }
    val maxVal = remember(values) { max(values.maxOrNull() ?: 1f, 1f) }
    val minVal = remember(values, metric) {
        if (metric == TelemetryMetric.POSITION) (values.filter { it > 0f }.minOrNull() ?: 0f) else 0f
    }

    Canvas(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(palette.inputBg.copy(alpha = 0.6f))
            .border(1.dp, palette.borderSubtle, RoundedCornerShape(16.dp))
            .pointerInput(points.size) {
                detectTapGestures { offset ->
                    if (points.size > 1) {
                        val idx = ((offset.x / size.width.coerceAtLeast(1)) * (points.lastIndex))
                            .roundToInt()
                            .coerceIn(0, points.lastIndex)
                        onInspectIndex(idx)
                    }
                }
            }
            .pointerInput(points.size) {
                detectHorizontalDragGestures { change, _ ->
                    if (points.size > 1) {
                        val idx = ((change.position.x / size.width.coerceAtLeast(1)) * (points.lastIndex))
                            .roundToInt()
                            .coerceIn(0, points.lastIndex)
                        onInspectIndex(idx)
                    }
                }
            },
    ) {
        val padLeft = 14.dp.toPx()
        val padRight = 14.dp.toPx()
        val padTop = 18.dp.toPx()
        val padBottom = 16.dp.toPx()
        val plotW = (size.width - padLeft - padRight).coerceAtLeast(1f)
        val plotH = (size.height - padTop - padBottom).coerceAtLeast(1f)

        // Subtle horizontal dashed gridlines
        val dash = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
        for (row in 0..3) {
            val y = padTop + plotH * (row / 3f)
            drawLine(
                color = gridColor.copy(alpha = 0.55f),
                start = Offset(padLeft, y),
                end = Offset(padLeft + plotW, y),
                strokeWidth = 1.dp.toPx(),
                pathEffect = dash,
            )
        }

        val count = points.size
        if (count == 0) return@Canvas

        fun xFor(index: Int): Float =
            if (count == 1) padLeft + plotW / 2f else padLeft + (index.toFloat() / (count - 1)) * plotW

        fun yForValue(v: Float, minV: Float, maxV: Float): Float {
            val span = (maxV - minV).coerceAtLeast(0.001f)
            val norm = ((v - minV) / span).coerceIn(0f, 1f) * progress
            return padTop + plotH * (1f - norm)
        }

        when (mode) {
            ChartDisplayMode.HYBRID -> {
                // Translucent gradient bars behind spline curve
                drawGradientBars(
                    values = values,
                    minVal = minVal,
                    maxVal = maxVal,
                    progress = progress,
                    padLeft = padLeft,
                    padTop = padTop,
                    plotW = plotW,
                    plotH = plotH,
                    barColor = accentColor.copy(alpha = 0.24f),
                    highlightIndex = inspectedIndex,
                    highlightColor = accentColor.copy(alpha = 0.45f),
                )
                val offsets = values.mapIndexed { i, v -> Offset(xFor(i), yForValue(v, minVal, maxVal)) }
                drawSmoothAreaSpline(offsets, padTop + plotH, accentColor)
            }

            ChartDisplayMode.BARS -> {
                drawGradientBars(
                    values = values,
                    minVal = minVal,
                    maxVal = maxVal,
                    progress = progress,
                    padLeft = padLeft,
                    padTop = padTop,
                    plotW = plotW,
                    plotH = plotH,
                    barColor = accentColor.copy(alpha = 0.65f),
                    highlightIndex = inspectedIndex,
                    highlightColor = accentColor,
                )
            }

            ChartDisplayMode.COMPARISON -> {
                val impVals = points.map { it.impressions }
                val clkVals = points.map { it.clicks }
                val leadVals = points.map { it.leads }
                val maxImp = max(impVals.maxOrNull() ?: 1f, 1f)
                val maxClk = max(clkVals.maxOrNull() ?: 1f, 1f)
                val maxLead = max(leadVals.maxOrNull() ?: 1f, 1f)

                drawSmoothAreaSpline(
                    offsets = impVals.mapIndexed { i, v -> Offset(xFor(i), yForValue(v, 0f, maxImp)) },
                    baselineY = padTop + plotH,
                    lineColor = accentColor,
                    fillAlpha = 0.16f,
                )
                drawSmoothAreaSpline(
                    offsets = clkVals.mapIndexed { i, v -> Offset(xFor(i), yForValue(v, 0f, maxClk)) },
                    baselineY = padTop + plotH,
                    lineColor = secondaryColor,
                    fillAlpha = 0.10f,
                )
                if (leadVals.any { it > 0f }) {
                    drawSmoothAreaSpline(
                        offsets = leadVals.mapIndexed { i, v -> Offset(xFor(i), yForValue(v, 0f, maxLead)) },
                        baselineY = padTop + plotH,
                        lineColor = tertiaryColor,
                        fillAlpha = 0.08f,
                    )
                }
            }

            ChartDisplayMode.TREND_7D -> {
                // Moving average smoothing
                val smoothed = values.indices.map { i ->
                    val start = (i - 3).coerceAtLeast(0)
                    val end = (i + 3).coerceAtMost(values.lastIndex)
                    val slice = values.subList(start, end + 1)
                    slice.sum() / slice.size.coerceAtLeast(1)
                }
                // Subtle raw points
                values.forEachIndexed { i, v ->
                    drawCircle(
                        color = accentColor.copy(alpha = 0.35f),
                        radius = 3.dp.toPx(),
                        center = Offset(xFor(i), yForValue(v, minVal, maxVal)),
                    )
                }
                val smoothOffsets = smoothed.mapIndexed { i, v -> Offset(xFor(i), yForValue(v, minVal, maxVal)) }
                drawSmoothAreaSpline(smoothOffsets, padTop + plotH, tertiaryColor, fillAlpha = 0.24f)
            }
        }

        // Crosshair & Glowing Point Halo for Inspected Index
        if (inspectedIndex in 0 until count) {
            val activeX = xFor(inspectedIndex)
            val activeY = yForValue(values[inspectedIndex], minVal, maxVal)
            drawLine(
                color = accentColor.copy(alpha = 0.55f),
                start = Offset(activeX, padTop),
                end = Offset(activeX, padTop + plotH),
                strokeWidth = 1.2.dp.toPx(),
                pathEffect = dash,
            )
            drawCircle(
                color = accentColor.copy(alpha = 0.24f),
                radius = 10.dp.toPx(),
                center = Offset(activeX, activeY),
            )
            drawCircle(
                color = accentColor,
                radius = 4.8.dp.toPx(),
                center = Offset(activeX, activeY),
            )
            drawCircle(
                color = Color.White,
                radius = 2.dp.toPx(),
                center = Offset(activeX, activeY),
            )
        }
    }
}

private fun DrawScope.drawGradientBars(
    values: List<Float>,
    minVal: Float,
    maxVal: Float,
    progress: Float,
    padLeft: Float,
    padTop: Float,
    plotW: Float,
    plotH: Float,
    barColor: Color,
    highlightIndex: Int,
    highlightColor: Color,
) {
    val count = values.size.coerceAtLeast(1)
    val slotW = plotW / count
    val barW = (slotW * 0.56f).coerceIn(4.dp.toPx(), 18.dp.toPx())
    val span = (maxVal - minVal).coerceAtLeast(0.001f)
    val corner = CornerRadius(5.dp.toPx(), 5.dp.toPx())

    values.forEachIndexed { idx, v ->
        val norm = ((v - minVal) / span).coerceIn(0f, 1f) * progress
        val barH = (plotH * norm).coerceAtLeast(3.dp.toPx())
        val cx = if (count == 1) padLeft + plotW / 2f else padLeft + (idx.toFloat() / (count - 1)) * plotW
        val left = (cx - barW / 2f).coerceIn(padLeft, padLeft + plotW - barW)
        val top = padTop + plotH - barH
        val c = if (idx == highlightIndex) highlightColor else barColor
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(c, c.copy(alpha = 0.12f)),
                startY = top,
                endY = padTop + plotH,
            ),
            topLeft = Offset(left, top),
            size = Size(barW, barH),
            cornerRadius = corner,
        )
    }
}

private fun DrawScope.drawSmoothAreaSpline(
    offsets: List<Offset>,
    baselineY: Float,
    lineColor: Color,
    fillAlpha: Float = 0.28f,
) {
    if (offsets.size < 2) return
    val strokePath = Path().apply {
        moveTo(offsets.first().x, offsets.first().y)
        for (i in 0 until offsets.lastIndex) {
            val p0 = offsets[i]
            val p1 = offsets[i + 1]
            val midX = (p0.x + p1.x) / 2f
            cubicTo(midX, p0.y, midX, p1.y, p1.x, p1.y)
        }
    }
    val fillPath = Path().apply {
        addPath(strokePath)
        lineTo(offsets.last().x, baselineY)
        lineTo(offsets.first().x, baselineY)
        close()
    }
    drawPath(
        path = fillPath,
        brush = Brush.verticalGradient(
            colors = listOf(lineColor.copy(alpha = fillAlpha), Color.Transparent),
            startY = 0f,
            endY = baselineY,
        ),
    )
    drawPath(
        path = strokePath,
        color = lineColor,
        style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round),
    )
}

private fun formatMetricValue(value: Float, metric: TelemetryMetric): String = when (metric) {
    TelemetryMetric.CTR -> String.format(Locale.US, "%.1f%%", value)
    TelemetryMetric.POSITION -> if (value <= 0f) "Brak" else String.format(Locale.US, "#%.1f", value)
    else -> value.roundToInt().toString()
}

/**
 * Animated radial circular gauge (0–100) for Site Speed, Mapy & NAP, and On-Site SEO.
 */
@Composable
fun SpeedRadialGaugeTile(
    label: String,
    rawScore: String,
    modifier: Modifier = Modifier,
) {
    val palette = BravexoColors.current
    val numericScore = remember(rawScore) {
        val cleaned = rawScore.substringBefore("/").filter { it.isDigit() }
        cleaned.toIntOrNull()?.coerceIn(0, 100)
    }

    val targetFraction = (numericScore ?: 0) / 100f
    var startAnim by remember(numericScore) { mutableStateOf(false) }
    LaunchedEffect(numericScore) { startAnim = true }
    val sweepFraction by animateFloatAsState(
        targetValue = if (startAnim) targetFraction else 0f,
        animationSpec = tween(durationMillis = 750, easing = FastOutSlowInEasing),
        label = "gauge_sweep",
    )

    val gaugeColor = when {
        numericScore == null -> palette.textMuted
        numericScore >= 90 -> palette.emerald
        numericScore >= 50 -> palette.amber
        else -> palette.rose
    }

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(palette.inputBg)
            .border(1.dp, palette.borderSubtle, RoundedCornerShape(16.dp))
            .padding(vertical = 14.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier.size(72.dp),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val strokeW = 6.5.dp.toPx()
                val inset = strokeW / 2f
                val arcSize = Size(size.width - strokeW, size.height - strokeW)
                drawArc(
                    color = palette.borderSubtle.copy(alpha = 0.65f),
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = strokeW, cap = StrokeCap.Round),
                )
                if (numericScore != null && sweepFraction > 0f) {
                    drawArc(
                        color = gaugeColor.copy(alpha = 0.22f),
                        startAngle = -90f,
                        sweepAngle = 360f * sweepFraction,
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = arcSize,
                        style = Stroke(width = strokeW + 3.dp.toPx(), cap = StrokeCap.Round),
                    )
                    drawArc(
                        color = gaugeColor,
                        startAngle = -90f,
                        sweepAngle = 360f * sweepFraction,
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = arcSize,
                        style = Stroke(width = strokeW, cap = StrokeCap.Round),
                    )
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = numericScore?.toString() ?: rawScore,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = gaugeColor,
                    maxLines = 1,
                )
                if (numericScore != null) {
                    Text(
                        text = "/100",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textMuted,
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = palette.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * Segmented Google ranking distribution bar ("Rozkład pozycji w Google") matching bravexo.pl.
 */
@Composable
fun KeywordDistributionPanel(
    title: String,
    countLabel: String,
    top3: Int,
    top4To10: Int,
    top11To20: Int,
    pos21Plus: Int,
    modifier: Modifier = Modifier,
) {
    val palette = BravexoColors.current
    val total = (top3 + top4To10 + top11To20 + pos21Plus).coerceAtLeast(1)

    fun pct(count: Int): Int = if (top3 + top4To10 + top11To20 + pos21Plus == 0) 0 else ((count * 100f) / total).roundToInt()

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(palette.inputBg)
            .border(1.dp, palette.borderSubtle, RoundedCornerShape(16.dp))
            .padding(14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = palette.textPrimary,
            )
            Text(
                text = countLabel,
                style = MaterialTheme.typography.labelSmall,
                color = palette.textMuted,
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Segmented horizontal bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(palette.cardElevated),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            if (top3 > 0) {
                Box(
                    modifier = Modifier
                        .weight(top3.toFloat())
                        .fillMaxSize()
                        .background(palette.emerald),
                )
            }
            if (top4To10 > 0) {
                Box(
                    modifier = Modifier
                        .weight(top4To10.toFloat())
                        .fillMaxSize()
                        .background(palette.primaryBright),
                )
            }
            if (top11To20 > 0) {
                Box(
                    modifier = Modifier
                        .weight(top11To20.toFloat())
                        .fillMaxSize()
                        .background(palette.primary),
                )
            }
            if (pos21Plus > 0 || (top3 + top4To10 + top11To20 == 0)) {
                Box(
                    modifier = Modifier
                        .weight(pos21Plus.coerceAtLeast(1).toFloat())
                        .fillMaxSize()
                        .background(palette.textMuted.copy(alpha = 0.55f)),
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            DistributionTierBadge("TOP 3", top3, pct(top3), palette.emerald, Modifier.weight(1f))
            DistributionTierBadge("TOP 4–10", top4To10, pct(top4To10), palette.primaryBright, Modifier.weight(1f))
            DistributionTierBadge("TOP 11–20", top11To20, pct(top11To20), palette.primary, Modifier.weight(1f))
            DistributionTierBadge("21+", pos21Plus, pct(pos21Plus), palette.textMuted, Modifier.weight(1f))
        }
    }
}

@Composable
private fun DistributionTierBadge(
    label: String,
    count: Int,
    percent: Int,
    dotColor: Color,
    modifier: Modifier = Modifier,
) {
    val palette = BravexoColors.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(palette.cardSurface)
            .border(1.dp, palette.borderSubtle, RoundedCornerShape(12.dp))
            .padding(horizontal = 8.dp, vertical = 8.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(dotColor),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = palette.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Row(
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = palette.textPrimary,
            )
            Text(
                text = "($percent%)",
                style = MaterialTheme.typography.labelSmall,
                color = palette.textMuted,
                maxLines = 1,
            )
        }
    }
}
