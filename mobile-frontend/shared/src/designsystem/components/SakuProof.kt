package sjrah.saku.designsystem.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import sjrah.saku.designsystem.SakuShapes
import sjrah.saku.designsystem.SakuTheme

/** What a proof thumbnail draws: one photo, or one page of a document. */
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

/** How wide a thumbnail is relative to its height: a receipt photo, not a square tile. */
private const val ThumbAspect = 0.78f

/**
 * One proof as a tappable thumbnail: the page itself, a kind badge, then its name and weight.
 *
 * The image is cropped to a portrait tile rather than letterboxed — a receipt is taller than it is
 * wide, and a fit-to-box rendering at 96dp would be a smudge. The full document is one tap away in
 * [SakuProofViewer], which is where legibility actually matters.
 */
@Composable
fun SakuProofThumb(
    proof: SakuProofContent,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SakuTheme.colors
    val spacing = SakuTheme.spacing

    Column(
        modifier = modifier
            .clip(SakuShapes.md)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(bottom = spacing.xs),
        verticalArrangement = Arrangement.spacedBy(spacing.sm),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(ThumbAspect)
                .clip(SakuShapes.md)
                .background(colors.surfaceContainerHighest)
                .border(1.dp, colors.outlineVariant, SakuShapes.md),
        ) {
            Image(
                painter = proof.image,
                contentDescription = proof.name,
                contentScale = ContentScale.Crop,
                alignment = Alignment.TopCenter,
                modifier = Modifier.fillMaxSize(),
            )
            KindBadge(
                label = proof.kind.label,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(spacing.xs),
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            SakuLabel(
                text = proof.name,
                level = LabelLevel.Small,
                color = colors.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            SakuMono(
                text = proof.caption,
                level = MonoLevel.Caption,
                color = colors.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}

/** The `PDF` / `PHOTO` tag printed on a thumbnail so the kind is readable before the file name. */
@Composable
private fun KindBadge(label: String, modifier: Modifier = Modifier) {
    val colors = SakuTheme.colors
    Box(
        modifier = modifier
            .clip(SakuShapes.sm)
            .background(colors.scrim.copy(alpha = 0.72f))
            .padding(horizontal = 6.dp, vertical = 2.dp),
    ) {
        SakuMono(
            text = label,
            level = MonoLevel.Caption,
            color = Color.White,
            maxLines = 1,
        )
    }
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
                        icon = sjrah.saku.designsystem.SakuIcons.Close,
                        contentDescription = "Close proof",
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
