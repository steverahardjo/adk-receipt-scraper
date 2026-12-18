package sjrah.saku.designsystem

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import sjrah.saku.domain.SakuCurrency
import sjrah.saku.domain.formatMoney

/**
 * The base currency every money surface prints and parses with.
 *
 * The shell binds the user's choice around the app; previews and tests without a provider fall back
 * to USD, which is what every figure was written in before currencies existed.
 */
val LocalSakuCurrency = staticCompositionLocalOf { SakuCurrency.Usd }

/**
 * `$1,250.00` in the bound currency — the shorthand for [formatMoney] that reads the composition
 * local instead of threading a parameter through every label.
 */
@Composable
@ReadOnlyComposable
fun money(cents: Int, compact: Boolean = false): String =
    formatMoney(cents, LocalSakuCurrency.current, compact)
