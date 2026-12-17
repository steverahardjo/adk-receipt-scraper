package sjrah.saku.designsystem.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import sjrah.saku.designsystem.SakuIcons
import sjrah.saku.designsystem.SakuShapes
import sjrah.saku.designsystem.SakuTheme
import sjrah.saku.localization.SakuStrings
import sjrah.saku.designsystem.components.charts.SakuBarChart
import sjrah.saku.designsystem.components.charts.SakuChartLegend
import sjrah.saku.designsystem.components.charts.SakuChartLegendItem
import sjrah.saku.designsystem.components.charts.SakuChartSlice
import sjrah.saku.designsystem.components.charts.SakuDonutChart
import sjrah.saku.designsystem.components.charts.SakuLineChart
import sjrah.saku.domain.ChartPoint

/** The chart shapes [SakuChatChart] can draw, mirroring the chart components it wraps. */
enum class SakuChatChartKind {
    Line,
    Bar,
    Donut,
}

/**
 * A chart as an answer shows it: a titled block that sits in the thread under the prose.
 *
 * This is the wrapper the chat uses instead of reaching for a chart component directly — titles,
 * captions, padding and the share legend are chat concerns, and the underlying charts stay usable on
 * their own screens.
 *
 * ```kotlin
 * SakuChatChart(
 *     title = "Runway",
 *     caption = "months covered",
 *     data = months.map { ChartPoint(it.label, it.value) },
 * )
 * ```
 *
 * @param data labelled values, drawn left to right; a [SakuChatChartKind.Donut] reads `value` as a
 *   share and colours its slices from the palette in order.
 * @param highlightIndex the emphasised entry, or `null` for a uniform series.
 */
@Composable
fun SakuChatChart(
    title: String,
    data: List<ChartPoint>,
    modifier: Modifier = Modifier,
    caption: String = "",
    kind: SakuChatChartKind = SakuChatChartKind.Line,
    highlightIndex: Int? = data.lastIndex,
) {
    if (data.isEmpty()) return
    val colors = SakuTheme.colors
    val spacing = SakuTheme.spacing
    val description = data.joinToString(
        prefix = "$title: ",
        separator = ", ",
    ) { "${it.label} ${it.value.toInt()}" }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(SakuShapes.md)
            .background(colors.surfaceContainer)
            .padding(spacing.md),
        verticalArrangement = Arrangement.spacedBy(spacing.sm),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SakuLabel(
                text = title,
                level = LabelLevel.Medium,
                modifier = Modifier.weight(1f),
                maxLines = 1,
            )
            if (caption.isNotEmpty()) {
                SakuMono(
                    text = caption,
                    level = MonoLevel.Small,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                )
            }
        }

        when (kind) {
            SakuChatChartKind.Line -> SakuLineChart(
                data = data,
                highlightIndex = highlightIndex,
                height = 116.dp,
                tightRange = true,
                contentDescription = description,
            )

            SakuChatChartKind.Bar -> SakuBarChart(
                data = data,
                highlightIndex = highlightIndex,
                height = 116.dp,
            )

            SakuChatChartKind.Donut -> {
                val palette = SakuTheme.chartPalette
                val slices = data.mapIndexed { index, datum ->
                    SakuChartSlice(datum.label, datum.value, palette[index % palette.size])
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(spacing.md),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SakuDonutChart(
                        slices = slices,
                        diameter = 96.dp,
                        ringThickness = 14.dp,
                        contentDescription = description,
                    )
                    SakuChartLegend(
                        items = slices.map { slice ->
                            SakuChartLegendItem(
                                label = slice.label,
                                value = "${slice.value.toInt()}%",
                                color = slice.color,
                            )
                        },
                        labelColor = colors.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

/** One option in a [SakuChatChoices] block. */
data class SakuChatOption(
    val id: String,
    val label: String,
    val detail: String = "",
)

/**
 * A multiple-choice question in the thread.
 *
 * Single-select answers on tap — a choice *is* the user's next message. Multi-select collects ticks
 * and only sends on [onConfirm], which is why the button is optional: pass `null` for a single-select
 * question and the tap does the work.
 */
@Composable
fun SakuChatChoices(
    prompt: String,
    options: List<SakuChatOption>,
    selected: Set<String>,
    onToggle: (String) -> Unit,
    modifier: Modifier = Modifier,
    multiSelect: Boolean = false,
    confirmLabel: String? = null,
    onConfirm: (() -> Unit)? = null,
) {
    val colors = SakuTheme.colors
    val spacing = SakuTheme.spacing
    val strings = SakuStrings.current.components

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(SakuShapes.md)
            .background(colors.surfaceContainer)
            .padding(spacing.md),
        verticalArrangement = Arrangement.spacedBy(spacing.sm),
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(spacing.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = SakuIcons.FilterList,
                contentDescription = null,
                tint = colors.primary,
                modifier = Modifier.size(spacing.lg),
            )
            SakuMono(
                text = if (multiSelect) strings.pickAny else strings.pickOne,
                level = MonoLevel.Small,
                color = colors.primary,
                maxLines = 1,
            )
        }

        SakuLabel(text = prompt, level = LabelLevel.Large)

        options.forEach { option ->
            val isSelected = option.id in selected
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(SakuShapes.sm)
                    .background(if (isSelected) colors.secondaryContainer else colors.surfaceContainerHigh)
                    .border(
                        width = 1.dp,
                        color = if (isSelected) colors.primary else Color.Transparent,
                        shape = SakuShapes.sm,
                    )
                    .clickable(
                        role = if (multiSelect) Role.Checkbox else Role.RadioButton,
                    ) { onToggle(option.id) }
                    .padding(horizontal = spacing.md, vertical = spacing.sm),
                horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = if (isSelected) {
                        SakuIcons.CheckCircle
                    } else {
                        SakuIcons.RadioButtonUnchecked
                    },
                    contentDescription = null,
                    tint = if (isSelected) colors.primary else colors.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    SakuLabel(
                        text = option.label,
                        level = LabelLevel.Large,
                        color = if (isSelected) colors.onSecondaryContainer else colors.onSurface,
                    )
                    if (option.detail.isNotEmpty()) {
                        SakuLabel(
                            text = option.detail,
                            level = LabelLevel.Small,
                            color = colors.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        if (multiSelect && onConfirm != null) {
            SakuButton(
                text = confirmLabel ?: strings.sendChoice,
                onClick = onConfirm,
                variant = SakuButtonVariant.Tonal,
                icon = SakuIcons.Send,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

/** The kinds of file a chat answer can hand over; drives the glyph on [SakuChatFile]. */
enum class SakuChatFileKind(val label: String) {
    Pdf("PDF"),
    Csv("CSV"),
    Image("Image"),
}

/**
 * A file an answer offers: what it is, how big, and a download affordance.
 *
 * The row is metadata-first — name over `kind · size` — because the download itself is a tap on the
 * whole row, not a hunt for a small button. Once [downloaded], the trailing tile turns into a check
 * and the row stops asking: the file is on the device.
 */
@Composable
fun SakuChatFile(
    name: String,
    detail: String,
    sizeLabel: String,
    kind: SakuChatFileKind,
    onDownload: () -> Unit,
    modifier: Modifier = Modifier,
    downloaded: Boolean = false,
) {
    val colors = SakuTheme.colors
    val spacing = SakuTheme.spacing
    val strings = SakuStrings.current.components
    val kindLabel = when (kind) {
        SakuChatFileKind.Pdf -> strings.pdfKind
        SakuChatFileKind.Csv -> "CSV"
        SakuChatFileKind.Image -> strings.imageFileKind
    }
    val glyph: ImageVector = if (kind == SakuChatFileKind.Image) {
        SakuIcons.Image
    } else {
        SakuIcons.Description
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(SakuShapes.md)
            .background(colors.surfaceContainer)
            .clickable(role = Role.Button, onClick = onDownload)
            .padding(spacing.md),
        horizontalArrangement = Arrangement.spacedBy(spacing.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(SakuShapes.sm)
                .background(colors.surfaceContainerHighest),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = glyph,
                contentDescription = null,
                tint = colors.primary,
                modifier = Modifier.size(20.dp),
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            SakuLabel(text = name, level = LabelLevel.Large, maxLines = 1)
            SakuMono(
                text = listOf(kindLabel, detail, sizeLabel).filter { it.isNotEmpty() }.joinToString(" · "),
                level = MonoLevel.Small,
                color = colors.onSurfaceVariant,
                maxLines = 1,
            )
        }
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(SakuShapes.pill)
                .background(if (downloaded) colors.surfaceContainerHighest else colors.primaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            if (downloaded) {
                Icon(
                    imageVector = SakuIcons.Check,
                    contentDescription = strings.downloaded,
                    tint = SakuTheme.semantic.positive,
                    modifier = Modifier.size(18.dp),
                )
            } else {
                DownloadGlyph(tint = colors.onPrimaryContainer, modifier = Modifier.size(18.dp))
            }
        }
    }
}

/** One entry in a [SakuChatSources] row: where a figure came from. */
data class SakuChatSource(
    val id: String,
    val label: String,
    val detail: String = "",
    val kind: SakuChatSourceKind = SakuChatSourceKind.Pocket,
)

/** The kind of evidence a [SakuChatSource] is: drives the glyph and the colour. */
enum class SakuChatSourceKind {
    Pocket,
    Alert,
    Document,
    Quote,
    Web,
}

/**
 * The badge row under an answer that says where its numbers came from.
 *
 * Sits last in the bubble, under the figures it backs. Chips rather than a list: sources are a
 * footnote, and a footnote that takes four lines stops being one. With [onSourceClick] each badge is
 * a button — the evidence behind a figure should be interrogable, not just decorative.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SakuChatSources(
    sources: List<SakuChatSource>,
    modifier: Modifier = Modifier,
    label: String? = null,
    onSourceClick: ((SakuChatSource) -> Unit)? = null,
) {
    if (sources.isEmpty()) return
    val colors = SakuTheme.colors
    val spacing = SakuTheme.spacing
    val resolvedLabel = label ?: SakuStrings.current.components.sources

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(colors.outlineVariant),
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(spacing.xs),
            verticalArrangement = Arrangement.spacedBy(spacing.xs),
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            SakuMono(
                text = resolvedLabel.uppercase(),
                level = MonoLevel.Small,
                color = colors.onSurfaceVariant,
                modifier = Modifier.padding(end = spacing.xs),
                maxLines = 1,
            )
            sources.forEach { source ->
                SourceChip(source = source, onClick = onSourceClick?.let { { it(source) } })
            }
        }
    }
}

@Composable
private fun SourceChip(source: SakuChatSource, onClick: (() -> Unit)? = null) {
    val colors = SakuTheme.colors
    val spacing = SakuTheme.spacing
    val tint = when (source.kind) {
        SakuChatSourceKind.Pocket -> colors.primary
        SakuChatSourceKind.Alert -> SakuTheme.semantic.warning
        SakuChatSourceKind.Document -> colors.onSurfaceVariant
        SakuChatSourceKind.Quote -> SakuTheme.semantic.positive
        SakuChatSourceKind.Web -> colors.tertiary
    }
    val glyph = when (source.kind) {
        SakuChatSourceKind.Pocket -> SakuIcons.Wallet
        SakuChatSourceKind.Alert -> SakuIcons.Notifications
        SakuChatSourceKind.Document -> SakuIcons.Description
        SakuChatSourceKind.Quote -> SakuIcons.ShowChart
        SakuChatSourceKind.Web -> SakuIcons.Link
    }

    val clickModifier = if (onClick == null) {
        Modifier
    } else {
        Modifier.clickable(role = Role.Button, onClick = onClick)
    }

    Row(
        modifier = Modifier
            .clip(SakuShapes.pill)
            .background(colors.surfaceContainerHigh)
            .then(clickModifier)
            .padding(horizontal = spacing.sm, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = glyph,
            contentDescription = source.kind.name,
            tint = tint,
            modifier = Modifier.size(12.dp),
        )
        SakuMono(
            text = if (source.detail.isEmpty()) source.label else "${source.label} · ${source.detail}",
            level = MonoLevel.Small,
            color = colors.onSurfaceVariant,
            maxLines = 1,
        )
    }
}

/** An arrow into a tray, drawn rather than pulled in: the icon set has no download glyph yet. */
@Composable
private fun DownloadGlyph(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val stroke = 1.8.dp.toPx()
        val width = size.width
        val height = size.height
        val centre = width / 2f
        drawLine(
            color = tint,
            start = Offset(centre, height * 0.1f),
            end = Offset(centre, height * 0.62f),
            strokeWidth = stroke,
            cap = StrokeCap.Round,
        )
        val path = androidx.compose.ui.graphics.Path().apply {
            moveTo(centre - width * 0.22f, height * 0.44f)
            lineTo(centre, height * 0.68f)
            lineTo(centre + width * 0.22f, height * 0.44f)
        }
        drawPath(
            path = path,
            color = tint,
            style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
        drawLine(
            color = tint,
            start = Offset(width * 0.16f, height * 0.86f),
            end = Offset(width * 0.84f, height * 0.86f),
            strokeWidth = stroke,
            cap = StrokeCap.Round,
        )
    }
}
