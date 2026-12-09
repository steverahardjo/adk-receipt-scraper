package sjrah.saku.feature.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import sjrah.saku.designsystem.SakuIcons
import sjrah.saku.designsystem.SakuShapes
import sjrah.saku.designsystem.SakuTheme
import sjrah.saku.designsystem.components.LabelLevel
import sjrah.saku.designsystem.components.MonoLevel
import sjrah.saku.designsystem.components.SakuButton
import sjrah.saku.designsystem.components.SakuButtonVariant
import sjrah.saku.designsystem.components.SakuCard
import sjrah.saku.designsystem.components.SakuCardVariant
import sjrah.saku.designsystem.components.SakuChromeEdge
import sjrah.saku.designsystem.components.SakuChromeScrollDriver
import sjrah.saku.designsystem.components.SakuFloatingHeader
import sjrah.saku.designsystem.components.SakuLabel
import sjrah.saku.designsystem.components.SakuListCard
import sjrah.saku.designsystem.components.SakuListRow
import sjrah.saku.designsystem.components.SakuMono
import sjrah.saku.designsystem.components.SakuSectionHeader
import sjrah.saku.designsystem.components.SakuSwitch
import sjrah.saku.designsystem.components.SakuText
import sjrah.saku.designsystem.components.SakuThemeToggle
import sjrah.saku.designsystem.components.rememberSakuChromeState
import sjrah.saku.designsystem.components.sakuChrome
import sjrah.saku.domain.SakuPreferences
import sjrah.saku.domain.WatchedApp
import sjrah.saku.domain.sampleWatchedApps
import sjrah.saku.domain.watchSummary

/**
 * The mobile daemon's consent list, on a page of its own.
 *
 * It is a page rather than a fold-out in Settings because it is a decision, not a detail: which apps
 * may hand Saku their notifications, and whether Android has allowed it at all. The master switch
 * comes along so the daemon can be turned off from the same place it was turned on.
 */
@Composable
fun DaemonAppsScreen(
    preferences: SakuPreferences,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SakuTheme.colors
    val semantic = SakuTheme.semantic
    val spacing = SakuTheme.spacing
    val chrome = rememberSakuChromeState()
    val scrollState = rememberScrollState()
    SakuChromeScrollDriver(scrollState, chrome)
    val daemonOn = preferences.notificationDaemon
    val access = preferences.notificationAccessGranted
    val watched = preferences.watchedApps

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.surface),
    ) {
        SakuFloatingHeader(
            title = "Saku",
            subtitle = "Mobile daemon",
            onBack = onBack,
            modifier = Modifier
                .padding(horizontal = spacing.pageMargin, vertical = spacing.sm)
                .sakuChrome(chrome, SakuChromeEdge.Top),
            actions = { SakuThemeToggle() },
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(horizontal = spacing.pageMargin)
                .padding(top = spacing.lg, bottom = spacing.xl),
            verticalArrangement = Arrangement.spacedBy(spacing.lg),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
                SakuLabel(
                    text = "Reads payment alerts",
                    level = LabelLevel.Medium,
                    color = colors.onSurfaceVariant,
                )
                SakuText(
                    text = if (watched.isEmpty()) {
                        "No apps allowed yet. Saku reads nothing until you switch one on."
                    } else {
                        "Saku reads the notifications these apps post, and only the ones that " +
                            "look like a payment. The text is parsed here on this device."
                    },
                    style = SakuTheme.type.bodyMedium,
                    color = colors.onSurfaceVariant,
                )
            }

            SakuCard(variant = SakuCardVariant.Elevated) {
                Column(verticalArrangement = Arrangement.spacedBy(spacing.md)) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(SakuShapes.pill)
                                .background(
                                    when {
                                        !daemonOn -> colors.outlineVariant
                                        !access -> semantic.warning
                                        else -> semantic.success
                                    },
                                ),
                        )
                        SakuLabel(
                            text = when {
                                !daemonOn -> "Off"
                                !access -> "Waiting for notification access"
                                else -> "Listening to ${watchSummary(sampleWatchedApps, watched)}"
                            },
                            level = LabelLevel.Medium,
                            color = when {
                                !daemonOn -> colors.onSurfaceVariant
                                !access -> semantic.warning
                                else -> semantic.success
                            },
                        )
                    }

                    InlineSwitch(
                        title = "Mobile daemon",
                        subtitle = "Read payment notifications from the apps you allow",
                        checked = daemonOn,
                        onCheckedChange = { preferences.notificationDaemon = it },
                    )
                }
            }

            if (!access) {
                SakuCard(variant = SakuCardVariant.Action) {
                    Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                        SakuLabel(text = "Allow notification access", level = LabelLevel.Large)
                        SakuText(
                            text = "Android has to hand Saku the alerts before any app on this " +
                                "list can be read. Saku asks for access once; the switch lives in " +
                                "system settings afterwards.",
                            style = SakuTheme.type.bodySmall,
                            color = colors.onSurfaceVariant,
                        )
                        SakuButton(
                            text = "Allow access",
                            onClick = { preferences.notificationAccessGranted = true },
                            variant = SakuButtonVariant.Tonal,
                            icon = SakuIcons.Lock,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(spacing.md)) {
                SakuSectionHeader(title = "Apps") {
                    SakuMono(
                        text = watchSummary(sampleWatchedApps, watched),
                        level = MonoLevel.Small,
                        color = colors.onSurfaceVariant,
                        maxLines = 1,
                    )
                }

                SakuListCard {
                    sampleWatchedApps.forEachIndexed { index, app ->
                        WatchedAppRow(
                            app = app,
                            watched = app.id in watched,
                            onWatchedChange = { preferences.setWatchedApp(app.id, it) },
                            showDivider = index < sampleWatchedApps.lastIndex,
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(spacing.md)) {
                SakuText(
                    text = "An app switched off here is never read again, and revoking notification " +
                        "access in system settings stops all of them at once.",
                    style = SakuTheme.type.bodySmall,
                    color = colors.onSurfaceVariant,
                )
                SakuButton(
                    text = "Done",
                    onClick = onBack,
                    variant = SakuButtonVariant.Tonal,
                    icon = SakuIcons.Check,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

/** One app in the watch list: what it is, the package it filters on, and its own switch. */
@Composable
internal fun WatchedAppRow(
    app: WatchedApp,
    watched: Boolean,
    onWatchedChange: (Boolean) -> Unit,
    showDivider: Boolean,
) {
    SakuListRow(
        title = app.name,
        subtitle = "${app.kind} \u00B7 ${app.packageName}",
        icon = if (app.kind == "Bank") SakuIcons.AccountBalance else SakuIcons.Wallet,
        showDivider = showDivider,
        trailing = {
            SakuSwitch(checked = watched, onCheckedChange = onWatchedChange)
        },
    )
}

/** A switch pair for cards that hold prose rather than a list — shared by settings and this page. */
@Composable
internal fun InlineSwitch(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val colors = SakuTheme.colors
    val spacing = SakuTheme.spacing

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(spacing.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(spacing.xs),
        ) {
            SakuLabel(text = title, level = LabelLevel.Large)
            SakuLabel(
                text = subtitle,
                level = LabelLevel.Small,
                color = colors.onSurfaceVariant,
            )
        }
        SakuSwitch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
