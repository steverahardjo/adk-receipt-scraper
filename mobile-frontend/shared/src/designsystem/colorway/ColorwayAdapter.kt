package sjrah.saku.designsystem.colorway

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import sjrah.saku.designsystem.SakuColorwayPalette
import sjrah.saku.designsystem.SakuSemanticColors

/**
 * Turns colorway JSON into the full palette `SakuTheme` consumes.
 *
 * The JSON names the nine colours a designer picks per mode ([ModeTokens]); this adapter expands them
 * into a Material 3 [ColorScheme] plus [SakuSemanticColors]. A file may omit one mode block — the
 * missing mode is derived from the other with the same hues. A file may also carry `overrides` keyed
 * by Material slot name; they are applied after expansion so a migrated palette keeps its exact look.
 */
internal object ColorwayAdapter {
    /**
     * Parses one colorway JSON file.
     *
     * @param fallbackId the file name, used when the document omits `id`.
     * @throws IllegalArgumentException on malformed JSON, a missing title/token, or a bad hex value.
     */
    fun parseDocument(json: String, fallbackId: String): ColorwayDocument {
        val root = ColorwayJson.parse(json) as? JsonValue.Obj
            ?: fail("Colorway JSON must be an object")
        val title = root.string("title") ?: fail("Colorway JSON is missing \"title\"")
        val id = root.string("id")?.takeIf { it.isNotBlank() } ?: fallbackId
        val vibe = root.string("vibe") ?: ""
        val dark = root.mode("dark")
        val light = root.mode("light")
        require(dark != null || light != null) { "Colorway \"$id\" has neither a dark nor a light block" }
        return ColorwayDocument(id = id, title = title, vibe = vibe, dark = dark, light = light)
    }

    /** Expands a document into the light/dark schemes and semantics the theme wears. */
    fun toPalette(document: ColorwayDocument): SakuColorwayPalette {
        val darkTokens = document.dark ?: deriveDark(document.light ?: fail("no mode blocks"))
        val lightTokens = document.light ?: deriveLight(darkTokens)
        val dark = expand(darkTokens, isDark = true)
        val light = expand(lightTokens, isDark = false)
        return SakuColorwayPalette(
            light = light.scheme,
            dark = dark.scheme,
            lightSemantic = light.semantic,
            darkSemantic = dark.semantic,
        )
    }

    private fun JsonValue.Obj.mode(name: String): ModeTokens? {
        val value = fields[name] ?: return null
        val block = value as? JsonValue.Obj ?: fail("\"$name\" must be an object")
        fun token(key: String): Color {
            val text = block.string(key) ?: fail("mode \"$name\" is missing \"$key\"")
            return try {
                ColorwayMath.parseHex(text)
            } catch (error: IllegalArgumentException) {
                fail("mode \"$name\" key \"$key\": ${error.message}")
            }
        }
        val overrides = block.fields["overrides"]?.let { raw ->
            val objects = raw as? JsonValue.Obj ?: fail("mode \"$name\" \"overrides\" must be an object")
            objects.fields.mapValues { (key, value) ->
                val text = (value as? JsonValue.Text)
                    ?: fail("mode \"$name\" override \"$key\" must be a hex string")
                try {
                    ColorwayMath.parseHex(text.value)
                } catch (error: IllegalArgumentException) {
                    fail("mode \"$name\" override \"$key\": ${error.message}")
                }
            }
        }.orEmpty()
        return ModeTokens(
            background = token("background"),
            surface = token("surface"),
            border = token("border"),
            text = token("text"),
            mutedText = token("mutedText"),
            accent = token("accent"),
            positive = token("positive"),
            negative = token("negative"),
            pending = token("pending"),
            overrides = overrides,
        )
    }

    private fun JsonValue.Obj.string(key: String): String? =
        (fields[key] as? JsonValue.Text)?.value

    /**
     * Mirrors a dark palette into a light one with the same hues: surfaces become near-white, text
     * becomes the dark base, and the accents are darkened just enough to stay readable on white.
     */
    private fun deriveLight(dark: ModeTokens): ModeTokens {
        val background = ColorwayMath.mix(dark.surface, Color.White, 0.93f)
        val surface = Color.White
        return ModeTokens(
            background = background,
            surface = surface,
            border = ColorwayMath.mix(dark.border, Color.White, 0.72f),
            text = dark.background,
            mutedText = ColorwayMath.readable(
                ColorwayMath.mix(dark.mutedText, dark.text, 0.35f),
                background,
            ),
            accent = ColorwayMath.readable(dark.accent, surface),
            positive = ColorwayMath.readable(dark.positive, surface),
            negative = ColorwayMath.readable(dark.negative, surface),
            pending = ColorwayMath.readable(dark.pending, surface),
        )
    }

    /** Mirrors a light palette into a dark one with the same hues. */
    private fun deriveDark(light: ModeTokens): ModeTokens {
        val background = ColorwayMath.mix(light.surface, Color.Black, 0.95f)
        val surface = ColorwayMath.mix(light.surface, Color.Black, 0.92f)
        return ModeTokens(
            background = background,
            surface = surface,
            border = ColorwayMath.mix(light.border, Color.Black, 0.8f),
            text = ColorwayMath.mix(light.text, Color.White, 0.92f),
            mutedText = ColorwayMath.readable(
                ColorwayMath.mix(light.mutedText, Color.White, 0.45f),
                background,
            ),
            accent = ColorwayMath.readable(light.accent, surface),
            positive = ColorwayMath.readable(light.positive, surface),
            negative = ColorwayMath.readable(light.negative, surface),
            pending = ColorwayMath.readable(light.pending, surface),
        )
    }

    private data class ExpandedMode(val scheme: ColorScheme, val semantic: SakuSemanticColors)

    private fun expand(tokens: ModeTokens, isDark: Boolean): ExpandedMode {
        val accent = tokens.accent
        val surface = tokens.surface
        val background = tokens.background
        val text = tokens.text
        val positive = tokens.positive
        val negative = tokens.negative
        val pending = tokens.pending

        // Elevation ramp: darkest-first in dark mode, brightest-first in light mode.
        val lowest = if (isDark) ColorwayMath.darken(surface, 0.06f) else ColorwayMath.lighten(surface, 0.06f)
        val low = if (isDark) ColorwayMath.darken(surface, 0.03f) else ColorwayMath.lighten(surface, 0.03f)
        val high = if (isDark) ColorwayMath.lighten(surface, 0.05f) else ColorwayMath.darken(surface, 0.05f)
        val highest = if (isDark) ColorwayMath.lighten(surface, 0.09f) else ColorwayMath.darken(surface, 0.09f)
        val bright = ColorwayMath.lighten(surface, 0.12f)
        val dim = if (isDark) background else ColorwayMath.darken(surface, 0.08f)

        val secondary = ColorwayMath.mix(accent, surface, 0.55f)
        val secondaryContainer = ColorwayMath.mix(accent, surface, 0.8f)
        val surfaceVariant = ColorwayMath.mix(surface, tokens.border, 0.5f)
        val outline = ColorwayMath.mix(tokens.border, tokens.mutedText, 0.55f)

        val errorContainer = ColorwayMath.mix(negative, surface, 0.72f)
        val tertiaryContainer = ColorwayMath.mix(pending, surface, 0.72f)
        val successContainer = ColorwayMath.mix(positive, surface, 0.72f)
        val warningContainer = ColorwayMath.mix(pending, surface, 0.72f)

        val baseScheme = if (isDark) darkColorScheme(
            primary = accent,
            onPrimary = ColorwayMath.onColor(accent),
            primaryContainer = accent,
            onPrimaryContainer = ColorwayMath.onColor(accent),
            inversePrimary = ColorwayMath.mix(accent, text, 0.45f),
            secondary = secondary,
            onSecondary = ColorwayMath.onColor(secondary),
            secondaryContainer = secondaryContainer,
            onSecondaryContainer = text,
            tertiary = pending,
            onTertiary = ColorwayMath.onColor(pending),
            tertiaryContainer = tertiaryContainer,
            onTertiaryContainer = ColorwayMath.onColor(tertiaryContainer),
            error = negative,
            onError = ColorwayMath.onColor(negative),
            errorContainer = errorContainer,
            onErrorContainer = ColorwayMath.onColor(errorContainer),
            background = background,
            onBackground = text,
            surface = surface,
            onSurface = text,
            surfaceBright = bright,
            surfaceDim = dim,
            surfaceContainerLowest = lowest,
            surfaceContainerLow = low,
            surfaceContainer = surface,
            surfaceContainerHigh = high,
            surfaceContainerHighest = highest,
            surfaceVariant = surfaceVariant,
            onSurfaceVariant = tokens.mutedText,
            outline = outline,
            outlineVariant = tokens.border,
            inverseSurface = text,
            inverseOnSurface = background,
            scrim = Color.Black,
            surfaceTint = accent,
        ) else lightColorScheme(
            primary = accent,
            onPrimary = ColorwayMath.onColor(accent),
            primaryContainer = accent,
            onPrimaryContainer = ColorwayMath.onColor(accent),
            inversePrimary = ColorwayMath.mix(accent, text, 0.45f),
            secondary = secondary,
            onSecondary = ColorwayMath.onColor(secondary),
            secondaryContainer = secondaryContainer,
            onSecondaryContainer = text,
            tertiary = pending,
            onTertiary = ColorwayMath.onColor(pending),
            tertiaryContainer = tertiaryContainer,
            onTertiaryContainer = ColorwayMath.onColor(tertiaryContainer),
            error = negative,
            onError = ColorwayMath.onColor(negative),
            errorContainer = errorContainer,
            onErrorContainer = ColorwayMath.onColor(errorContainer),
            background = background,
            onBackground = text,
            surface = surface,
            onSurface = text,
            surfaceBright = bright,
            surfaceDim = dim,
            surfaceContainerLowest = lowest,
            surfaceContainerLow = low,
            surfaceContainer = surface,
            surfaceContainerHigh = high,
            surfaceContainerHighest = highest,
            surfaceVariant = surfaceVariant,
            onSurfaceVariant = tokens.mutedText,
            outline = outline,
            outlineVariant = tokens.border,
            inverseSurface = text,
            inverseOnSurface = background,
            scrim = Color.Black,
            surfaceTint = accent,
        )

        val baseSemantic = SakuSemanticColors(
            success = positive,
            onSuccess = ColorwayMath.onColor(positive),
            successContainer = successContainer,
            onSuccessContainer = ColorwayMath.onColor(successContainer),
            warning = pending,
            onWarning = ColorwayMath.onColor(pending),
            warningContainer = warningContainer,
            onWarningContainer = ColorwayMath.onColor(warningContainer),
            positive = positive,
            negative = negative,
            pending = pending,
        )

        return applyOverrides(baseScheme, baseSemantic, tokens.overrides)
    }

    private fun applyOverrides(
        baseScheme: ColorScheme,
        baseSemantic: SakuSemanticColors,
        overrides: Map<String, Color>,
    ): ExpandedMode {
        var scheme = baseScheme
        var semantic = baseSemantic
        for ((key, color) in overrides) {
            when (key) {
                "primary" -> scheme = scheme.copy(primary = color)
                "onPrimary" -> scheme = scheme.copy(onPrimary = color)
                "primaryContainer" -> scheme = scheme.copy(primaryContainer = color)
                "onPrimaryContainer" -> scheme = scheme.copy(onPrimaryContainer = color)
                "inversePrimary" -> scheme = scheme.copy(inversePrimary = color)
                "secondary" -> scheme = scheme.copy(secondary = color)
                "onSecondary" -> scheme = scheme.copy(onSecondary = color)
                "secondaryContainer" -> scheme = scheme.copy(secondaryContainer = color)
                "onSecondaryContainer" -> scheme = scheme.copy(onSecondaryContainer = color)
                "tertiary" -> scheme = scheme.copy(tertiary = color)
                "onTertiary" -> scheme = scheme.copy(onTertiary = color)
                "tertiaryContainer" -> scheme = scheme.copy(tertiaryContainer = color)
                "onTertiaryContainer" -> scheme = scheme.copy(onTertiaryContainer = color)
                "error" -> scheme = scheme.copy(error = color)
                "onError" -> scheme = scheme.copy(onError = color)
                "errorContainer" -> scheme = scheme.copy(errorContainer = color)
                "onErrorContainer" -> scheme = scheme.copy(onErrorContainer = color)
                "background" -> scheme = scheme.copy(background = color)
                "onBackground" -> scheme = scheme.copy(onBackground = color)
                "surface" -> scheme = scheme.copy(surface = color)
                "onSurface" -> scheme = scheme.copy(onSurface = color)
                "surfaceBright" -> scheme = scheme.copy(surfaceBright = color)
                "surfaceDim" -> scheme = scheme.copy(surfaceDim = color)
                "surfaceContainerLowest" -> scheme = scheme.copy(surfaceContainerLowest = color)
                "surfaceContainerLow" -> scheme = scheme.copy(surfaceContainerLow = color)
                "surfaceContainer" -> scheme = scheme.copy(surfaceContainer = color)
                "surfaceContainerHigh" -> scheme = scheme.copy(surfaceContainerHigh = color)
                "surfaceContainerHighest" -> scheme = scheme.copy(surfaceContainerHighest = color)
                "surfaceVariant" -> scheme = scheme.copy(surfaceVariant = color)
                "onSurfaceVariant" -> scheme = scheme.copy(onSurfaceVariant = color)
                "outline" -> scheme = scheme.copy(outline = color)
                "outlineVariant" -> scheme = scheme.copy(outlineVariant = color)
                "inverseSurface" -> scheme = scheme.copy(inverseSurface = color)
                "inverseOnSurface" -> scheme = scheme.copy(inverseOnSurface = color)
                "scrim" -> scheme = scheme.copy(scrim = color)
                "surfaceTint" -> scheme = scheme.copy(surfaceTint = color)
                "success" -> semantic = semantic.copy(success = color)
                "onSuccess" -> semantic = semantic.copy(onSuccess = color)
                "successContainer" -> semantic = semantic.copy(successContainer = color)
                "onSuccessContainer" -> semantic = semantic.copy(onSuccessContainer = color)
                "warning" -> semantic = semantic.copy(warning = color)
                "onWarning" -> semantic = semantic.copy(onWarning = color)
                "warningContainer" -> semantic = semantic.copy(warningContainer = color)
                "onWarningContainer" -> semantic = semantic.copy(onWarningContainer = color)
                "positive" -> semantic = semantic.copy(positive = color)
                "negative" -> semantic = semantic.copy(negative = color)
                "pending" -> semantic = semantic.copy(pending = color)
                else -> fail("Unknown override \"$key\"")
            }
        }
        return ExpandedMode(scheme, semantic)
    }

    private fun fail(message: String): Nothing = throw IllegalArgumentException(message)
}
