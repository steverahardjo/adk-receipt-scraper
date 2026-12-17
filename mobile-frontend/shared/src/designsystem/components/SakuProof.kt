package sjrah.saku.designsystem.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import sjrah.saku.designsystem.SakuIcons
import sjrah.saku.designsystem.SakuTheme
import sjrah.saku.localization.SakuStrings

/** What a proof row draws: one photo, or one page of a document. */
enum class SakuProofKind(val label: String) {
    Image("PHOTO"),
    Pdf("PDF"),
}

/**
 * One attachment, described by the caller and drawn by the proof components.
 *
 * [image] is resolved at the call site (`painterResource`) so the design system stays free of both
 * file handling and the domain: it only knows what a proof looks like, never where one comes from.
 */
@Immutable
data class SakuProofContent(
    val name: String,
    val caption: String,
    val kind: SakuProofKind,
    val image: Painter,
    /** `Page 1 of 1` for a document; null for a photo, which has none. */
    val pageLabel: String? = null,
)

/**
 * The viewer draws on its own surface, not the theme's.
 *
 * `inverseOnSurface` is light in the light scheme and dark in the dark one, which is exactly backwards
 * for a scrim that is always near-black: the dark theme's captions would print dark grey on black.
 */
private val ViewerInk = Color.White

private val ViewerInkMuted = Color.White.copy(alpha = 0.72f)

/**
 * One proof as a row you can tap: what the file is, what it weighs, and the kind it is filed as.
 *
 * A proof is opened, never previewed. A receipt rendered at a third of the sheet's width is a smudge
 * you can only guess at, and a tall thumbnail is what pushed the sheet past the bottom of the host —
 * so the sheet lists the paper by name and the tap opens [SakuProofViewer], which is the one place
 * the document is actually readable.
 */
@Composable
fun SakuProofRow(
    proof: SakuProofContent,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    showDivider: Boolean = false,
) {
    val colors = SakuTheme.colors
    val strings = SakuStrings.current.components

    SakuListRow(
        title = proof.name,
        subtitle = proof.caption,
        icon = when (proof.kind) {
            SakuProofKind.Image -> SakuIcons.Image
            SakuProofKind.Pdf -> SakuIcons.Description
        },
        modifier = modifier,
        showDivider = showDivider,
        onClick = onClick,
        trailing = {
            SakuMono(
                text = proof.pageLabel ?: when (proof.kind) {
                    SakuProofKind.Image -> strings.photoKind.uppercase()
                    SakuProofKind.Pdf -> strings.pdfKind.uppercase()
                },
                level = MonoLevel.Caption,
                color = colors.onSurfaceVariant,
                maxLines = 1,
            )
        },
    )
}

/**
 * The whole proof, full bleed, over a scrim.
 *
 * A viewer rather than a page: it is dismissed by the close button, a tap outside the document, or
 * back, and it never edits anything. The document is fit-to-screen — a receipt is read by panning a
 * photograph, not by re-flowing its text — with its name, weight and page count kept in mono above
 * and below so the reader always knows what is on screen.
 */
@Composable
fun SakuProofViewer(
    proof: SakuProofContent,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SakuTheme.colors
    val spacing = SakuTheme.spacing

    Popup(
        onDismissRequest = onDismiss,
        properties = PopupProperties(focusable = true, dismissOnClickOutside = true, dismissOnBackPress = true),
    ) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(colors.scrim.copy(alpha = 0.96f))
                .clickable(
                    interactionSource = null,
                    indication = null,
                    onClick = onDismiss,
                ),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(spacing.lg),
                verticalArrangement = Arrangement.spacedBy(spacing.md),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(spacing.md),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        SakuTitle(
                            text = proof.name,
                            level = TitleLevel.Small,
                            color = ViewerInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        SakuMono(
                            text = proof.caption,
                            level = MonoLevel.Caption,
                            color = ViewerInkMuted,
                            maxLines = 1,
                        )
                    }
                    SakuIconButton(
                        icon = SakuIcons.Close,
                        contentDescription = SakuStrings.current.components.closeProof,
                        onClick = onDismiss,
                        containerColor = Color.White.copy(alpha = 0.12f),
                        contentColor = ViewerInk,
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center,
                ) {
                    Image(
                        painter = proof.image,
                        contentDescription = proof.name,
                        contentScale = ContentScale.Fit,
                        // The tap belongs to the scrim: swallowing it here keeps a reader who taps the
                        // document itself from dismissing the thing they are reading.
                        modifier = Modifier
                            .fillMaxSize()
                            .clickable(
                                interactionSource = null,
                                indication = null,
                                onClick = {},
                            ),
                    )
                }

                proof.pageLabel?.let { label ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        SakuMono(
                            text = label,
                            level = MonoLevel.Caption,
                            color = ViewerInkMuted,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}
