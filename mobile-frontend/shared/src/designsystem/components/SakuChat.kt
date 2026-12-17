/**
 * A conversation's two ends: the bubbles it answers in, and the composer it is answered with.
 *
 * Merged from `SakuChatBubble.kt` and `SakuChatComposer.kt`:
 * one package, one register, and the seams between them are private helpers nobody imports.
 */
package sjrah.saku.designsystem.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import sjrah.saku.designsystem.SakuIcons
import sjrah.saku.designsystem.SakuShapes
import sjrah.saku.designsystem.SakuTheme
import sjrah.saku.localization.SakuStrings
import sjrah.saku.localization.fill

/** Who a message came from. Drives alignment, container and text colour. */
enum class SakuChatRole {
    /** Right-aligned, `primaryContainer` bubble, capped at 320dp. */
    User,

    /** Full-width `surfaceContainerLow` card: reasoning, rich body, figures and follow-ups. */
    Assistant,
}

/**
 * One message in a thread.
 *
 * The content slot receives the resolved `onPrimaryContainer`/`onSurface` as the ambient content
 * colour, so plain [SakuBody]s inside inherit the right colour; richer layouts (stat grids, action
 * rows) go in the slot as [ColumnScope] children.
 *
 * @param modifier applied to the outer alignment row, not the bubble.
 */
@Composable
fun SakuChatBubble(
    role: SakuChatRole,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = SakuTheme.colors
    val spacing = SakuTheme.spacing

    val contentColor = when (role) {
        SakuChatRole.User -> colors.onPrimaryContainer
        SakuChatRole.Assistant -> colors.onSurface
    }
    val container = when (role) {
        SakuChatRole.User -> colors.primaryContainer
        SakuChatRole.Assistant -> colors.surfaceContainerLow
    }
    val padding = when (role) {
        SakuChatRole.User -> spacing.md
        SakuChatRole.Assistant -> spacing.lg
    }

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = when (role) {
            SakuChatRole.User -> Arrangement.End
            SakuChatRole.Assistant -> Arrangement.Start
        },
    ) {
        CompositionLocalProvider(LocalContentColor provides contentColor) {
            Column(
                modifier = Modifier
                    .widthIn(max = if (role == SakuChatRole.User) 320.dp else 420.dp)
                    .clip(SakuShapes.lg)
                    .background(container)
                    .padding(padding),
                verticalArrangement = Arrangement.spacedBy(spacing.md),
                content = content,
            )
        }
    }
}

/**
 * The "reasoned over …" line that opens an assistant answer: a primary glyph plus a mono caption, so
 * the numbers read as data rather than prose.
 */
@Composable
fun SakuChatReasoning(
    text: String,
    modifier: Modifier = Modifier,
    icon: ImageVector = SakuIcons.Psychology,
) {
    val colors = SakuTheme.colors
    val spacing = SakuTheme.spacing

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = colors.primary,
            modifier = Modifier.size(spacing.lg),
        )
        SakuMono(text = text, level = MonoLevel.Small, color = colors.primary, maxLines = 2)
    }
}

/** A single figure inside an assistant answer: caption above, value below. */
@Composable
fun SakuChatStat(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    valueColor: Color = Color.Unspecified,
) {
    val colors = SakuTheme.colors

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(SakuTheme.spacing.xs),
    ) {
        SakuLabel(
            text = label,
            level = LabelLevel.Medium,
            color = colors.onSurfaceVariant,
            maxLines = 1,
        )
        SakuTitle(
            text = value,
            level = TitleLevel.Medium,
            numeric = true,
            color = if (valueColor == Color.Unspecified) colors.onSurface else valueColor,
            maxLines = 1,
        )
    }
}

/** Two-column container for [SakuChatStat]s, matching the mockup's `surfaceContainer` grid. */
@Composable
fun SakuChatStatGrid(
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(SakuShapes.md)
            .background(SakuTheme.colors.surfaceContainer)
            .padding(SakuTheme.spacing.md),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(SakuTheme.spacing.md),
            content = content,
        )
    }
}

/**
 * Something staged in the composer but not sent yet — an image or a file candidate.
 *
 * The composer only renders these; picking is the platform's job. Feed [thumbnail] for images so the
 * preview shows the frame the model would receive.
 */
@Immutable
data class SakuChatAttachment(
    val id: Long,
    val name: String,
    val kind: Kind,
    val detail: String? = null,
    val thumbnail: ImageBitmap? = null,
) {
    enum class Kind { Image, File }

    companion object {
        /** An image candidate; [detail] usually carries the pixel size or file size. */
        fun image(
            id: Long,
            name: String,
            detail: String? = null,
            thumbnail: ImageBitmap? = null,
        ) = SakuChatAttachment(id, name, Kind.Image, detail, thumbnail)

        /** A file candidate; [detail] usually carries type and size ("PDF · 1.2 MB"). */
        fun file(id: Long, name: String, detail: String? = null) =
            SakuChatAttachment(id, name, Kind.File, detail, null)
    }
}

/**
 * The multimodal composer: a pill field with the assistant glyph, optional attach buttons, a send
 * button, and a strip of staged image/file candidates above the field.
 *
 * Send stays disabled until there is text or at least one attachment; press Enter (or IME send) to
 * submit. Picking is delegated to [onPickImage] / [onPickFile] so the same composer works on every
 * platform and in previews.
 */
@Composable
fun SakuChatComposer(
    value: String,
    onValueChange: (String) -> Unit,
    onSend: () -> Unit,
    modifier: Modifier = Modifier,
    attachments: List<SakuChatAttachment> = emptyList(),
    onRemoveAttachment: (SakuChatAttachment) -> Unit = {},
    onPickImage: (() -> Unit)? = null,
    onPickFile: (() -> Unit)? = null,
    placeholder: String? = null,
    leadingIcon: ImageVector? = SakuIcons.SmartToy,
    enabled: Boolean = true,
) {
    val colors = SakuTheme.colors
    val resolvedPlaceholder = placeholder ?: SakuStrings.current.app.composerPlaceholder
    val spacing = SakuTheme.spacing
    val motion = SakuTheme.motion

    val interactionSource = remember { MutableInteractionSource() }
    val focused by interactionSource.collectIsFocusedAsState()
    val borderColor by animateColorAsState(
        targetValue = if (focused) colors.primary else colors.outlineVariant,
        animationSpec = tween(motion.stateChangeDurationMillis, easing = motion.stateChangeEasing),
        label = "composer border",
    )

    val canSend = enabled && (value.isNotBlank() || attachments.isNotEmpty())
    val send = { if (canSend) onSend() }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(spacing.sm),
    ) {
        if (attachments.isNotEmpty()) {
            AttachmentStrip(
                attachments = attachments,
                onRemove = onRemoveAttachment,
            )
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clip(SakuShapes.pill)
                    .background(colors.surfaceContainerLowest)
                    .border(1.dp, borderColor, SakuShapes.pill)
                    .padding(start = spacing.md, end = spacing.xs, top = 6.dp, bottom = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (leadingIcon != null) {
                    Icon(
                        imageVector = leadingIcon,
                        contentDescription = null,
                        tint = colors.primary,
                        modifier = Modifier.size(20.dp),
                    )
                }

                Box(modifier = Modifier.weight(1f)) {
                    if (value.isEmpty()) {
                        SakuBody(
                            text = resolvedPlaceholder,
                            level = BodyLevel.Medium,
                            color = colors.outline,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    BasicTextField(
                        value = value,
                        onValueChange = onValueChange,
                        modifier = Modifier.fillMaxWidth(),
                        enabled = enabled,
                        textStyle = SakuTheme.type.bodyMedium.copy(color = colors.onSurface),
                        cursorBrush = SolidColor(colors.primary),
                        singleLine = true,
                        interactionSource = interactionSource,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(onSend = { send() }),
                    )
                }

                if (onPickImage != null) {
                    ComposerAttachButton(
                        icon = SakuIcons.Image,
                        contentDescription = SakuStrings.current.app.attachImage,
                        onClick = onPickImage,
                    )
                }
                if (onPickFile != null) {
                    ComposerAttachButton(
                        icon = SakuIcons.AttachFile,
                        contentDescription = SakuStrings.current.app.attachFile,
                        onClick = onPickFile,
                    )
                }
            }

            SendButton(enabled = canSend, onClick = send)
        }
    }
}

/** The circular send affordance; fills with primary when there is something to send. */
@Composable
private fun SendButton(
    enabled: Boolean,
    onClick: () -> Unit,
    size: Dp = 44.dp,
) {
    val colors = SakuTheme.colors

    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(if (enabled) colors.primary else colors.surfaceContainerHigh)
            .clickable(
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = SakuIcons.Send,
            contentDescription = SakuStrings.current.app.sendPrompt,
            tint = if (enabled) colors.onPrimary else colors.outline,
            modifier = Modifier.size(18.dp),
        )
    }
}

/** A quiet attach target inside the field: no container until hovered, pill ripple. */
@Composable
private fun ComposerAttachButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    size: Dp = 32.dp,
) {
    val colors = SakuTheme.colors

    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = colors.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
        )
    }
}

/**
 * Staged candidates above the field: image thumbnails as rounded tiles, files as labelled chips.
 * Both carry a remove badge so a mis-pick costs one tap.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AttachmentStrip(
    attachments: List<SakuChatAttachment>,
    onRemove: (SakuChatAttachment) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = SakuTheme.spacing

    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(spacing.sm),
        verticalArrangement = Arrangement.spacedBy(spacing.sm),
    ) {
        attachments.forEach { attachment ->
            when (attachment.kind) {
                SakuChatAttachment.Kind.Image -> ImageCandidate(attachment, onRemove)
                SakuChatAttachment.Kind.File -> FileCandidate(attachment, onRemove)
            }
        }
    }
}

@Composable
private fun ImageCandidate(
    attachment: SakuChatAttachment,
    onRemove: (SakuChatAttachment) -> Unit,
    size: Dp = 64.dp,
) {
    val colors = SakuTheme.colors

    Box(modifier = Modifier.size(size)) {
        Box(
            modifier = Modifier
                .size(size)
                .clip(SakuShapes.md)
                .background(colors.surfaceContainerHigh),
            contentAlignment = Alignment.Center,
        ) {
            if (attachment.thumbnail != null) {
                Image(
                    bitmap = attachment.thumbnail,
                    contentDescription = attachment.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(size),
                )
            } else {
                Icon(
                    imageVector = SakuIcons.Image,
                    contentDescription = attachment.name,
                    tint = colors.onSurfaceVariant,
                    modifier = Modifier.size(22.dp),
                )
            }
        }

        RemoveBadge(
            onRemove = { onRemove(attachment) },
            contentDescription = SakuStrings.current.components.removeAttachmentTemplate.fill(attachment.name),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(2.dp),
        )
    }
}

@Composable
private fun FileCandidate(
    attachment: SakuChatAttachment,
    onRemove: (SakuChatAttachment) -> Unit,
) {
    val colors = SakuTheme.colors
    val spacing = SakuTheme.spacing

    Row(
        modifier = Modifier
            .widthIn(max = 240.dp)
            .clip(SakuShapes.md)
            .background(colors.surfaceContainerHigh)
            .padding(start = spacing.xs, end = spacing.xs, top = spacing.xs, bottom = spacing.xs),
        horizontalArrangement = Arrangement.spacedBy(spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(SakuShapes.sm)
                .background(colors.surfaceContainerHighest),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = SakuIcons.Description,
                contentDescription = null,
                tint = colors.onSurfaceVariant,
                modifier = Modifier.size(16.dp),
            )
        }
        Column(
            modifier = Modifier.weight(1f, fill = false),
            verticalArrangement = Arrangement.spacedBy(0.dp),
        ) {
            SakuLabel(
                text = attachment.name,
                level = LabelLevel.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (attachment.detail != null) {
                SakuMono(
                    text = attachment.detail,
                    level = MonoLevel.Small,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                )
            }
        }
        RemoveBadge(
            onRemove = { onRemove(attachment) },
            contentDescription = SakuStrings.current.components.removeAttachmentTemplate.fill(attachment.name),
        )
    }
}

@Composable
private fun RemoveBadge(
    onRemove: () -> Unit,
    contentDescription: String,
    modifier: Modifier = Modifier,
) {
    val colors = SakuTheme.colors

    Box(
        modifier = modifier
            .size(18.dp)
            .clip(CircleShape)
            .background(colors.surfaceContainerHighest)
            .clickable(role = Role.Button, onClick = onRemove),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = SakuIcons.Close,
            contentDescription = contentDescription,
            tint = colors.onSurfaceVariant,
            modifier = Modifier.size(11.dp),
        )
    }
}
