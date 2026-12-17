package sjrah.saku.feature.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import sjrah.saku.designsystem.SakuShapes
import sjrah.saku.designsystem.SakuTheme
import sjrah.saku.designsystem.components.LabelLevel
import sjrah.saku.designsystem.components.SakuLabel
import sjrah.saku.domain.DaemonStatus
import sjrah.saku.domain.sampleWatchedApps
import sjrah.saku.domain.watchSummary

/** The daemon's dot and one-line status, shared by the settings card and its apps page. */
@Composable
internal fun DaemonStatusRow(status: DaemonStatus, watched: Set<String>) {
    val colors = SakuTheme.colors
    val semantic = SakuTheme.semantic
    val label = when (status) {
        DaemonStatus.Off -> "Off"
        DaemonStatus.WaitingForAccess -> "Waiting for notification access"
        DaemonStatus.NoApps -> "No apps allowed"
        DaemonStatus.Listening -> "Listening to ${watchSummary(sampleWatchedApps, watched)}"
    }
    val tone = when (status) {
        DaemonStatus.Off -> colors.onSurfaceVariant
        DaemonStatus.WaitingForAccess -> semantic.warning
        DaemonStatus.NoApps, DaemonStatus.Listening -> semantic.success
    }
    Row(
        horizontalArrangement = Arrangement.spacedBy(SakuTheme.spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(SakuShapes.pill)
                .background(
                    when (status) {
                        DaemonStatus.Off -> colors.outlineVariant
                        DaemonStatus.WaitingForAccess -> semantic.warning
                        DaemonStatus.NoApps, DaemonStatus.Listening -> semantic.success
                    },
                ),
        )
        SakuLabel(
            text = label,
            level = LabelLevel.Medium,
            color = tone,
        )
    }
}
