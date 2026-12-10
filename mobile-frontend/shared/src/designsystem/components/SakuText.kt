package sjrah.saku.designsystem.components

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import sjrah.saku.designsystem.SakuTheme
import sjrah.saku.designsystem.tabularNumbers

/**
 * Typography components from the Saku sticker sheet: `typography-display`, `typography-body` and
 * `typography-label`.
 *
 * All numeric output should go through the `numeric = true` path (or [SakuMono]) so figures line up
 * with `tabular-nums`.
 */
@Composable
fun SakuText(
    text: String,
    style: TextStyle,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    textAlign: TextAlign? = null,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip,
) {
    Text(
        text = text,
        modifier = modifier,
        color = color,
        style = style,
        textAlign = textAlign,
        maxLines = maxLines,
        overflow = overflow,
    )
}

/** Same as [SakuText], for text assembled with [buildAnnotatedString]. */
@Composable
fun SakuText(
    text: AnnotatedString,
    style: TextStyle,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    textAlign: TextAlign? = null,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip,
) {
    Text(
        text = text,
        modifier = modifier,
        color = color,
        style = style,
        textAlign = textAlign,
        maxLines = maxLines,
        overflow = overflow,
    )
}

/** `typography-display` — net worth totals and other hero figures. */
@Composable
fun SakuDisplay(
    text: String,
    modifier: Modifier = Modifier,
    mobile: Boolean = true,
    numeric: Boolean = true,
    color: Color = Color.Unspecified,
    maxLines: Int = 1,
    textAlign: TextAlign? = null,
) {
    val type = SakuTheme.type
    SakuText(
        text = text,
        style = (if (mobile) type.displayLargeMobile else type.displayLarge).maybeNumeric(numeric),
        modifier = modifier,
        color = color,
        maxLines = maxLines,
        textAlign = textAlign,
    )
}

/** `typography-display` headline slot — section heroes inside cards. */
@Composable
fun SakuHeadline(
    text: String,
    modifier: Modifier = Modifier,
    level: HeadlineLevel = HeadlineLevel.Large,
    numeric: Boolean = false,
    color: Color = Color.Unspecified,
    maxLines: Int = Int.MAX_VALUE,
    textAlign: TextAlign? = null,
) {
    val type = SakuTheme.type
    val style = when (level) {
        HeadlineLevel.Large -> type.headlineLarge
        HeadlineLevel.Medium -> type.headlineMedium
        HeadlineLevel.Small -> type.headlineSmall
    }
    SakuText(text, style.maybeNumeric(numeric), modifier, color, textAlign, maxLines)
}

enum class HeadlineLevel { Large, Medium, Small }

/** Row/section titles: 18sp semibold by default. */
@Composable
fun SakuTitle(
    text: String,
    modifier: Modifier = Modifier,
    level: TitleLevel = TitleLevel.Large,
    numeric: Boolean = false,
    color: Color = Color.Unspecified,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip,
    textAlign: TextAlign? = null,
) {
    val type = SakuTheme.type
    val style = when (level) {
        TitleLevel.Large -> type.titleLarge
        TitleLevel.Medium -> type.titleMedium
        TitleLevel.Small -> type.titleSmall
    }
    SakuText(text, style.maybeNumeric(numeric), modifier, color, textAlign, maxLines, overflow)
}

enum class TitleLevel { Large, Medium, Small }

/** `typography-body` — descriptive copy, chat responses, transaction subtitles. */
@Composable
fun SakuBody(
    text: String,
    modifier: Modifier = Modifier,
    level: BodyLevel = BodyLevel.Medium,
    numeric: Boolean = false,
    color: Color = Color.Unspecified,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip,
    textAlign: TextAlign? = null,
) {
    val type = SakuTheme.type
    val style = when (level) {
        BodyLevel.Large -> type.bodyLarge
        BodyLevel.Medium -> type.bodyMedium
        BodyLevel.Small -> type.bodySmall
    }
    SakuText(text, style.maybeNumeric(numeric), modifier, color, textAlign, maxLines, overflow)
}

enum class BodyLevel { Large, Medium, Small }

/** `typography-label` — buttons, chips, field labels, captions. */
@Composable
fun SakuLabel(
    text: String,
    modifier: Modifier = Modifier,
    level: LabelLevel = LabelLevel.Medium,
    numeric: Boolean = false,
    color: Color = Color.Unspecified,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip,
    textAlign: TextAlign? = null,
) {
    val type = SakuTheme.type
    val style = when (level) {
        LabelLevel.Large -> type.labelLarge
        LabelLevel.Medium -> type.labelMedium
        LabelLevel.Small -> type.labelSmall
    }
    SakuText(text, style.maybeNumeric(numeric), modifier, color, textAlign, maxLines, overflow)
}

enum class LabelLevel { Large, Medium, Small }

/** Space Mono — currency codes, masked account numbers and tabular deltas. */
@Composable
fun SakuMono(
    text: String,
    modifier: Modifier = Modifier,
    level: MonoLevel = MonoLevel.Medium,
    numeric: Boolean = true,
    color: Color = Color.Unspecified,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip,
    textAlign: TextAlign? = null,
) {
    val type = SakuTheme.type
    val style = when (level) {
        MonoLevel.Medium -> type.monoMedium
        MonoLevel.Small -> type.monoSmall
        MonoLevel.Caption -> type.monoCaption
    }
    SakuText(text, style.maybeNumeric(numeric), modifier, color, textAlign, maxLines, overflow)
}

/**
 * Mono levels: [Medium] for figures, [Small] for metadata, [Caption] for the uppercase micro-label
 * above a group of rows.
 */
enum class MonoLevel { Medium, Small, Caption }

private fun TextStyle.maybeNumeric(numeric: Boolean): TextStyle = if (numeric) tabularNumbers() else this
