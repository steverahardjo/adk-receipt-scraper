package sjrah.saku.designsystem.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import sjrah.saku.designsystem.SakuShapes
import sjrah.saku.designsystem.SakuTheme

/**
 * Input field from the sticker sheet (`input-field-text`, `input-field-icon`).
 *
 * Borderless by design: a `surfaceContainerLow` well that grows a 1dp indigo ring when focused. The
 * well is 52dp tall by default, comfortably above the 44dp touch minimum. Callers that hold a
 * secret (an API key) pass a [visualTransformation] mask and can put the reveal toggle in
 * [trailingContent].
 *
 * ```kotlin
 * SakuTextField(
 *     value = merchant,
 *     onValueChange = { merchant = it },
 *     label = "Merchant or title",
 *     placeholder = "Blue Bottle Coffee",
 *     leadingIcon = SakuIcons.Search,
 * )
 * ```
 */
@Composable
fun SakuTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    label: String? = null,
    leadingIcon: ImageVector? = null,
    trailingContent: (@Composable () -> Unit)? = null,
    prefix: String? = null,
    textStyle: TextStyle = SakuTheme.type.bodyMedium,
    singleLine: Boolean = true,
    enabled: Boolean = true,
    minHeight: Dp = 52.dp,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
) {
    val interactionSource = remember { MutableInteractionSource() }
    SakuFieldFrame(modifier = modifier, label = label) {
        SakuFieldWell(
            interactionSource = interactionSource,
            leadingIcon = leadingIcon,
            trailingContent = trailingContent,
            prefix = prefix,
            minHeight = minHeight,
            enabled = enabled,
        ) {
            if (value.isEmpty()) {
                SakuText(
                    text = placeholder,
                    style = textStyle,
                    color = SakuTheme.colors.outline,
                    maxLines = 1,
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                modifier = Modifier.fillMaxWidth(),
                enabled = enabled,
                singleLine = singleLine,
                textStyle = resolvedTextStyle(textStyle),
                cursorBrush = SolidColor(SakuTheme.colors.primary),
                visualTransformation = visualTransformation,
                keyboardOptions = keyboardOptions,
                keyboardActions = keyboardActions,
                interactionSource = interactionSource,
            )
        }
    }
}

/**
 * [SakuTextField] over a [TextFieldValue], for callers that own selection (amount masks, OCR prefill).
 */
@Composable
fun SakuTextField(
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    label: String? = null,
    leadingIcon: ImageVector? = null,
    trailingContent: (@Composable () -> Unit)? = null,
    prefix: String? = null,
    textStyle: TextStyle = SakuTheme.type.bodyMedium,
    singleLine: Boolean = true,
    enabled: Boolean = true,
    minHeight: Dp = 52.dp,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
) {
    val interactionSource = remember { MutableInteractionSource() }
    SakuFieldFrame(modifier = modifier, label = label) {
        SakuFieldWell(
            interactionSource = interactionSource,
            leadingIcon = leadingIcon,
            trailingContent = trailingContent,
            prefix = prefix,
            minHeight = minHeight,
            enabled = enabled,
        ) {
            if (value.text.isEmpty()) {
                SakuText(
                    text = placeholder,
                    style = textStyle,
                    color = SakuTheme.colors.outline,
                    maxLines = 1,
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                modifier = Modifier.fillMaxWidth(),
                enabled = enabled,
                singleLine = singleLine,
                textStyle = resolvedTextStyle(textStyle),
                cursorBrush = SolidColor(SakuTheme.colors.primary),
                visualTransformation = visualTransformation,
                keyboardOptions = keyboardOptions,
                keyboardActions = keyboardActions,
                interactionSource = interactionSource,
            )
        }
    }
}

@Composable
private fun resolvedTextStyle(style: TextStyle): TextStyle {
    val onSurface = SakuTheme.colors.onSurface
    return style.copy(color = onSurface)
}

/** Optional `label-md` caption above the well. */
@Composable
private fun SakuFieldFrame(
    modifier: Modifier,
    label: String?,
    content: @Composable () -> Unit,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(SakuTheme.spacing.sm),
    ) {
        if (label != null) {
            SakuLabel(
                text = label,
                level = LabelLevel.Medium,
                color = SakuTheme.colors.onSurfaceVariant,
            )
        }
        content()
    }
}

/** The `surfaceContainerLow` well, its focus ring and the horizontal icon/prefix/field layout. */
@Composable
private fun SakuFieldWell(
    interactionSource: MutableInteractionSource,
    leadingIcon: ImageVector?,
    trailingContent: (@Composable () -> Unit)?,
    prefix: String?,
    minHeight: Dp,
    enabled: Boolean,
    content: @Composable () -> Unit,
) {
    val colors = SakuTheme.colors
    val motion = SakuTheme.motion
    val focused by interactionSource.collectIsFocusedAsState()
    val ring by animateColorAsState(
        targetValue = if (focused) colors.primary else Color.Transparent,
        animationSpec = tween(motion.stateChangeDurationMillis, easing = motion.stateChangeEasing),
        label = "SakuTextField focus ring",
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = minHeight)
            .clip(SakuShapes.md)
            .background(if (enabled) colors.surfaceContainerLow else colors.surfaceContainer)
            .border(width = 1.dp, color = ring, shape = SakuShapes.md)
            .padding(horizontal = SakuTheme.spacing.md, vertical = SakuTheme.spacing.sm),
        horizontalArrangement = Arrangement.spacedBy(SakuTheme.spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = colors.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
            )
        }
        if (prefix != null) {
            SakuMono(text = prefix, color = colors.onSurfaceVariant, numeric = false)
        }
        Box(modifier = Modifier.weight(1f)) {
            content()
        }
        trailingContent?.invoke()
    }
}
