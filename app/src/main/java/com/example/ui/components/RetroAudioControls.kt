package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalRetroColors
import com.example.ui.theme.TabularMonoLabelStyle
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun RetroSeekBar(
    progress: Float,
    onSeek: (Float) -> Unit,
    contentDescription: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    activeColor: Color = LocalRetroColors.current.accentOrange,
    showKnobCap: Boolean = true,
) {
    val colors = LocalRetroColors.current
    val clamped = progress.coerceIn(0f, 1f)
    var dragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(clamped) }
    val displayFraction = if (dragging) dragFraction else clamped

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(if (showKnobCap) 32.dp else 20.dp)
            .semantics {
                this.contentDescription = contentDescription
                progressBarRangeInfo = ProgressBarRangeInfo(displayFraction, 0f..1f)
                if (enabled) {
                    setProgress { value ->
                        onSeek(value.coerceIn(0f, 1f))
                        true
                    }
                }
            }
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                detectTapGestures { offset ->
                    val fraction = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                    onSeek(fraction)
                }
            }
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                detectHorizontalDragGestures(
                    onDragStart = { start ->
                        dragging = true
                        dragFraction = (start.x / size.width.toFloat()).coerceIn(0f, 1f)
                    },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        dragFraction = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                    },
                    onDragEnd = {
                        dragging = false
                        onSeek(dragFraction)
                    },
                    onDragCancel = { dragging = false },
                )
            },
        contentAlignment = Alignment.CenterStart,
    ) {
        val density = LocalDensity.current
        val trackHeight = if (showKnobCap) 10.dp else 8.dp
        val thumbWidth = 20.dp
        val maxThumbPx = with(density) { (maxWidth - thumbWidth).toPx().coerceAtLeast(0f) }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(trackHeight)
                .clip(CircleShape)
                .background(colors.recessedBay, CircleShape)
                .border(1.5.dp, colors.borderCharcoal, CircleShape),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(displayFraction)
                    .fillMaxHeight()
                    .background(activeColor),
            )
        }

        if (showKnobCap) {
            val thumbOffsetX = (displayFraction * maxThumbPx).roundToInt()
            Box(
                modifier = Modifier
                    .offset { IntOffset(thumbOffsetX, 0) }
                    .size(width = thumbWidth, height = 24.dp)
                    .background(colors.creamPanel, RoundedCornerShape(5.dp))
                    .border(2.dp, colors.borderCharcoal, RoundedCornerShape(5.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .width(2.dp)
                        .height(12.dp)
                        .background(colors.borderCharcoal),
                )
            }
        }
    }
}

@Composable
fun RetroVerticalFader(
    bandLabel: String,
    valueDb: Float,
    minDb: Float,
    maxDb: Float,
    onValueChange: (Float) -> Unit,
    enabled: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = LocalRetroColors.current
    val normalized = ((valueDb - minDb) / (maxDb - minDb)).coerceIn(0f, 1f)
    val dbFormatted = if (valueDb >= 0f) "+${String.format(java.util.Locale.US, "%.1f", valueDb)}" else String.format(java.util.Locale.US, "%.1f", valueDb)
    val isBoosted = valueDb >= 3.0f

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = dbFormatted,
            style = TabularMonoLabelStyle,
            color = if (isBoosted) colors.accessibleOrange else colors.primaryText,
        )

        BoxWithConstraints(
            modifier = Modifier
                .width(48.dp)
                .height(172.dp)
                .background(colors.chassisBackground, RoundedCornerShape(8.dp))
                .border(2.dp, colors.borderCharcoal, RoundedCornerShape(8.dp))
                .padding(vertical = 10.dp)
                .semantics {
                    contentDescription = "$bandLabel equalizer band"
                    progressBarRangeInfo = ProgressBarRangeInfo(normalized, 0f..1f)
                    if (enabled) {
                        setProgress { frac ->
                            onValueChange(minDb + frac.coerceIn(0f, 1f) * (maxDb - minDb))
                            true
                        }
                    }
                }
                .pointerInput(enabled, minDb, maxDb) {
                    if (!enabled) return@pointerInput
                    detectTapGestures { offset ->
                        val frac = (1f - (offset.y / size.height.toFloat())).coerceIn(0f, 1f)
                        onValueChange(minDb + frac * (maxDb - minDb))
                    }
                }
                .pointerInput(enabled, minDb, maxDb) {
                    if (!enabled) return@pointerInput
                    detectDragGestures { change, _ ->
                        change.consume()
                        val frac = (1f - (change.position.y / size.height.toFloat())).coerceIn(0f, 1f)
                        onValueChange(minDb + frac * (maxDb - minDb))
                    }
                },
            contentAlignment = Alignment.TopCenter,
        ) {
            val density = LocalDensity.current
            val capHeight = 22.dp
            val maxTravelPx = with(density) { (maxHeight - capHeight).toPx().coerceAtLeast(0f) }
            val topOffsetPx = ((1f - normalized) * maxTravelPx).roundToInt()

            Box(
                modifier = Modifier
                    .width(6.dp)
                    .fillMaxHeight()
                    .background(colors.darkDeck, CircleShape),
            )

            Box(
                modifier = Modifier
                    .offset { IntOffset(0, topOffsetPx) }
                    .size(width = 30.dp, height = capHeight)
                    .background(
                        if (isBoosted && enabled) colors.accentOrange else colors.creamPanel,
                        RoundedCornerShape(4.dp),
                    )
                    .border(2.dp, colors.borderCharcoal, RoundedCornerShape(4.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .width(16.dp)
                        .height(2.dp)
                        .background(colors.borderCharcoal),
                )
            }
        }

        Text(
            text = bandLabel,
            style = TabularMonoLabelStyle,
            color = colors.primaryText,
        )
    }
}

@Composable
fun RetroRotaryKnob(
    label: String,
    valueText: String,
    fraction: Float,
    onFractionChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    accentActive: Boolean = false,
    knobSize: Dp = 54.dp,
) {
    val colors = LocalRetroColors.current
    val clamped = fraction.coerceIn(0f, 1f)

    RetroPanel(
        modifier = modifier,
        shadowOffset = 3.dp,
        cornerRadius = 10.dp,
        contentPadding = androidx.compose.foundation.layout.PaddingValues(10.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(knobSize + 10.dp)
                    .semantics {
                        contentDescription = "$label rotary control"
                        progressBarRangeInfo = ProgressBarRangeInfo(clamped, 0f..1f)
                        if (enabled) {
                            setProgress { v ->
                                onFractionChange(v.coerceIn(0f, 1f))
                                true
                            }
                        }
                    }
                    .pointerInput(enabled, clamped) {
                        if (!enabled) return@pointerInput
                        var current = clamped
                        detectDragGestures(
                            onDragStart = { current = clamped },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                val delta = (dragAmount.x - dragAmount.y) / 140f
                                current = (current + delta).coerceIn(0f, 1f)
                                onFractionChange(current)
                            },
                        )
                    }
                    .pointerInput(enabled, clamped) {
                        if (!enabled) return@pointerInput
                        detectTapGestures {
                            val next = if (clamped >= 0.95f) 0f else (clamped + 0.2f).coerceIn(0f, 1f)
                            onFractionChange(next)
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val outerRadius = size.minDimension / 2f - 4.dp.toPx()
                    val innerRadius = outerRadius * 0.78f

                    // Bezel tick marks from -135 deg to +135 deg (in screen coords where -90 is up)
                    for (i in 0..8) {
                        val deg = -225f + (i / 8f) * 270f
                        val rad = deg * (PI / 180.0)
                        val tickStart = Offset(
                            center.x + (outerRadius + 1.dp.toPx()) * cos(rad).toFloat(),
                            center.y + (outerRadius + 1.dp.toPx()) * sin(rad).toFloat(),
                        )
                        val tickEnd = Offset(
                            center.x + (outerRadius + 4.dp.toPx()) * cos(rad).toFloat(),
                            center.y + (outerRadius + 4.dp.toPx()) * sin(rad).toFloat(),
                        )
                        drawLine(
                            color = colors.borderCharcoal,
                            start = tickStart,
                            end = tickEnd,
                            strokeWidth = 1.5.dp.toPx(),
                            cap = StrokeCap.Round,
                        )
                    }

                    drawCircle(
                        color = colors.borderCharcoal,
                        radius = innerRadius + 2.dp.toPx(),
                        center = center,
                    )
                    drawCircle(
                        color = if (enabled) colors.darkDeck else colors.steelTrack,
                        radius = innerRadius,
                        center = center,
                    )

                    val pointerDeg = -225f + clamped * 270f
                    val pointerRad = pointerDeg * (PI / 180.0)
                    val pStart = Offset(
                        center.x + (innerRadius * 0.25f) * cos(pointerRad).toFloat(),
                        center.y + (innerRadius * 0.25f) * sin(pointerRad).toFloat(),
                    )
                    val pEnd = Offset(
                        center.x + (innerRadius * 0.85f) * cos(pointerRad).toFloat(),
                        center.y + (innerRadius * 0.85f) * sin(pointerRad).toFloat(),
                    )
                    drawLine(
                        color = if (accentActive && enabled) colors.accentOrange else colors.inverseText,
                        start = pStart,
                        end = pEnd,
                        strokeWidth = 3.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                }
            }

            Text(
                text = label,
                style = TabularMonoLabelStyle,
                color = colors.primaryText,
                maxLines = 1,
            )
            Text(
                text = valueText,
                style = TabularMonoLabelStyle,
                color = if (accentActive && enabled) colors.accessibleOrange else colors.mutedText,
                maxLines = 1,
            )
        }
    }
}

@Composable
fun RetroVuMeter(
    levels: List<Float>,
    statusText: String,
    peakDbText: String,
    modifier: Modifier = Modifier,
) {
    val colors = LocalRetroColors.current
    val bars = if (levels.isEmpty()) List(12) { 0f } else levels

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.recessedBay, RoundedCornerShape(8.dp))
            .border(2.dp, colors.borderCharcoal, RoundedCornerShape(8.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = statusText,
                style = TabularMonoLabelStyle,
                color = colors.steelTrack,
            )
            Text(
                text = peakDbText,
                style = TabularMonoLabelStyle,
                color = colors.inverseText,
            )
        }

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(12.dp),
        ) {
            val count = bars.size.coerceAtLeast(1)
            val gap = 4.dp.toPx()
            val segWidth = ((size.width - gap * (count - 1)) / count).coerceAtLeast(2f)
            val corner = CornerRadius(2.dp.toPx(), 2.dp.toPx())
            val activePeak = bars.maxOrNull()?.coerceIn(0f, 1f) ?: 0f
            val litCount = (activePeak * count).roundToInt()

            for (i in 0 until count) {
                val barEnergy = bars[i].coerceIn(0f, 1f)
                val isLit = if (bars.size > 1 && bars.any { it != bars.first() }) {
                    barEnergy > 0.14f
                } else {
                    i < litCount
                }
                val segColor = when {
                    !isLit -> colors.darkDeck
                    i >= (count * 0.72f).toInt() -> colors.accentOrange
                    else -> colors.inverseText
                }
                drawRoundRect(
                    color = segColor,
                    topLeft = Offset(i * (segWidth + gap), 0f),
                    size = Size(segWidth, size.height),
                    cornerRadius = corner,
                )
            }
        }
    }
}

@Composable
fun RetroEqCurveCanvas(
    bandLevelsDb: List<Float>,
    minDb: Float,
    maxDb: Float,
    enabled: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = LocalRetroColors.current
    Canvas(modifier = modifier) {
        val midY = size.height / 2f
        val dashLen = 6.dp.toPx()
        var x = 0f
        while (x < size.width) {
            drawLine(
                color = colors.darkDeck,
                start = Offset(x, midY),
                end = Offset((x + dashLen).coerceAtMost(size.width), midY),
                strokeWidth = 1.dp.toPx(),
            )
            x += dashLen * 2f
        }

        if (bandLevelsDb.isEmpty()) return@Canvas
        val paddingX = size.width * 0.08f
        val usableWidth = (size.width - paddingX * 2f).coerceAtLeast(1f)
        val paddingY = 8.dp.toPx()
        val usableHeight = (size.height - paddingY * 2f).coerceAtLeast(1f)

        val points = bandLevelsDb.mapIndexed { idx, db ->
            val normX = if (bandLevelsDb.size == 1) 0.5f else idx.toFloat() / (bandLevelsDb.size - 1)
            val normY = 1f - ((db - minDb) / (maxDb - minDb)).coerceIn(0f, 1f)
            Offset(
                x = paddingX + normX * usableWidth,
                y = paddingY + normY * usableHeight,
            )
        }

        val path = Path().apply {
            moveTo(points.first().x, points.first().y)
            for (i in 0 until points.size - 1) {
                val p0 = points[i]
                val p1 = points[i + 1]
                val cx = (p0.x + p1.x) / 2f
                cubicTo(cx, p0.y, cx, p1.y, p1.x, p1.y)
            }
        }

        drawPath(
            path = path,
            color = if (enabled) colors.accentOrange else colors.steelTrack,
            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round),
        )

        points.forEach { pt ->
            drawCircle(
                color = colors.borderCharcoal,
                radius = 5.5.dp.toPx(),
                center = pt,
            )
            drawCircle(
                color = if (enabled) colors.inverseText else colors.steelTrack,
                radius = 3.5.dp.toPx(),
                center = pt,
            )
        }
    }
}
