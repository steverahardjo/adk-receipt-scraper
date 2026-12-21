package sjrah.saku.designsystem

import androidx.compose.runtime.staticCompositionLocalOf
import sjrah.saku.domain.SakuCurrency

/**
 * The base currency every money surface prints and parses with.
 *
 * The shell binds the user's choice around the app; previews and tests without a provider fall back
 * to USD, which is what every figure was written in before currencies existed.
 */
val LocalSakuCurrency = staticCompositionLocalOf { SakuCurrency.Usd }
