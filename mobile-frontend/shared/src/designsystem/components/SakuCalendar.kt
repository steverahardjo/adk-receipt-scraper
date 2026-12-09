package sjrah.saku.designsystem.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import sjrah.saku.designsystem.SakuIcons
import sjrah.saku.designsystem.SakuShapes
import sjrah.saku.designsystem.SakuTheme

/** How much a day spent, as one of four buckets. Nothing draws an unbucketed figure in a cell. */
enum class SakuCalendarIntensity {
    None,
    Low,
    Medium,
    High,
}

/**
 * A read-only month grid: it navigates a period, it never edits anything.
 *
 * The grid is built from counts rather than dates — [daysInMonth] and [leadingBlanks] — so the
 * calendar needs no date library and the screen keeps owning the calendar maths. Tapping a day
 * reports it; dragging across days reports the span being swept, which the caller turns into a range.
 *
 * ```kotlin
 * SakuCalendar(
 *     monthLabel = "December 2026",
 *     daysInMonth = 31,
 *     leadingBlanks = 1,
 *     today = 13,
 *     selected = setOf(7, 8, 9),
 *     intensityOf = { day -> intensityFor(spend[day]) },
 *     onDayTap = { day -> selection = PeriodSelection.Day(day) },
 * )
 * ```
 *
 * @param selected day-of-month numbers in the selection; they fill with `primary`.
 * @param today day-of-month that draws a ring, or `null` for a month that is not this one.
 * @param intensityOf the spend bucket for a day, drawn behind the number.
 * @param enabledOf whether a day takes taps; future days are muted and inert.
 * @param onDayTap a single day was tapped.
 * @param onRangeStart the finger landed and started moving — the anchor of a drag.
 * @param onRangeExtend the finger moved onto another day; fired for every day it crosses.
 * @param onRangeEnd the finger lifted, so the caller can settle the selection.
 */
@Composable
fun SakuCalendar(
    monthLabel: String,
    daysInMonth: Int,
    leadingBlanks: Int,
    modifier: Modifier = Modifier,
    selected: Set<Int> = emptySet(),
    today: Int? = null,
    intensityOf: (Int) -> SakuCalendarIntensity = { SakuCalendarIntensity.None },
    enabledOf: (Int) -> Boolean = { true },
    onDayTap: (Int) -> Unit = {},
    onRangeStart: (Int) -> Unit = {},
    onRangeExtend: (Int) -> Unit = {},
    onRangeEnd: () -> Unit = {},
    onPreviousMonth: () -> Unit = {},
    onNextMonth: () -> Unit = {},
    cellHeight: Dp = 42.dp,
) {
    val colors = SakuTheme.colors
    val spacing = SakuTheme.spacing
    val rows = ((leadingBlanks + daysInMonth) + 6) / 7
    var gridSize by remember { mutableStateOf(IntSize.Zero) }
    // The day the current drag started on; the span grows from here as the finger moves.
    var anchor by remember { mutableStateOf<Int?>(null) }

    fun dayAt(position: androidx.compose.ui.geometry.Offset): Int? {
        if (gridSize.width <= 0 || gridSize.height <= 0 || rows == 0) return null
        val column = (position.x / (gridSize.width / 7f)).toInt().coerceIn(0, 6)
        val row = (position.y / (gridSize.height / rows.toFloat())).toInt().coerceIn(0, rows - 1)
        val day = row * 7 + column - leadingBlanks + 1
        return day.takeIf { it in 1..daysInMonth }
    }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SakuIconButton(
                icon = SakuIcons.ChevronLeft,
                contentDescription = "Previous month",
                onClick = onPreviousMonth,
                containerColor = Color.Transparent,
                size = 32.dp,
                iconSize = 18.dp,
            )
            SakuLabel(text = monthLabel, level = LabelLevel.Large)
            SakuIconButton(
                icon = SakuIcons.ChevronRight,
                contentDescription = "Next month",
                onClick = onNextMonth,
                containerColor = Color.Transparent,
                size = 32.dp,
                iconSize = 18.dp,
            )
        }

        Row(modifier = Modifier.fillMaxWidth()) {
            WeekdayInitials.forEach { initial ->
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    SakuMono(
                        text = initial,
                        level = MonoLevel.Small,
                        color = colors.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .onSizeChanged { gridSize = it }
                // One drag detector for the whole grid: sweeping across cells is the range gesture.
                .pointerInput(daysInMonth, leadingBlanks, rows) {
                    detectDragGestures(
                        onDragStart = { offset ->
                            dayAt(offset)?.let { day ->
                                if (enabledOf(day)) {
                                    anchor = day
                                    onRangeStart(day)
                                }
                            }
                        },
                        onDrag = { change, _ ->
                            change.consume()
                            val start = anchor
                            val day = dayAt(change.position)
                            if (start != null && day != null && enabledOf(day) && day >= start) {
                                onRangeExtend(day)
                            }
                        },
                        onDragEnd = {
                            if (anchor != null) onRangeEnd()
                            anchor = null
                        },
                        onDragCancel = {
                            if (anchor != null) onRangeEnd()
                            anchor = null
                        },
                    )
                },
        ) {
            repeat(rows) { row ->
                Row(modifier = Modifier.fillMaxWidth()) {
                    repeat(7) { column ->
                        val day = row * 7 + column - leadingBlanks + 1
                        Box(modifier = Modifier.weight(1f).height(cellHeight)) {
                            if (day in 1..daysInMonth) {
                                DayCell(
                                    day = day,
                                    intensity = intensityOf(day),
                                    isSelected = day in selected,
                                    isToday = day == today,
                                    enabled = enabledOf(day),
                                    onTap = { onDayTap(day) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DayCell(
    day: Int,
    intensity: SakuCalendarIntensity,
    isSelected: Boolean,
    isToday: Boolean,
    enabled: Boolean,
    onTap: () -> Unit,
) {
    val colors = SakuTheme.colors
    val motion = SakuTheme.motion
    val spacing = SakuTheme.spacing
    val interaction = remember { MutableInteractionSource() }

    // Neutral → accent → filled: a low day is a quiet tile, not a faint wash of the accent, because
    // a 12% indigo on a near-black surface reads as grey and collapses into its neighbour.
    val fill = when {
        isSelected -> colors.primary
        intensity == SakuCalendarIntensity.High -> colors.primaryContainer
        intensity == SakuCalendarIntensity.Medium -> colors.primary.copy(alpha = 0.34f)
        intensity == SakuCalendarIntensity.Low -> colors.surfaceContainerHighest
        else -> Color.Transparent
    }
    val ink = when {
        isSelected -> colors.onPrimary
        intensity == SakuCalendarIntensity.High -> colors.onPrimaryContainer
        enabled -> colors.onSurface
        else -> colors.onSurfaceVariant.copy(alpha = 0.45f)
    }
    val animatedFill by animateColorAsState(
        targetValue = fill,
        animationSpec = tween(motion.stateChangeDurationMillis, easing = motion.stateChangeEasing),
        label = "calendar cell",
    )
    Box(
        modifier = Modifier
            .padding(spacing.xs / 2)
            .fillMaxSize()
            .clip(SakuShapes.sm)
            .background(animatedFill)
            .border(
                width = if (isToday && !isSelected) 1.5.dp else 0.dp,
                color = if (isToday && !isSelected) colors.primary else Color.Transparent,
                shape = SakuShapes.sm,
            )
            .clickable(
                enabled = enabled,
                interactionSource = interaction,
                indication = null,
                onClick = onTap,
            )
            .semantics {
                contentDescription = if (isToday) "Day $day, today" else "Day $day"
            },
        contentAlignment = Alignment.Center,
    ) {
        SakuText(
            text = day.toString(),
            style = SakuTheme.type.labelMedium.copy(fontSize = 13.sp),
            color = ink,
            maxLines = 1,
        )
    }
}

private val WeekdayInitials = listOf("M", "T", "W", "T", "F", "S", "S")
