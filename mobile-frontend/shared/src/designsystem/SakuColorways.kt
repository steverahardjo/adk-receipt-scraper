package sjrah.saku.designsystem

import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Immutable

/**
 * The two colour schemes and semantic sets one [SakuColorway] resolves to.
 */
@Immutable
data class SakuColorwayPalette(
    val light: ColorScheme,
    val dark: ColorScheme,
    val lightSemantic: SakuSemanticColors,
    val darkSemantic: SakuSemanticColors,
)

/**
 * One palette the app can wear, parsed from a JSON file in `composeResources/files/colorways`.
 *
 * [title] and [vibe] are the document's own strings, so adding a colorway never touches the
 * localization tables.
 */
@Immutable
data class SakuColorway(
    val id: String,
    val title: String,
    val vibe: String,
    val palette: SakuColorwayPalette,
) {
    companion object {
        /** The id selected before the JSON catalog loads. */
        const val DefaultId = "indigo"

        /**
         * The built-in Indigo palette shown until the bundled JSON files parse. Mirrors
         * `indigo.json`, so the first frame is already the app's look instead of a flash of stock
         * Material colours.
         */
        val Fallback: SakuColorway = SakuColorway(
            id = DefaultId,
            title = "Indigo",
            vibe = "Obsidian calm",
            palette = SakuColorwayPalette(
                light = SakuLightColorScheme,
                dark = SakuDarkColorScheme,
                lightSemantic = SakuLightSemanticColors,
                darkSemantic = SakuDarkSemanticColors,
            ),
        )
    }
}
