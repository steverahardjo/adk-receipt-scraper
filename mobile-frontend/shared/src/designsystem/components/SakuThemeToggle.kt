package sjrah.saku.designsystem.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import sjrah.saku.designsystem.LocalSakuAppearance
import sjrah.saku.designsystem.SakuThemeMode
import sjrah.saku.designsystem.icon

/**
 * Cycles the appearance between system, light and dark.
 *
 * Renders nothing when no appearance controller is in scope (isolated component previews), so it is
 * always safe to drop into a header.
 */
@Composable
fun SakuThemeToggle(
    modifier: Modifier = Modifier,
    mode: SakuThemeMode? = null,
    onToggle: (() -> Unit)? = null,
) {
    val appearance = LocalSakuAppearance.current
    val currentMode = mode ?: appearance?.mode ?: return

    SakuIconButton(
        icon = currentMode.icon,
        contentDescription = "Appearance: ${currentMode.label}. Switch theme",
        onClick = { onToggle?.invoke() ?: appearance?.cycle() },
        modifier = modifier,
    )
}
