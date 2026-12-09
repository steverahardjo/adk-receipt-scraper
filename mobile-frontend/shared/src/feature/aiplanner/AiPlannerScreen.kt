package sjrah.saku.feature.aiplanner

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import sjrah.saku.designsystem.SakuBrandIcons
import sjrah.saku.designsystem.SakuIcons
import sjrah.saku.designsystem.SakuPalette
import sjrah.saku.designsystem.SakuShapes
import sjrah.saku.designsystem.SakuTheme
import sjrah.saku.designsystem.components.BodyLevel
import sjrah.saku.designsystem.components.LabelLevel
import sjrah.saku.designsystem.components.MonoLevel
import sjrah.saku.designsystem.components.SakuBody
import sjrah.saku.designsystem.components.SakuChatAttachment
import sjrah.saku.designsystem.components.SakuChatBubble
import sjrah.saku.designsystem.components.SakuChatChart
import sjrah.saku.designsystem.components.SakuChatChartKind
import sjrah.saku.designsystem.components.SakuChatChoices
import sjrah.saku.designsystem.components.SakuChatFile
import sjrah.saku.designsystem.components.SakuChatFileKind
import sjrah.saku.designsystem.components.SakuChatOption
import sjrah.saku.designsystem.components.SakuChatSource
import sjrah.saku.designsystem.components.SakuChatSourceKind
import sjrah.saku.designsystem.components.SakuChatSources
import sjrah.saku.designsystem.components.SakuChatComposer
import sjrah.saku.designsystem.components.SakuChatReasoning
import sjrah.saku.designsystem.components.SakuChatRole
import sjrah.saku.designsystem.components.SakuChatStat
import sjrah.saku.designsystem.components.SakuChatStatGrid
import sjrah.saku.designsystem.components.SakuChip
import sjrah.saku.designsystem.components.SakuChromeEdge
import sjrah.saku.designsystem.components.SakuChromeScrollDriver
import sjrah.saku.designsystem.components.SakuFloatingHeader
import sjrah.saku.designsystem.components.SakuHeaderAction
import sjrah.saku.designsystem.components.SakuLabel
import sjrah.saku.designsystem.components.SakuMono
import sjrah.saku.designsystem.components.SakuText
import sjrah.saku.designsystem.components.rememberSakuChrome
import sjrah.saku.designsystem.components.charts.SakuChartDatum
import sjrah.saku.designsystem.components.sakuChrome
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

/**
 * Saku AI (design: `design/screens/ai_financial_planner_chat`).
 *
 * A chat over the user's pockets and funds: a context strip ("4 sources · $42,850 · Synced"), the
 * thread, suggested prompts and the multimodal composer. Replies are canned for now — the shape of a
 * real answer (reasoning line, prose, projected figures, follow-up actions) is already the one the
 * planner will return.
 */
@Composable
fun AiPlannerScreen(modifier: Modifier = Modifier) {
    val colors = SakuTheme.colors
    val spacing = SakuTheme.spacing
    val chrome = rememberSakuChrome()

    val messages = remember { mutableStateListOf<ChatMessage>().apply { addAll(SampleThread) } }
    // Answers can ask questions; the ticks live here so a block keeps them while the thread scrolls.
    val selections = remember { mutableStateMapOf<String, Set<String>>() }
    val downloaded = remember { mutableStateListOf<String>() }
    var draft by remember { mutableStateOf("") }
    val attachments = remember { mutableStateListOf<SakuChatAttachment>() }
    var nextAttachmentId by remember { mutableStateOf(1L) }
    val listState = rememberLazyListState()
    SakuChromeScrollDriver(listState)
    val thumbnail = remember { receiptThumbnail() }

    val send: (String) -> Unit = { prompt ->
        val text = prompt.ifBlank { "Here is the receipt." }
        messages += ChatMessage.User(text)
        messages += replyTo(text)
        draft = ""
        attachments.clear()
    }

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) listState.animateScrollToItem(messages.lastIndex)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.surface),
    ) {
        SakuFloatingHeader(
            title = "Saku AI",
            subtitle = "Planner & research",
            modifier = Modifier
                .padding(horizontal = spacing.pageMargin, vertical = spacing.sm)
                .sakuChrome(chrome, SakuChromeEdge.Top),
            leading = { BrandBadge() },
            actions = {
                SakuHeaderAction(
                    icon = SakuIcons.Notifications,
                    contentDescription = "Open notifications",
                    onClick = {},
                )
            },
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.pageMargin + spacing.xs)
                .padding(top = spacing.md),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = SakuBrandIcons.Gemini,
                    contentDescription = null,
                    tint = colors.primary,
                    modifier = Modifier.size(18.dp),
                )
                SakuLabel(
                    text = "Context: 4 sources · $42,850",
                    level = LabelLevel.Medium,
                    color = colors.onSurfaceVariant,
                )
            }
            SakuMono(
                text = "Synced",
                level = MonoLevel.Small,
                color = SakuTheme.semantic.success,
            )
        }

        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(
                start = spacing.pageMargin,
                end = spacing.pageMargin,
                top = spacing.lg,
                bottom = spacing.md,
            ),
            verticalArrangement = Arrangement.spacedBy(spacing.md),
        ) {
            items(messages, key = { it.key }) { message ->
                when (message) {
                    is ChatMessage.User -> SakuChatBubble(role = SakuChatRole.User) {
                        SakuBody(text = message.text, level = BodyLevel.Medium)
                    }

                    is ChatMessage.Assistant -> SakuChatBubble(role = SakuChatRole.Assistant) {
                        val answer = message.answer
                        if (answer.reasoning != null) {
                            SakuChatReasoning(text = answer.reasoning)
                        }
                        SakuText(
                            text = annotated(answer.body),
                            style = SakuTheme.type.bodyMedium,
                            color = SakuTheme.colors.onSurface,
                        )
                        if (answer.figures.isNotEmpty()) {
                            SakuChatStatGrid {
                                answer.figures.forEach { figure ->
                                    SakuChatStat(
                                        label = figure.label,
                                        value = figure.value,
                                        valueColor = if (figure.positive) {
                                            SakuTheme.semantic.positive
                                        } else {
                                            Color.Unspecified
                                        },
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                        }
                        answer.blocks.forEach { block ->
                            ChatBlockContent(
                                block = block,
                                selections = selections,
                                onToggleOption = { question, optionId ->
                                    val current = selections[question.id].orEmpty()
                                    val next = question.selectionAfter(current, optionId)
                                    selections[question.id] = next
                                    if (!question.multiSelect) {
                                        // In a chat a single choice *is* the reply.
                                        val label = question.options
                                            .firstOrNull { it.id == optionId }
                                            ?.label
                                        if (label != null) send(label)
                                    }
                                },
                                onConfirmSelection = { question ->
                                    val labels = question.options
                                        .filter { it.id in selections[question.id].orEmpty() }
                                        .joinToString(", ") { it.label }
                                    if (labels.isNotEmpty()) send(labels)
                                },
                                downloaded = downloaded,
                                onDownload = { downloaded += it },
                            )
                        }
                        if (answer.actions.isNotEmpty()) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                answer.actions.forEach { action ->
                                    SakuChip(
                                        text = action.label,
                                        onClick = { send(action.prompt) },
                                        containerColor = if (action.primary) {
                                            colors.primaryContainer
                                        } else {
                                            colors.surfaceContainerHigh
                                        },
                                        contentColor = if (action.primary) {
                                            colors.onPrimaryContainer
                                        } else {
                                            colors.onSurface
                                        },
                                    )
                                }
                            }
                        }
                        // The badge row sits last: where the figures above came from. Tapping one
                        // asks the planner about that piece of evidence.
                        SakuChatSources(
                            sources = answer.sources.map { source ->
                                SakuChatSource(
                                    id = source.id,
                                    label = source.label,
                                    detail = source.detail,
                                    kind = source.kind.toSakuKind(),
                                )
                            },
                            onSourceClick = { source ->
                                send("Where does the ${source.label} figure come from?")
                            },
                        )
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.pageMargin)
                // Clear the floating tab bar drawn by the shell.
                .padding(bottom = 72.dp + spacing.sm),
            verticalArrangement = Arrangement.spacedBy(spacing.md),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(spacing.sm)) {
                SuggestedPrompts.forEach { prompt ->
                    SakuChip(
                        text = prompt.label,
                        onClick = { send(prompt.prompt) },
                        leadingIcon = prompt.icon,
                        containerColor = if (prompt.icon != null) {
                            colors.surfaceContainerLow
                        } else {
                            colors.surfaceContainerHigh
                        },
                        contentColor = if (prompt.icon != null) colors.primary else colors.onSurface,
                    )
                }
            }

            SakuChatComposer(
                value = draft,
                onValueChange = { draft = it },
                onSend = { send(draft) },
                attachments = attachments,
                onRemoveAttachment = { attachments.remove(it) },
                onPickImage = {
                    // Real pickers plug in here; the stage shows the candidate chip the model sees.
                    attachments += SakuChatAttachment.image(
                        id = nextAttachmentId++,
                        name = "receipt-${nextAttachmentId}.jpg",
                        detail = "JPEG · 1.2 MB",
                        thumbnail = thumbnail,
                    )
                },
                onPickFile = {
                    attachments += SakuChatAttachment.file(
                        id = nextAttachmentId++,
                        name = "q4-statement.pdf",
                        detail = "PDF · 482 KB",
                    )
                },
            )
        }
    }
}

/** The badge that opens the header: the Gemini mark in a soft circle. */
@Composable
private fun BrandBadge(size: androidx.compose.ui.unit.Dp = 36.dp) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(SakuTheme.colors.surfaceContainerLowest),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = SakuBrandIcons.Gemini,
            contentDescription = "Saku AI",
            tint = SakuTheme.colors.primary,
            modifier = Modifier.size(size * 0.56f),
        )
    }
}

/** Placeholder thumbnail so the image candidate reads as a photo instead of an icon. */
private fun receiptThumbnail(): ImageBitmap {
    val width = 96
    val height = 96
    val bitmap = ImageBitmap(width, height)
    val brush = Brush.linearGradient(
        colors = listOf(SakuPalette.Indigo, Color(0xFFBDC2FF), SakuPalette.Success),
        start = Offset.Zero,
        end = Offset(width.toFloat(), height.toFloat()),
    )
    CanvasDrawScope().draw(
        density = androidx.compose.ui.unit.Density(1f),
        layoutDirection = androidx.compose.ui.unit.LayoutDirection.Ltr,
        canvas = androidx.compose.ui.graphics.Canvas(bitmap),
        size = androidx.compose.ui.geometry.Size(width.toFloat(), height.toFloat()),
    ) {
        drawRect(brush = brush)
    }
    return bitmap
}

/** Turns `**bold**` spans into semibold runs; the mockup bolds the numbers it wants you to read. */
private fun annotated(text: String): AnnotatedString = buildAnnotatedString {
    var index = 0
    while (index < text.length) {
        val start = text.indexOf("**", index)
        if (start < 0) {
            append(text.substring(index))
            break
        }
        append(text.substring(index, start))
        val end = text.indexOf("**", start + 2)
        if (end < 0) {
            append(text.substring(start))
            break
        }
        pushStyle(SpanStyle(fontWeight = FontWeight.SemiBold))
        append(text.substring(start + 2, end))
        pop()
        index = end + 2
    }
}

/** One entry in the thread: a user turn, or an answer in the shape the planner returns. */
private sealed interface ChatMessage {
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

/**
 * Draws one rich block.
 *
 * The mapping is deliberately total and local: the domain describes blocks, the design system draws
 * them, and this is the only place that knows both. A new block kind needs a branch here and nothing
 * else in the thread changes.
 */
@Composable
private fun ChatBlockContent(
    block: ChatBlock,
    selections: Map<String, Set<String>>,
    onToggleOption: (ChatBlock.Question, String) -> Unit,
    onConfirmSelection: (ChatBlock.Question) -> Unit,
    downloaded: List<String>,
    onDownload: (String) -> Unit,
) {
    when (block) {
        is ChatBlock.Chart -> SakuChatChart(
            title = block.title,
            data = block.points.map { SakuChartDatum(it.label, it.value) },
            caption = block.caption,
            kind = block.kind.toSakuKind(),
            highlightIndex = block.highlightIndex,
        )

        is ChatBlock.Question -> SakuChatChoices(
            prompt = block.prompt,
            options = block.options.map { SakuChatOption(it.id, it.label, it.detail) },
            selected = selections[block.id].orEmpty(),
            onToggle = { optionId -> onToggleOption(block, optionId) },
            multiSelect = block.multiSelect,
            onConfirm = if (block.multiSelect) {
                { onConfirmSelection(block) }
            } else {
                null
            },
        )

        is ChatBlock.File -> SakuChatFile(
            name = block.name,
            detail = block.detail,
            sizeLabel = block.sizeLabel,
            kind = block.kind.toSakuKind(),
            downloaded = block.id in downloaded,
            onDownload = { onDownload(block.id) },
        )
    }
}

private fun ChatChartKind.toSakuKind(): SakuChatChartKind = when (this) {
    ChatChartKind.Line -> SakuChatChartKind.Line
    ChatChartKind.Bar -> SakuChatChartKind.Bar
    ChatChartKind.Donut -> SakuChatChartKind.Donut
}

private fun ChatFileKind.toSakuKind(): SakuChatFileKind = when (this) {
    ChatFileKind.Pdf -> SakuChatFileKind.Pdf
    ChatFileKind.Csv -> SakuChatFileKind.Csv
    ChatFileKind.Image -> SakuChatFileKind.Image
}

private fun ChatSourceKind.toSakuKind(): SakuChatSourceKind = when (this) {
    ChatSourceKind.Pocket -> SakuChatSourceKind.Pocket
    ChatSourceKind.Alert -> SakuChatSourceKind.Alert
    ChatSourceKind.Document -> SakuChatSourceKind.Document
    ChatSourceKind.Quote -> SakuChatSourceKind.Quote
    ChatSourceKind.Web -> SakuChatSourceKind.Web
}

private data class Prompt(
    val label: String,
    val prompt: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
)

private val SuggestedPrompts = listOf(
    Prompt("Simulate runway", "Simulate 12-month burn rate", SakuBrandIcons.Gemini),
    Prompt("Audit wallet fees", "Audit GoPay & Bank Jago fees"),
)

/** The thread the mockup opens with, now carrying every block kind the chat can render. */
private val SampleThread = listOf(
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
private fun replyTo(prompt: String): ChatMessage.Assistant = when {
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
