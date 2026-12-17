package sjrah.saku.feature.aiplanner

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import sjrah.saku.designsystem.SakuBrandIcons
import sjrah.saku.domain.ChartPoint
import sjrah.saku.domain.ChatAction
import sjrah.saku.domain.ChatAnswer
import sjrah.saku.domain.ChatBlock
import sjrah.saku.domain.ChatChartKind
import sjrah.saku.domain.ChatFileKind
import sjrah.saku.domain.ChatFigure
import sjrah.saku.domain.ChatOption
import sjrah.saku.domain.ChatSource
import sjrah.saku.domain.ChatSourceKind

/** One entry in the thread: a user turn, or an answer in the shape the planner returns. */
internal sealed interface ChatMessage {
    val key: Long

    data class User(val text: String, override val key: Long = nextKey()) : ChatMessage

    data class Assistant(val answer: ChatAnswer, override val key: Long = nextKey()) : ChatMessage

    companion object {
        private var counter = 0L

        fun nextKey(): Long {
            counter += 1
            return counter
        }
    }
}

internal data class Prompt(
    val label: String,
    val prompt: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
)

internal val SuggestedPrompts = listOf(
    Prompt("Simulate runway", "Simulate 12-month burn rate", SakuBrandIcons.Gemini),
    Prompt("Audit wallet fees", "Audit GoPay & Bank Jago fees"),
)

/** The thread the mockup opens with, now carrying every block kind the chat can render. */
internal val SampleThread = listOf(
    ChatMessage.User("How should I split my $790 December surplus between BCA Emergency and Vanguard?"),
    ChatMessage.Assistant(
        ChatAnswer(
            reasoning = "Reasoned over 30d cashflow ($2,210)",
            body = "Route **$200** to BCA Savings to lock in a 6.5-month runway, and invest **$590** " +
                "into Vanguard S&P 500 Core (0.03% ER).",
            figures = listOf(
                ChatFigure("New runway", "6.5 mos"),
                ChatFigure("5-yr est. gain", "+$4,120", positive = true),
            ),
            blocks = listOf(
                ChatBlock.Chart(
                    kind = ChatChartKind.Line,
                    title = "Runway if you split",
                    caption = "months",
                    points = listOf(
                        ChartPoint("Jul", 5.4f),
                        ChartPoint("Aug", 5.6f),
                        ChartPoint("Sep", 5.9f),
                        ChartPoint("Oct", 6.1f),
                        ChartPoint("Nov", 6.3f),
                        ChartPoint("Dec", 6.5f),
                    ),
                    id = "runway-split",
                ),
                ChatBlock.Question(
                    prompt = "Which split should I queue?",
                    options = listOf(
                        ChatOption("safe", "$200 / $590", "6.5-month runway"),
                        ChatOption("growth", "$0 / $790", "Longest horizon, thinnest buffer"),
                        ChatOption("even", "$395 / $395", "Half buffer, half market"),
                    ),
                    id = "split-question",
                ),
                ChatBlock.File(
                    name = "december-split.csv",
                    detail = "Draft plan",
                    bytes = 14_822,
                    kind = ChatFileKind.Csv,
                    id = "split-csv",
                ),
            ),
            sources = listOf(
                ChatSource("jago", "Bank Jago", "30d cashflow", ChatSourceKind.Pocket),
                ChatSource("bca", "BCA Savings", "$12,400", ChatSourceKind.Pocket),
                ChatSource("vanguard", "Vanguard S&P 500", "0.03% ER", ChatSourceKind.Quote),
            ),
            actions = listOf(
                ChatAction("Apply split", "Execute $200 / $590 split", primary = true),
                ChatAction("Compare ETFs", "Compare Vanguard vs AI Tech ETF"),
            ),
        ),
    ),
)

/** Canned answers for the demo; the planner replaces this with a streamed response. */
internal fun replyTo(prompt: String): ChatMessage.Assistant = when {
    prompt.contains("runway", ignoreCase = true) || prompt.contains("burn", ignoreCase = true) ->
        ChatMessage.Assistant(
            ChatAnswer(
                reasoning = "Reasoned over 30d cashflow ($2,210)",
                body = "At **$2,210/mo** burn, your **$14,250** liquid pockets cover **6.4 months**. " +
                    "Trimming $60/mo in subscriptions extends runway to 6.6 months.",
                figures = listOf(
                    ChatFigure("Runway", "6.4 mos"),
                    ChatFigure("With trim", "6.6 mos", positive = true),
                ),
                blocks = listOf(
                    ChatBlock.Chart(
                        kind = ChatChartKind.Bar,
                        title = "Liquid pockets by month",
                        caption = "USD",
                        points = listOf(
                            ChartPoint("Jul", 12_900f),
                            ChartPoint("Aug", 13_400f),
                            ChartPoint("Sep", 13_100f),
                            ChartPoint("Oct", 13_800f),
                            ChartPoint("Nov", 14_000f),
                            ChartPoint("Dec", 14_250f),
                        ),
                        id = "liquid-bars",
                    ),
                    ChatBlock.File(
                        name = "runway-sim-12mo.csv",
                        detail = "12-month projection",
                        bytes = 1_258_291,
                        kind = ChatFileKind.Csv,
                        id = "runway-csv",
                    ),
                ),
                sources = listOf(
                    ChatSource("jago", "Bank Jago", "30d alerts", ChatSourceKind.Alert),
                    ChatSource("bca", "BCA Savings", "$12,400", ChatSourceKind.Pocket),
                ),
            ),
        )

    prompt.contains("come from", ignoreCase = true) || prompt.contains("source", ignoreCase = true) ->
        ChatMessage.Assistant(
            ChatAnswer(
                reasoning = "Traced the figure back to its source",
                body = "The **$4,120** projection is built from your **Vanguard** cost basis and the " +
                    "**6.5%** savings yield on BCA, over the same 5-year window. Neither figure is " +
                    "estimated: one is quoted, one is your own balance.",
                sources = listOf(
                    ChatSource("vanguard", "Vanguard", "12 Dec quote", ChatSourceKind.Quote),
                    ChatSource("bca", "BCA Savings", "$12,400", ChatSourceKind.Pocket),
                    ChatSource("tariff", "BCA tariff", "bca.co.id", ChatSourceKind.Web),
                ),
            ),
        )

    prompt.contains("receipt", ignoreCase = true) ->
        ChatMessage.Assistant(
            ChatAnswer(
                reasoning = "Read the attached receipt",
                body = "Captured **Blue Bottle Coffee · $6.75** from today's receipt and booked it " +
                    "against the **Dining** category on Bank Jago. Want me to add the tip line?",
                blocks = listOf(
                    ChatBlock.File(
                        name = "receipt-blue-bottle.pdf",
                        detail = "Filed to Dining",
                        bytes = 493_568,
                        kind = ChatFileKind.Pdf,
                        id = "receipt-pdf",
                    ),
                ),
                sources = listOf(
                    ChatSource("receipt", "Receipt", "08:15 today", ChatSourceKind.Document),
                ),
            ),
        )

    else -> ChatMessage.Assistant(
        ChatAnswer(
            reasoning = "Reasoned over 4 sources ($42,850)",
            body = "Vanguard S&P 500 Core (0.03% ER) outperforms your current cash yield by " +
                "**+4.4% net**. Scheduled split queued for review.",
            figures = listOf(
                ChatFigure("Net edge", "+4.4%", positive = true),
                ChatFigure("Fees saved", "$180/yr"),
            ),
            blocks = listOf(
                ChatBlock.Chart(
                    kind = ChatChartKind.Donut,
                    title = "Where fees go now",
                    points = listOf(
                        ChartPoint("Fund fees", 46f),
                        ChartPoint("FX spread", 28f),
                        ChartPoint("Wallet fees", 18f),
                        ChartPoint("Other", 8f),
                    ),
                    caption = "share",
                    id = "fee-donut",
                ),
            ),
            sources = listOf(
                ChatSource("gopay", "GoPay", "12 alerts", ChatSourceKind.Alert),
                ChatSource("vanguard", "Vanguard", "12 Dec quote", ChatSourceKind.Quote),
                ChatSource("bca", "BCA tariff page", "bca.co.id", ChatSourceKind.Web),
            ),
        ),
    )
}
