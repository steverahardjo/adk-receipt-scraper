package sjrah.saku.feature.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import sjrah.saku.designsystem.SakuIcons
import sjrah.saku.designsystem.SakuShapes
import sjrah.saku.designsystem.SakuTheme
import sjrah.saku.designsystem.components.LabelLevel
import sjrah.saku.designsystem.components.SakuCard
import sjrah.saku.designsystem.components.SakuCardVariant
import sjrah.saku.designsystem.components.SakuLabel
import sjrah.saku.designsystem.components.SakuListCard
import sjrah.saku.designsystem.components.SakuListRow
import sjrah.saku.designsystem.components.SakuSectionHeader
import sjrah.saku.designsystem.components.SakuTitle
import sjrah.saku.designsystem.components.TitleLevel
import sjrah.saku.designsystem.icon
import sjrah.saku.domain.SakuUser
import sjrah.saku.domain.PortfolioSnapshot
import sjrah.saku.domain.formatUsd
import sjrah.saku.domain.samplePortfolio
import sjrah.saku.localization.SakuStrings
import sjrah.saku.localization.fill

@Composable
internal fun ProfileCard(user: SakuUser, portfolio: PortfolioSnapshot = samplePortfolio) {
    val colors = SakuTheme.colors
    val spacing = SakuTheme.spacing
    val copy = SakuStrings.current.settings

    SakuCard(variant = SakuCardVariant.Elevated) {
        Column(verticalArrangement = Arrangement.spacedBy(spacing.lg)) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(spacing.md),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Big version of the header monogram; non-interactive here, the card is the
                // identity summary rather than another way into this page.
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(SakuShapes.pill)
                        .background(colors.primaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    SakuTitle(
                        text = user.initials,
                        level = TitleLevel.Large,
                        color = colors.onPrimaryContainer,
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(spacing.xs),
                ) {
                    SakuTitle(text = user.name, level = TitleLevel.Large, maxLines = 1)
                    SakuLabel(
                        text = user.email,
                        level = LabelLevel.Medium,
                        color = colors.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
                    SakuLabel(
                        text = user.plan,
                        level = LabelLevel.Medium,
                        color = colors.onSurfaceVariant,
                    )
                    SakuLabel(
                        text = copy.memberSinceTemplate.fill(user.memberSince),
                        level = LabelLevel.Medium,
                        color = colors.onSurfaceVariant,
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    SakuTitle(text = formatUsd(portfolio.netWorthCents), level = TitleLevel.Large, numeric = true)
                    SakuLabel(
                        text = copy.netWorth,
                        level = LabelLevel.Medium,
                        color = colors.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
internal fun AboutSection() {
    val spacing = SakuTheme.spacing
    val copy = SakuStrings.current.settings

    Column(verticalArrangement = Arrangement.spacedBy(spacing.md)) {
        SakuSectionHeader(title = copy.about)
        SakuListCard {
            SakuListRow(
                title = copy.version,
                subtitle = copy.versionValue,
                icon = SakuIcons.Info,
            )
            SakuListRow(
                title = copy.designReferences,
                subtitle = copy.designReferencesSubtitle,
                icon = SakuIcons.Description,
                showDivider = true,
                trailing = { ChevronTrailing() },
            )
            SakuListRow(
                title = copy.licences,
                subtitle = copy.licencesSubtitle,
                icon = SakuIcons.Description,
                showDivider = true,
                trailing = { ChevronTrailing() },
            )
        }
    }
}
