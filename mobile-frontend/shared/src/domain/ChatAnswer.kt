package sjrah.saku.domain

/** The chart shapes an answer can put in the thread; the design system draws each one. */
enum class ChatChartKind(val label: String) {
    /** A trend over time — velocity, balance, return. */
    Line("Trend"),

    /** Short comparisons — per-day spend, per-month burn. */
    Bar("Bars"),

    /** Shares of a whole — where a budget went. */
    Donut("Share"),
}

/** One choice offered by [ChatBlock.Question]. */
data class ChatOption(
    val id: String,
    val label: String,
    val detail: String = "",
)

/** Where an answer's numbers came from, printed as the badge row under it. */
data class ChatSource(
    val id: String,
    val label: String,
    val detail: String = "",
    val kind: ChatSourceKind = ChatSourceKind.Pocket,
)

/** The kind of evidence a [ChatSource] is: drives the glyph and the wording around it. */
enum class ChatSourceKind(val label: String) {
    /** A pocket or fund the answer read from the user's own accounts. */
    Pocket("Pocket"),

    /** An alert the mobile daemon captured. */
    Alert("Alert"),

    /** A statement or receipt that was parsed. */
    Document("Document"),

    /** A market quote (share price, FX rate, fund NAV). */
    Quote("Quote"),

    /** Something read off the web. */
    Web("Web"),
}

/**
 * A rich block an answer carries under its prose.
 *
 * Kept as data rather than as composables so a streamed response can describe its own answer: the
 * chat maps each block to a design-system component, and a block it does not recognise is skipped
 * instead of breaking the thread.
 */
sealed interface ChatBlock {
    /** A labelled chart. [points] is plotted as given; [highlightIndex] emphasises one entry. */
    data class Chart(
        val kind: ChatChartKind,
        val title: String,
        val points: List<ChartPoint>,
        val caption: String = "",
        val highlightIndex: Int? = null,
        val id: String = title,
    ) : ChatBlock

    /**
     * A multiple-choice question. Single-select by default: the chat sends the chosen option as the
     * next user turn, which is why the options are answers rather than checkboxes in a form.
     */
    data class Question(
        val prompt: String,
        val options: List<ChatOption>,
        val id: String = prompt,
        val multiSelect: Boolean = false,
    ) : ChatBlock {
        /**
         * The selection after tapping [optionId]: one choice replaces the last, a multi-select
         * toggles, and tapping the current single choice clears it. An id this question does not
         * offer leaves the selection untouched.
         */
        fun selectionAfter(current: Set<String>, optionId: String): Set<String> {
            if (options.none { it.id == optionId }) return current
            if (!multiSelect) return if (current == setOf(optionId)) emptySet() else setOf(optionId)
            return if (optionId in current) current - optionId else current + optionId
        }
    }

    /** A file the answer offers to download. */
    data class File(
        val name: String,
        val detail: String,
        val bytes: Int,
        val kind: ChatFileKind,
        val id: String = name,
    ) : ChatBlock {
        val sizeLabel: String get() = formatFileSize(bytes)
    }
}

/** The kinds of file an answer hands back; each has its own glyph and wording. */
enum class ChatFileKind(val label: String) {
    Pdf("PDF"),
    Csv("CSV"),
    Image("Image"),
}

/** A figure inside an answer: caption above, value below. */
data class ChatFigure(
    val label: String,
    val value: String,
    val positive: Boolean = false,
)

/** A follow-up the answer offers, sent back into the thread as its own prompt. */
data class ChatAction(
    val label: String,
    val prompt: String,
    val primary: Boolean = false,
)

/**
 * One assistant answer, in the shape the planner returns it.
 *
 * The prose comes first, then the figures and blocks its body refers to, then the follow-ups — and the
 * sources last, so the badge row sits at the bottom under everything it backs. Order matters: a
 * source chip only makes sense beneath the figures it vouches for.
 */
data class ChatAnswer(
    val body: String,
    val reasoning: String? = null,
    val figures: List<ChatFigure> = emptyList(),
    val blocks: List<ChatBlock> = emptyList(),
    val sources: List<ChatSource> = emptyList(),
    val actions: List<ChatAction> = emptyList(),
) {
    /** Whether the answer carries anything the plain bubble cannot show. */
    val hasRichContent: Boolean
        get() = figures.isNotEmpty() || blocks.isNotEmpty() || sources.isNotEmpty()
}

/**
 * `524288` → `512 KB`, `1_200_000` → `1.2 MB`.
 *
 * One decimal below 10 MB, whole units above it, so a download row never wraps: file sizes are
 * metadata, not a measurement.
 */
fun formatFileSize(bytes: Int): String {
    if (bytes < 1024) return "$bytes B"
    val kb = bytes / 1024f
    if (kb < 1024f) return "${wholeOrTenth(kb)} KB"
    val mb = kb / 1024f
    return if (mb < 10f) "${wholeOrTenth(mb)} MB" else "${mb.toInt()} MB"
}

/** `512.0` → `512`, `1.2` → `1.2`. */
private fun wholeOrTenth(value: Float): String {
    val tenths = kotlin.math.round(value * 10f).toInt()
    return if (tenths % 10 == 0) "${tenths / 10}" else "${tenths / 10}.${tenths % 10}"
}
