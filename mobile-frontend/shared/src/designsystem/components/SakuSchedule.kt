/**
 * The month grid and the row that says what is coming: two views of the same calendar.
 *
 * Merged from `SakuCalendar.kt` and `SakuCommitmentRow.kt`:
 * one package, one register, and the seams between them are private helpers nobody imports.
 */
package sjrah.saku.designsystem.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import sjrah.saku.designsystem.SakuIcons
import sjrah.saku.designsystem.SakuShapes
import sjrah.saku.designsystem.SakuTheme
import sjrah.saku.localization.SakuStrings
import sjrah.saku.localization.fill
import sjrah.saku.localization.weekdayInitials

/** How much a day spent, as one of four buckets. Nothing draws an unbucketed figure in a cell. */
enum class SakuCalendarIntensity {
    None,
    Low,
    Medium,
    High,
}

/**
 * What is scheduled on a day, drawn as a 3dp dot under the number.
 *
 * The dot is a second layer beside the spend heat, not a replacement: a past day can have both a
 * figure and a settled bill. Ember/coral is deliberately the only colour that reads as a warning;
 * scheduled dates are a quiet emerald, because "something is here" is an invitation, not an alarm.
 */
enum class SakuCalendarMarker {
    None,
    Scheduled,
    Overdue,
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
    markerOf: (Int) -> SakuCalendarMarker = { SakuCalendarMarker.None },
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
    val strings = SakuStrings.current.components
    val weekdayInitials = SakuStrings.current.labels.weekdayInitials
    val rows = ((leadingBlanks + daysInMonth) + 6) / 7
    var gridSize by remember { mutableStateOf(IntSize.Zero) }
    // The day the current drag started on; the span grows from here as the finger moves.
    var anchor by remember { mutableStateOf<Int?>(null) }
    // The drag detector outlives recompositions, so it must read the current callbacks rather than
    // the ones captured when the month grid was built.
    val currentEnabledOf by rememberUpdatedState(enabledOf)
    val currentOnRangeStart by rememberUpdatedState(onRangeStart)
    val currentOnRangeExtend by rememberUpdatedState(onRangeExtend)
    val currentOnRangeEnd by rememberUpdatedState(onRangeEnd)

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
                contentDescription = strings.previousMonth,
                onClick = onPreviousMonth,
                containerColor = Color.Transparent,
                size = 32.dp,
                iconSize = 18.dp,
            )
            SakuLabel(text = monthLabel, level = LabelLevel.Large)
            SakuIconButton(
                icon = SakuIcons.ChevronRight,
                contentDescription = strings.nextMonth,
                onClick = onNextMonth,
                containerColor = Color.Transparent,
                size = 32.dp,
                iconSize = 18.dp,
            )
        }

        Row(modifier = Modifier.fillMaxWidth()) {
            weekdayInitials.forEach { initial ->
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
                                if (currentEnabledOf(day)) {
                                    anchor = day
                                    currentOnRangeStart(day)
                                }
                            }
                        },
                        onDrag = { change, _ ->
                            change.consume()
                            val start = anchor
                            val day = dayAt(change.position)
                            if (start != null && day != null && currentEnabledOf(day) && day >= start) {
                                currentOnRangeExtend(day)
                            }
                        },
                        onDragEnd = {
                            if (anchor != null) currentOnRangeEnd()
                            anchor = null
                        },
                        onDragCancel = {
                            if (anchor != null) currentOnRangeEnd()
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
                                    marker = markerOf(day),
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
    marker: SakuCalendarMarker,
    isSelected: Boolean,
    isToday: Boolean,
    enabled: Boolean,
    onTap: () -> Unit,
) {
    val colors = SakuTheme.colors
    val semantic = SakuTheme.semantic
    val motion = SakuTheme.motion
    val spacing = SakuTheme.spacing
    val strings = SakuStrings.current.components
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
                contentDescription = buildString {
                    append(
                        if (isToday) {
                            strings.dayTodayDescriptionTemplate.fill(day)
                        } else {
                            strings.dayDescriptionTemplate.fill(day)
                        },
                    )
                    if (marker == SakuCalendarMarker.Overdue) append(strings.dayOverdueSuffix)
                    else if (marker == SakuCalendarMarker.Scheduled) append(strings.dayScheduledSuffix)
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        SakuText(
            text = day.toString(),
            style = SakuTheme.type.labelMedium.copy(fontSize = 13.sp),
            color = ink,
            maxLines = 1,
        )
        if (marker != SakuCalendarMarker.None) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 5.dp)
                    .size(3.dp)
                    .clip(SakuShapes.pill)
                    .background(
                        if (marker == SakuCalendarMarker.Overdue) {
                            semantic.negative
                        } else {
                            semantic.positive
                        },
                    ),
            )
        }
    }
}

/**
 * One thing on a schedule: when, what, how much, and how it stands.
 *
 * The day cell is the leading element instead of an icon, because the date *is* the content of a
 * schedule — a bill's merchant glyph is decoration, and a row without it still reads. The cell shows
 * the day over the month so two rows for the same day look alike and a month boundary is visible
 * without reading the sentence.
 *
 * The register is spending's, not the vault's: Geist for the title, mono for the meta and the figure,
 * and a filled row inside a 24dp card. A commitment is a plan, which is spending — the vault's
 * hairlines are for what is already held.
 *
 * @param day `18` — the day of the month, printed in the cell.
 * @param month `DEC` — already shortened; the cell uppercases nothing on the caller's behalf.
 * @param amount `$180.00` or `Amount TBD`; the caller decides which, because only the domain knows
 *   whether a figure exists.
 * @param tone the pill's state, which also decides whether the row reads as done: `Paid` and
 *   `Cancelled` dim the title and the figure, so a settled row no longer competes with an open one.
 * @param showDivider draws the hairline above the row, matching [SakuListRow].
 * @param onClick opens the item's detail; omit to make the row read-only.
 */
@Composable
fun SakuCommitmentRow(
    day: String,
    month: String,
    title: String,
    meta: String,
    amount: String,
    tone: SakuDueTone,
    modifier: Modifier = Modifier,
    showDivider: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    val colors = SakuTheme.colors
    val spacing = SakuTheme.spacing
    val motion = SakuTheme.motion
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val settled = tone == SakuDueTone.Paid || tone == SakuDueTone.Cancelled

    val rowColor by animateColorAsState(
        targetValue = if (hovered && onClick != null) colors.surfaceContainer else Color.Transparent,
        animationSpec = tween(motion.stateChangeDurationMillis, easing = motion.stateChangeEasing),
        label = "SakuCommitmentRow hover",
    )

    Column(modifier = modifier.fillMaxWidth()) {
        if (showDivider) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(colors.outlineVariant),
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(rowColor)
                .then(
                    if (onClick != null) {
                        Modifier.clickable(
                            interactionSource = interaction,
                            indication = ripple(bounded = true),
                            role = Role.Button,
                            onClick = onClick,
                        )
                    } else {
                        Modifier
                    },
                )
                .padding(vertical = spacing.sm),
            horizontalArrangement = Arrangement.spacedBy(spacing.md),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SakuDayCell(day = day, month = month)
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                SakuBody(
                    text = title,
                    level = BodyLevel.Medium,
                    maxLines = 1,
                    color = if (settled) colors.onSurfaceVariant else Color.Unspecified,
                )
                SakuMono(
                    text = meta,
                    level = MonoLevel.Caption,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                SakuMono(
                    text = amount,
                    level = MonoLevel.Small,
                    color = if (settled) colors.onSurfaceVariant else colors.onSurface,
                    maxLines = 1,
                )
                val labels = SakuStrings.current.labels
                SakuDuePill(
                    tone = tone,
                    text = when (tone) {
                        SakuDueTone.Due -> labels.stateDue
                        SakuDueTone.Overdue -> labels.stateOverdue
                        SakuDueTone.Paid -> labels.statePaid
                        SakuDueTone.Cancelled -> labels.stateCancelled
                    },
                )
            }
        }
    }
}

/**
 * `18` over `DEC` on a high surface: the date as a token, not a sentence.
 *
 * Shared by the schedule row and the detail sheet that opens from it, so the day a row advertises is
 * drawn the same way once the row is open — a sheet that restated the date in a third style would make
 * the reader re-find it.
 *
 * @param large the sheet's size: the same cell, 16sp taller, for the one place the date is the subject.
 */
@Composable
fun SakuDayCell(
    day: String,
    month: String,
    modifier: Modifier = Modifier,
    large: Boolean = false,
) {
    val colors = SakuTheme.colors
    val spacing = SakuTheme.spacing

    Column(
        modifier = modifier
            .widthIn(min = if (large) 56.dp else 40.dp)
            .clip(SakuShapes.sm)
            .background(colors.surfaceContainerHigh)
            .padding(
                vertical = if (large) spacing.sm else spacing.xs,
                horizontal = spacing.xs,
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(if (large) 2.dp else 1.dp),
    ) {
        SakuText(
            text = day,
            style = SakuTheme.type.titleMedium.copy(fontSize = if (large) 22.sp else 16.sp),
            color = colors.onSurface,
            maxLines = 1,
            textAlign = TextAlign.Center,
        )
        SakuMono(
            text = month.uppercase(),
            level = MonoLevel.Caption,
            color = colors.onSurfaceVariant,
            maxLines = 1,
        )
    }
}
