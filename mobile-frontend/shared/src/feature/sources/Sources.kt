package sjrah.saku.feature.sources

import sjrah.saku.designsystem.components.SakuCardFace
import sjrah.saku.designsystem.components.SakuCardFaces
import sjrah.saku.designsystem.components.SakuCardNetwork
import sjrah.saku.domain.Asset
import sjrah.saku.domain.AssetKind
import sjrah.saku.domain.Liquidity
import sjrah.saku.domain.PortfolioSnapshot
import sjrah.saku.domain.formatUsd
import kotlin.math.roundToInt

/**
 * The Sources & pockets deck, built from the portfolio instead of beside it.
 *
 * There used to be two fixtures: a list of `SakuSource` cards and a set of numbers on the Funds page,
 * which is how a deck ends up disagreeing with the lane under it. The cards now come from
 * [PortfolioSnapshot] — the same holdings the vault rows print — and only the parts a portfolio has no
 * business modelling (the printed plastic: product line, expiry, network, face) come from the table
 * below.
 */
fun PortfolioSnapshot.liquidSources(): List<SakuSource> = assets
    .filter { it.kind.liquidity == Liquidity.Liquid }
    .filterNot { it.isOwed }
    .map { asset -> source(asset) }

/** One holding as a deck card. */
private fun PortfolioSnapshot.source(asset: Asset): SakuSource {
    val spec = cardSpecs[asset.id] ?: fallbackSpec(asset)
    val share = share(asset.kind)
    val subtotal = totalOf(asset.kind)
    return SakuSource(
        brand = asset.name,
        initials = asset.name.initials(),
        card = SakuCardVisual(
            product = spec.product,
            number = if (asset.mask.isBlank()) {
                spec.product.uppercase()
            } else {
                "•••• •••• •••• ${asset.mask.takeLast(4)}"
            },
            expiry = spec.expiry,
            network = spec.network,
            face = spec.face,
            badge = asset.kind.label,
        ),
        type = asset.kind.label,
        account = listOf(asset.institution, asset.mask).filter { it.isNotBlank() }.joinToString(" · "),
        amount = asset.amountLabel,
        status = asset.deltaLabel,
        statusIsPositive = asset.deltaPositive,
        barLabel = "Share of holdings",
        barValue = "${(share * 100).roundToInt()}%",
        barFraction = share,
        barCaption = "${asset.kind.label} · ${formatUsd(subtotal, compact = true)} of " +
            "${formatUsd(netWorthCents, compact = true)}",
        stats = listOf(
            SourceStat("Value", asset.amountLabel),
            SourceStat("Kind", asset.kind.label),
            SourceStat("Share", "${(share * 100).roundToInt()}%"),
            SourceStat("30d", asset.deltaLabel.ifBlank { "—" }),
        ),
    )
}

/** The plastic a holding is printed on, for the accounts the fixture knows by name. */
private data class CardSpec(
    val product: String,
    val expiry: String,
    val network: SakuCardNetwork?,
    val face: SakuCardFace,
)

private val cardSpecs = mapOf(
    "jago" to CardSpec("Everyday debit", "09/29", SakuCardNetwork.Visa, SakuCardFaces.Jago),
    "bca" to CardSpec("Runway savings", "03/30", SakuCardNetwork.Mastercard, SakuCardFaces.Bca),
    "gopay" to CardSpec("GoPay wallet", "12/28", SakuCardNetwork.Gpn, SakuCardFaces.GoPay),
    "visa" to CardSpec("Platinum credit", "01/30", SakuCardNetwork.Visa, SakuCardFaces.Graphite),
)

/** A holding the fixture has no plastic for: a graphite plate, no network, its kind as the product. */
private fun fallbackSpec(asset: Asset): CardSpec = CardSpec(
    product = asset.kind.detail(),
    expiry = "",
    network = null,
    face = SakuCardFaces.Graphite,
)

/** `Bank Jago` → `BJ`; the badge on the deck card and in the pocket detail. */
private fun String.initials(): String = split(" ", "·", "-")
    .mapNotNull { word -> word.firstOrNull()?.takeIf { it.isLetter() } }
    .take(2)
    .joinToString("")
    .uppercase()

/** What the product line says when nothing better is known: the kind, spelled out. */
private fun AssetKind.detail(): String = when (this) {
    AssetKind.Debit -> "Everyday account"
    AssetKind.Credit -> "Credit card"
    AssetKind.EWallet -> "E-wallet"
    AssetKind.Property -> "Property"
    AssetKind.Vehicle -> "Vehicle"
    AssetKind.Metal -> "Precious metal"
    AssetKind.Equity -> "Equities"
    AssetKind.Fund -> "Index fund"
}
