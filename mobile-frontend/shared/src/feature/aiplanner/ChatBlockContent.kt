package sjrah.saku.feature.aiplanner

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import sjrah.saku.designsystem.*
import sjrah.saku.domain.*

/**
 * Draws one rich block.
 *
 * The mapping is deliberately total and local: the domain describes blocks, the design system draws
 * them, and this is the only place that knows both. A new block kind needs a branch here and nothing
 * else in the thread changes.
 */
@Composable
internal fun ChatBlockContent(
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
            data = block.points,
            caption = block.caption,
            kind = block.kind.toSakuKind(),
            highlightIndex = block.highlightIndex,
        )

        is ChatBlock.Question -> {
            val options = remember(block.options) {
                block.options.map { SakuChatOption(it.id, it.label, it.detail) }
            }
            SakuChatChoices(
                prompt = block.prompt,
                options = options,
                selected = selections[block.id].orEmpty(),
                onToggle = { optionId -> onToggleOption(block, optionId) },
                multiSelect = block.multiSelect,
                onConfirm = if (block.multiSelect) {
                    { onConfirmSelection(block) }
                } else {
                    null
                },
            )
        }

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

internal fun ChatSourceKind.toSakuKind(): SakuChatSourceKind = when (this) {
    ChatSourceKind.Pocket -> SakuChatSourceKind.Pocket
    ChatSourceKind.Alert -> SakuChatSourceKind.Alert
    ChatSourceKind.Document -> SakuChatSourceKind.Document
    ChatSourceKind.Quote -> SakuChatSourceKind.Quote
    ChatSourceKind.Web -> SakuChatSourceKind.Web
}
