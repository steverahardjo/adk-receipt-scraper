package sjrah.saku.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import sjrah.saku.designsystem.SakuIcons
import sjrah.saku.designsystem.SakuShapes
import sjrah.saku.designsystem.SakuTheme

/**
 * One choice in a [SakuDropdown]: what it is called, and the figure that makes picking it a decision.
 *
 * [summary] exists because a dropdown that only names its options makes the user remember two totals
 * while choosing between them — the numbers belong in the menu, next to the words.
 */
@Immutable
data class SakuDropdownOption(
    val title: String,
    val summary: String = "",
)

/**
 * A pill that opens a menu: the current choice, its summary, and a chevron.
 *
 * Deliberately not a Material exposed-dropdown — this opens a menu rather than a text field, which is
 * what the switch it drives actually is. The trigger carries the selection, so the menu's value is
 * always visible without opening it; the menu carries every option's summary, so choosing is informed.
 *
 * State lives with the caller ([selectedIndex] / [onSelect]); the open flag is local because nothing
 * outside a tap ever needs to know the menu is up.
 *
 * @param label spoken description of the control, e.g. `Holdings`; defaults to [summary]-less title.
 */
@Composable
fun SakuDropdown(
    options: List<SakuDropdownOption>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    label: String = "Choose",
) {
    val colors = SakuTheme.colors
    val spacing = SakuTheme.spacing
    var expanded by remember { mutableStateOf(false) }
    val selected = options.getOrNull(selectedIndex) ?: options.firstOrNull() ?: return

    Box(modifier = modifier) {
        Row(
            modifier = Modifier
                .clip(SakuShapes.pill)
                .background(colors.surfaceContainerHigh)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    role = Role.Button,
                ) { expanded = true }
                .semantics {
                    contentDescription = label
                    stateDescription = selected.title
                }
                .padding(
                    start = spacing.lg,
                    end = spacing.md,
                    top = spacing.sm,
                    bottom = spacing.sm,
                ),
            horizontalArrangement = Arrangement.spacedBy(spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SakuTitle(
                text = selected.title,
                level = TitleLevel.Small,
                color = colors.onSurface,
                maxLines = 1,
            )
            if (selected.summary.isNotBlank()) {
                SakuMono(
                    text = selected.summary,
                    level = MonoLevel.Small,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                )
            }
            Icon(
                imageVector = SakuIcons.ChevronDown,
                contentDescription = null,
                tint = colors.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
            )
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier
                .clip(SakuShapes.md)
                .background(colors.surfaceContainerHigh),
        ) {
            options.forEachIndexed { index, option ->
                DropdownMenuItem(
                    onClick = {
                        expanded = false
                        onSelect(index)
                    },
                    text = {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(spacing.md),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(1.dp),
                            ) {
                                SakuLabel(
                                    text = option.title,
                                    level = LabelLevel.Large,
                                    color = if (index == selectedIndex) {
                                        colors.primary
                                    } else {
                                        colors.onSurface
                                    },
                                    maxLines = 1,
                                )
                                if (option.summary.isNotBlank()) {
                                    SakuMono(
                                        text = option.summary,
                                        level = MonoLevel.Small,
                                        color = colors.onSurfaceVariant,
                                        maxLines = 1,
                                    )
                                }
                            }
                            if (index == selectedIndex) {
                                Icon(
                                    imageVector = SakuIcons.Check,
                                    contentDescription = null,
                                    tint = colors.primary,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    },
                )
            }
        }
    }
}
