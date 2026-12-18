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
import androidx.compose.ui.unit.dp
import sjrah.saku.designsystem.LocalSakuCurrency
import sjrah.saku.designsystem.SakuBrandIcons
import sjrah.saku.designsystem.SakuTheme
import sjrah.saku.designsystem.components.BodyLevel
import sjrah.saku.designsystem.components.LabelLevel
import sjrah.saku.designsystem.components.MonoLevel
import sjrah.saku.designsystem.components.SakuBody
import sjrah.saku.designsystem.components.SakuChatAttachment
import sjrah.saku.designsystem.components.SakuChatBubble
import sjrah.saku.designsystem.components.SakuChatSource
import sjrah.saku.designsystem.components.SakuChatSources
import sjrah.saku.designsystem.components.SakuChatComposer
import sjrah.saku.designsystem.components.SakuChatReasoning
import sjrah.saku.designsystem.components.SakuChatRole
import sjrah.saku.designsystem.components.SakuChatStat
import sjrah.saku.designsystem.components.SakuChatStatGrid
import sjrah.saku.designsystem.components.SakuChip
import sjrah.saku.designsystem.components.SakuChromeScaffold
import sjrah.saku.designsystem.components.SakuChromeScrollDriver
import sjrah.saku.designsystem.components.SakuFloatingHeader
import sjrah.saku.designsystem.components.SakuLabel
import sjrah.saku.designsystem.components.SakuMono
import sjrah.saku.designsystem.components.SakuNotificationsAction
import sjrah.saku.designsystem.components.SakuText
import sjrah.saku.designsystem.components.rememberSakuChrome
import sjrah.saku.localization.*
import sjrah.saku.domain.PortfolioSnapshot
import sjrah.saku.domain.formatMoney
import sjrah.saku.domain.samplePortfolio

/**
 * Saku AI (design: `design/screens/ai_financial_planner_chat`).
 *
 * A chat over the user's pockets and funds: a context strip ("4 sources · $42,850 · Synced"), the
 * thread, suggested prompts and the multimodal composer. Replies are canned for now — the shape of a
 * real answer (reasoning line, prose, projected figures, follow-up actions) is already the one the
 * planner will return.
 */
@Composable
fun AiPlannerScreen(
    modifier: Modifier = Modifier,
    portfolio: PortfolioSnapshot = samplePortfolio,
) {
    val colors = SakuTheme.colors
    val spacing = SakuTheme.spacing
    val strings = SakuStrings.current
    val copy = strings.planner
    val currency = LocalSakuCurrency.current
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
    val semantic = SakuTheme.semantic
    val thumbnail = remember(colors.primaryContainer, colors.primary, semantic.success) {
        receiptThumbnail(listOf(colors.primaryContainer, colors.primary, semantic.success))
    }

    val send: (String) -> Unit = { prompt ->
        val text = prompt.ifBlank { copy.receiptPrompt }
        messages += ChatMessage.User(text)
        messages += replyTo(text)
        draft = ""
        attachments.clear()
    }

    LaunchedEffect(messages.size) {
        // Item 0 is the context row, so the last message sits at index `messages.size`.
        if (messages.isNotEmpty()) listState.animateScrollToItem(messages.size)
    }

    SakuChromeScaffold(
        modifier = modifier
            .fillMaxSize()
            .background(colors.surface),
        header = {
            SakuFloatingHeader(
                title = copy.title,
                subtitle = copy.subtitle,
                modifier = Modifier.padding(horizontal = spacing.pageMargin, vertical = spacing.sm),
                chrome = chrome,
                leading = { BrandBadge() },
                actions = { SakuNotificationsAction() },
            )
        },
    ) { topInset ->
        Column(modifier = Modifier.fillMaxSize()) {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(
                    start = spacing.pageMargin,
                    end = spacing.pageMargin,
                    top = topInset + spacing.md,
                    bottom = spacing.md,
                ),
                verticalArrangement = Arrangement.spacedBy(spacing.md),
            ) {
                item(key = "context") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = spacing.xs),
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
                                text = copy.contextTemplate.fill(portfolio.assets.size, formatMoney(portfolio.netWorthCents, currency, compact = true)),
                                level = LabelLevel.Medium,
                                color = colors.onSurfaceVariant,
                            )
                        }
                        SakuMono(
                            text = copy.synced,
                            level = MonoLevel.Small,
                            color = SakuTheme.semantic.success,
                        )
                    }
                }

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
                                send(copy.sourcePromptTemplate.fill(source.label))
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
                .padding(bottom = 88.dp + spacing.sm),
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
                        detail = copy.attachJpeg,
                        thumbnail = thumbnail,
                    )
                },
                onPickFile = {
                    attachments += SakuChatAttachment.file(
                        id = nextAttachmentId++,
                        name = "q4-statement.pdf",
                        detail = copy.attachPdf,
                    )
                },
            )
        }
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
            contentDescription = SakuStrings.current.planner.sakuAiIcon,
            tint = SakuTheme.colors.primary,
            modifier = Modifier.size(size * 0.56f),
        )
    }
}

/** Placeholder thumbnail so the image candidate reads as a photo instead of an icon. */
private fun receiptThumbnail(colors: List<Color>): ImageBitmap {
    val width = 96
    val height = 96
    val bitmap = ImageBitmap(width, height)
    val brush = Brush.linearGradient(
        colors = colors,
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
