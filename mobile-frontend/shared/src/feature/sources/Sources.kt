package sjrah.saku.feature.sources

import sjrah.saku.designsystem.components.SakuCardFace
import sjrah.saku.designsystem.components.SakuCardFaces
import sjrah.saku.designsystem.components.SakuCardNetwork
import sjrah.saku.domain.Asset
import sjrah.saku.domain.AssetKind
import sjrah.saku.domain.Liquidity
import sjrah.saku.domain.PortfolioSnapshot
import sjrah.saku.domain.SakuCurrency
import sjrah.saku.domain.formatMoney
import sjrah.saku.localization.SakuStrings
import sjrah.saku.localization.assetKind
import sjrah.saku.localization.fill
import sjrah.saku.localization.SourcesStrings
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
fun PortfolioSnapshot.liquidSources(strings: SakuStrings, currency: SakuCurrency): List<SakuSource> = assets
    .filter { it.kind.liquidity == Liquidity.Liquid }
    .filterNot { it.isOwed }
    .map { asset -> source(asset, strings, currency) }

/** One holding as a deck card. */
private fun PortfolioSnapshot.source(
    asset: Asset,
    strings: SakuStrings,
    currency: SakuCurrency,
): SakuSource {
    val copy = strings.sources
    val labels = strings.labels
    val spec = cardSpec(asset, copy) ?: fallbackSpec(asset, copy)
    val share = share(asset.kind)
    val subtotal = totalOf(asset.kind)
    val kindLabel = labels.assetKind(asset.kind)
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
            badge = kindLabel,
        ),
        type = kindLabel,
        account = asset.metaLabel,
        amount = asset.amountLabel(currency),
        status = asset.deltaLabel,
        statusIsPositive = asset.deltaPositive,
        barLabel = copy.shareOfHoldings,
        barValue = "${(share * 100).roundToInt()}%",
        barFraction = share,
        barCaption = copy.barCaptionTemplate.fill(
            kindLabel,
            formatMoney(subtotal, currency, compact = true),
            formatMoney(netWorthCents, currency, compact = true),
        ),
        stats = listOf(
            SourceStat(copy.value, asset.amountLabel(currency)),
            SourceStat(copy.kind, kindLabel),
            SourceStat(copy.share, "${(share * 100).roundToInt()}%"),
            SourceStat(copy.thirtyDay, asset.deltaLabel.ifBlank { "—" }),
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

private fun cardSpec(asset: Asset, copy: SourcesStrings): CardSpec? = when (asset.id) {
    "jago" -> CardSpec(copy.cardJago, "09/29", SakuCardNetwork.Visa, SakuCardFaces.Jago)
    "bca" -> CardSpec(copy.cardBca, "03/30", SakuCardNetwork.Mastercard, SakuCardFaces.Bca)
    "gopay" -> CardSpec(copy.cardGopay, "12/28", SakuCardNetwork.Gpn, SakuCardFaces.GoPay)
    "visa" -> CardSpec(copy.cardVisa, "01/30", SakuCardNetwork.Visa, SakuCardFaces.Graphite)
    else -> null
}

/** A holding the fixture has no plastic for: a graphite plate, no network, its kind as the product. */
private fun fallbackSpec(asset: Asset, copy: SourcesStrings): CardSpec = CardSpec(
    product = asset.kind.detail(copy),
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
private fun AssetKind.detail(copy: SourcesStrings): String = when (this) {
    AssetKind.Debit -> copy.detailDebit
    AssetKind.Credit -> copy.detailCredit
    AssetKind.EWallet -> copy.detailEWallet
    AssetKind.Property -> copy.detailProperty
    AssetKind.Vehicle -> copy.detailVehicle
    AssetKind.Metal -> copy.detailMetal
    AssetKind.Equity -> copy.detailEquity
    AssetKind.Fund -> copy.detailFund
}
