package sjrah.saku.designsystem.colorway

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/**
 * The nine colours a colorway JSON file names for one mode, plus optional Material slot pins.
 *
 * The adapter expands these into a full Material 3 `ColorScheme` and `SakuSemanticColors`; [overrides]
 * are applied afterwards so a migrated palette can be pinned to its exact existing values.
 */
@Immutable
data class ModeTokens(
    val background: Color,
    val surface: Color,
    val border: Color,
    val text: Color,
    val mutedText: Color,
    val accent: Color,
    val positive: Color,
    val negative: Color,
    val pending: Color,
    /** Material slot name (e.g. `primaryContainer`, `success`) → colour. */
    val overrides: Map<String, Color> = emptyMap(),
)

/**
 * One parsed colorway file: the identity shown in settings and whichever mode blocks the file
 * carries. A missing block is derived by the adapter from the one that is present.
 */
@Immutable
data class ColorwayDocument(
    val id: String,
    val title: String,
    val vibe: String,
    val dark: ModeTokens?,
    val light: ModeTokens?,
)
