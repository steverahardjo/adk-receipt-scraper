package sjrah.saku.feature.funds

import sjrah.saku.domain.AssetKind
import sjrah.saku.domain.Liquidity

/**
 * What another screen asks Funds to open on: a lane, and optionally the kind that started the ask.
 *
 * Home's rail taps ask for a lane; its "Where it sits" rows ask for a lane *and* a kind, which Funds
 * answers by lifting that kind's group to the top of the lane. The kind is therefore a hint with a
 * visible consequence rather than a hidden filter — the rest of the lane stays on screen, because a
 * page that silently hides half a vault is the one thing a balance sheet must never do.
 *
 * The shell owns the value and clears it once consumed, so a tab switch never reopens a lane nobody
 * asked for this time.
 */
data class FundsFilter(
    val liquidity: Liquidity,
    val kind: AssetKind? = null,
)
