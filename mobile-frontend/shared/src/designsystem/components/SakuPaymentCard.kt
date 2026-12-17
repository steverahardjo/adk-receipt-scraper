package sjrah.saku.designsystem.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import sjrah.saku.designsystem.SakuIcons
import sjrah.saku.designsystem.SakuShapes
import sjrah.saku.designsystem.SakuTheme
import sjrah.saku.localization.SakuStrings

/** ISO/IEC 7810 ID-1 — a payment card is 85.6 × 53.98mm. */
private const val CardAspectRatio = 1.586f

/**
 * The artwork a physical card is printed with: the face gradient, the lit edge that shows around it,
 * and the two inks that sit on the face.
 *
 * These are brand prints, not theme tokens — a card keeps its colour in both themes, the way the
 * plastic in your wallet does — so they live here rather than in [sjrah.saku.designsystem.SakuPalette].
 */
@Immutable
data class SakuCardFace(
    val top: Color,
    val bottom: Color,
    /** Edge colour for the border highlight and the chip; reads on both obsidian and porcelain. */
    val edge: Color,
    val ink: Color = Color(0xFFF7F5FF),
    val mutedInk: Color = Color(0xB8F7F5FF),
)

/** The networks whose mark a card face prints in its bottom-right corner. */
enum class SakuCardNetwork { Visa, Mastercard, Gpn }

/** Ready-made faces for the accounts the app shows until real cards are issued. */
object SakuCardFaces {
    /** Bank Jago's indigo debit. */
    val Jago = SakuCardFace(
        top = Color(0xFF1C2559),
        bottom = Color(0xFF3E4BC6),
        edge = Color(0xFF9AA6FF),
    )

    /** BCA's deep blue savings. */
    val Bca = SakuCardFace(
        top = Color(0xFF002A55),
        bottom = Color(0xFF0B5FA5),
        edge = Color(0xFF74C0FF),
    )

    /** GoPay's teal e-wallet. */
    val GoPay = SakuCardFace(
        top = Color(0xFF00413D),
        bottom = Color(0xFF0B8F79),
        edge = Color(0xFF5FE3C4),
    )

    /** Graphite plate for credit and managed-account cards. */
    val Graphite = SakuCardFace(
        top = Color(0xFF16171E),
        bottom = Color(0xFF33343D),
        edge = Color(0xFFD8BC7F),
    )
}

/**
 * A card drawn the way the plastic looks: issuer and product top-left, chip and contactless in the
 * middle, masked number and holder/expiry along the bottom, network mark bottom-right.
 *
 * Pass `network = null` for accounts that are not payment cards (brokerage, savings plates): the chip
 * and expiry are replaced by a performance mark and the number line carries the account reference.
 *
 * The card is 1.586:1 at whatever width it is given, so it stays card-shaped in a list, a deck or an
 * overlay.
 */
@Composable
fun SakuPaymentCard(
    issuer: String,
    product: String,
    number: String,
    holder: String,
    expiry: String,
    face: SakuCardFace,
    modifier: Modifier = Modifier,
    network: SakuCardNetwork? = null,
    badge: String? = null,
) {
    val type = SakuTheme.type

    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(CardAspectRatio)
            .clip(SakuShapes.md)
            .background(Brush.linearGradient(listOf(face.top, face.bottom)))
            // Gloss: a light sweep from the top-left, a shadow pooling bottom-right.
            .drawBehind {
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.13f),
                            Color.Transparent,
                            Color.Black.copy(alpha = 0.12f),
                        ),
                        start = Offset.Zero,
                        end = Offset(size.width, size.height),
                    ),
                )
            }
            .border(
                width = 1.5.dp,
                brush = Brush.linearGradient(
                    listOf(face.edge, face.edge.copy(alpha = 0.12f), face.edge.copy(alpha = 0.6f)),
                ),
                shape = SakuShapes.md,
            ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.Top) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    SakuText(
                        text = issuer,
                        style = type.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = face.ink,
                        maxLines = 1,
                    )
                    SakuText(
                        text = product.uppercase(),
                        style = type.labelSmall.copy(letterSpacing = 1.1.sp),
                        color = face.mutedInk,
                        maxLines = 1,
                    )
                }
                if (badge != null) {
                    Box(
                        modifier = Modifier
                            .clip(SakuShapes.pill)
                            .border(1.dp, face.mutedInk.copy(alpha = 0.45f), SakuShapes.pill)
                            .padding(horizontal = 8.dp, vertical = 3.dp),
                    ) {
                        SakuText(
                            text = badge.uppercase(),
                            style = type.labelSmall.copy(letterSpacing = 0.8.sp),
                            color = face.ink,
                            maxLines = 1,
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (network != null) {
                    ChipGraphic(modifier = Modifier.size(width = 38.dp, height = 28.dp))
                    ContactlessGlyph(
                        tint = face.mutedInk,
                        modifier = Modifier.size(width = 18.dp, height = 20.dp),
                    )
                } else {
                    Icon(
                        imageVector = SakuIcons.TrendingUp,
                        contentDescription = null,
                        tint = face.edge,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                val strings = SakuStrings.current.components
                SakuText(
                    text = number,
                    style = type.monoMedium.copy(
                        fontSize = 16.sp,
                        letterSpacing = 1.6.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                    color = face.ink,
                    maxLines = 1,
                )
                Row(verticalAlignment = Alignment.Bottom) {
                    FaceField(
                        label = strings.cardHolder,
                        value = holder,
                        face = face,
                        modifier = Modifier.weight(1f),
                    )
                    if (network != null) {
                        Spacer(Modifier.width(12.dp))
                        FaceField(label = strings.validThru, value = expiry, face = face)
                    }
                    Spacer(Modifier.weight(0.6f))
                    NetworkMark(network = network, face = face)
                }
            }
        }
    }
}

/** One embossed pair: a tracked micro-label over its value. */
@Composable
private fun FaceField(
    label: String,
    value: String,
    face: SakuCardFace,
    modifier: Modifier = Modifier,
) {
    val type = SakuTheme.type
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(1.dp)) {
        SakuText(
            text = label,
            style = type.labelSmall.copy(fontSize = 9.sp, letterSpacing = 1.sp),
            color = face.mutedInk,
            maxLines = 1,
        )
        SakuText(
            text = value,
            style = type.labelMedium.copy(fontWeight = FontWeight.Medium),
            color = face.ink,
            maxLines = 1,
        )
    }
}

/** Bottom-right network mark: a wordmark for Visa/GPN, two rings for Mastercard. */
@Composable
private fun NetworkMark(network: SakuCardNetwork?, face: SakuCardFace) {
    val type = SakuTheme.type
    when (network) {
        SakuCardNetwork.Visa -> SakuText(
            text = "VISA",
            style = type.headlineSmall.copy(
                fontStyle = FontStyle.Italic,
                fontWeight = FontWeight.Black,
                fontSize = 17.sp,
                letterSpacing = 0.5.sp,
            ),
            color = face.ink,
            maxLines = 1,
        )

        SakuCardNetwork.Mastercard -> Canvas(modifier = Modifier.size(width = 30.dp, height = 19.dp)) {
            val r = size.height / 2f
            val centerY = size.height / 2f
            drawCircle(color = Color(0xFFEB001B), radius = r, center = Offset(r + 0.5f, centerY))
            drawCircle(
                color = Color(0xFFF79E1B).copy(alpha = 0.92f),
                radius = r,
                center = Offset(size.width - r - 0.5f, centerY),
            )
            // The lens where the two rings overlap.
            drawCircle(
                color = Color(0xFFFF5F00).copy(alpha = 0.85f),
                radius = r * 0.42f,
                center = Offset(size.width / 2f, centerY),
            )
        }

        SakuCardNetwork.Gpn -> SakuText(
            text = "GPN",
            style = type.titleMedium.copy(fontWeight = FontWeight.Black, letterSpacing = 0.6.sp),
            color = face.ink,
            maxLines = 1,
        )

        null -> Unit
    }
}

/** The gold EMV chip: brushed gradient, segment rules, and the contact plate. */
@Composable
private fun ChipGraphic(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val rule = Color(0xFF6B5527).copy(alpha = 0.55f)
        val hairline = 1.dp.toPx()

        drawRoundRect(
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFFE9D39B), Color(0xFFC0A058), Color(0xFF9C7B33)),
                start = Offset.Zero,
                end = Offset(w, h),
            ),
            cornerRadius = CornerRadius(6.dp.toPx()),
            size = Size(w, h),
        )
        listOf(0.34f, 0.66f).forEach { fraction ->
            drawLine(rule, Offset(0f, h * fraction), Offset(w, h * fraction), hairline)
        }
        drawLine(rule, Offset(w * 0.5f, 0f), Offset(w * 0.5f, h), hairline)
        drawRoundRect(
            color = rule,
            topLeft = Offset(w * 0.24f, h * 0.2f),
            size = Size(w * 0.52f, h * 0.6f),
            cornerRadius = CornerRadius(4.dp.toPx()),
            style = Stroke(hairline),
        )
    }
}

/** Three arcs, opening right — the contactless mark. */
@Composable
private fun ContactlessGlyph(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val stroke = 1.5.dp.toPx()
        val pivot = Offset(1.5.dp.toPx(), size.height / 2f)
        listOf(0.34f, 0.62f, 0.92f).forEach { fraction ->
            val radius = size.width * fraction
            drawArc(
                color = tint,
                startAngle = -52f,
                sweepAngle = 104f,
                useCenter = false,
                topLeft = Offset(pivot.x - radius, pivot.y - radius),
                size = Size(radius * 2, radius * 2),
                style = Stroke(width = stroke, cap = StrokeCap.Round),
            )
        }
    }
}
