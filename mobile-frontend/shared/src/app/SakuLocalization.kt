@file:Suppress("INVISIBLE_REFERENCE", "INVISIBLE_MEMBER")
@file:OptIn(org.jetbrains.compose.resources.InternalResourceApi::class)

package sjrah.saku.app

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity
import org.jetbrains.compose.resources.ComposeEnvironment
import org.jetbrains.compose.resources.DensityQualifier
import org.jetbrains.compose.resources.LanguageQualifier
import org.jetbrains.compose.resources.LocalComposeEnvironment
import org.jetbrains.compose.resources.RegionQualifier
import org.jetbrains.compose.resources.ResourceEnvironment
import org.jetbrains.compose.resources.ScriptQualifier
import org.jetbrains.compose.resources.ThemeQualifier
import sjrah.saku.designsystem.LocalSakuAppearance
import sjrah.saku.domain.SakuLanguage

/**
 * Points Compose resources at the language chosen in settings.
 *
 * The platform locale stays the default outside the app; this scoped environment only overrides the
 * qualifiers for the resource lookup below it, so switching language in Settings updates every
 * `stringResource` without recreating the activity or restarting a desktop window.
 *
 * Compose resources marks the environment hook internal in 1.12, so the opt-in is contained to this
 * file: if the API goes public, only this provider has to change.
 */
@Composable
fun SakuLocalization(
    language: SakuLanguage,
    content: @Composable () -> Unit,
) {
    val density = LocalDensity.current.density
    val dark = LocalSakuAppearance.current?.isDark == true
    val environment = remember(language, density, dark) {
        SakuComposeEnvironment(language, density, dark)
    }
    CompositionLocalProvider(LocalComposeEnvironment provides environment, content = content)
}

private class SakuComposeEnvironment(
    private val language: SakuLanguage,
    private val density: Float,
    private val dark: Boolean,
) : ComposeEnvironment {
    @Composable
    override fun rememberEnvironment(): ResourceEnvironment = remember(language, density, dark) {
        ResourceEnvironment(
            language = LanguageQualifier(language.languageCode),
            script = ScriptQualifier(""),
            region = RegionQualifier(language.regionCode),
            theme = ThemeQualifier.selectByValue(dark),
            density = DensityQualifier.selectByDensity(density),
        )
    }
}
