package sjrah.saku.designsystem.colorway

import androidx.compose.ui.graphics.Color
import kotlin.math.pow

/**
 * Colour arithmetic for the colorway pipeline: CSS hex parsing, channel mixing, relative luminance
 * and the contrast checks that pick a foreground or validate a derived palette.
 *
 * Pure Kotlin over [Color] so it runs in common code and can be unit-tested without Compose runtime.
 */
internal object ColorwayMath {
    /** Near-black chosen for foregrounds on light surfaces (the Emerald base). */
    val Ink = Color(0xFF0B0D0F)

    /**
     * Parses a CSS hex colour: `#RGB`, `#RRGGBB` or `#RRGGBBAA`, with or without the leading `#`.
     * Case-insensitive. Throws [IllegalArgumentException] naming the offending value.
     */
    fun parseHex(value: String): Color {
        val hex = value.trim().removePrefix("#")
        require(hex.length == 3 || hex.length == 6 || hex.length == 8) {
            "Not a CSS hex colour: \"$value\""
        }
        require(hex.all { it.isDigit() || it.lowercaseChar() in 'a'..'f' }) {
            "Not a CSS hex colour: \"$value\""
        }
        val expanded = if (hex.length == 3) hex.map { "$it$it" }.joinToString("") else hex
        val red = expanded.substring(0, 2).toInt(16)
        val green = expanded.substring(2, 4).toInt(16)
        val blue = expanded.substring(4, 6).toInt(16)
        val alpha = if (expanded.length == 8) expanded.substring(6, 8).toInt(16) else 255
        return Color(red, green, blue, alpha)
    }

    /** Formats a colour as `#RRGGBBAA` for error messages and tests. */
    fun toHex(color: Color): String {
        fun channel(value: Float): String =
            (value * 255f + 0.5f).toInt().coerceIn(0, 255).toString(16).padStart(2, '0')
        return "#" + channel(color.red) + channel(color.green) + channel(color.blue) + channel(color.alpha)
    }

    /** Linear blend: [amount] `0` returns [a], `1` returns [b]. */
    fun mix(a: Color, b: Color, amount: Float): Color {
        val t = amount.coerceIn(0f, 1f)
        return Color(
            red = a.red + (b.red - a.red) * t,
            green = a.green + (b.green - a.green) * t,
            blue = a.blue + (b.blue - a.blue) * t,
            alpha = a.alpha + (b.alpha - a.alpha) * t,
        )
    }

    fun lighten(color: Color, amount: Float): Color = mix(color, Color.White, amount)

    fun darken(color: Color, amount: Float): Color = mix(color, Color.Black, amount)

    /** WCAG relative luminance (0 = black, 1 = white). */
    fun relativeLuminance(color: Color): Double {
        fun linearize(channel: Float): Double {
            val c = channel.toDouble()
            return if (c <= 0.03928) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)
        }
        return 0.2126 * linearize(color.red) +
            0.7152 * linearize(color.green) +
            0.0722 * linearize(color.blue)
    }

    /** WCAG contrast ratio between two opaque colours, `1f` (identical) to `21f` (black/white). */
    fun contrastRatio(a: Color, b: Color): Float {
        val first = relativeLuminance(a)
        val second = relativeLuminance(b)
        val lighter = maxOf(first, second)
        val darker = minOf(first, second)
        return ((lighter + 0.05) / (darker + 0.05)).toFloat()
    }

    /** Picks white or [Ink] for text/icons drawn on [background], whichever contrasts more. */
    fun onColor(background: Color): Color =
        if (contrastRatio(Color.White, background) >= contrastRatio(Ink, background)) {
            Color.White
        } else {
            Ink
        }

    /**
     * Nudges [color] toward white or black, whichever [background] calls for, until it reaches
     * [minContrast] against it. Used by the derived-mode rules so a generated palette stays readable.
     */
    fun readable(color: Color, background: Color, minContrast: Float = 4.5f): Color {
        if (contrastRatio(color, background) >= minContrast) return color
        val toward = if (relativeLuminance(background) < 0.5) Color.White else Color.Black
        var current = color
        repeat(100) {
            current = mix(current, toward, 0.02f)
            if (contrastRatio(current, background) >= minContrast) return current
        }
        return current
    }
}
