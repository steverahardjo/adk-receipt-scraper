package sjrah.saku.feature.addrecord

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.material3.Icon
import sjrah.saku.designsystem.SakuIcons
import sjrah.saku.designsystem.SakuShapes
import sjrah.saku.designsystem.SakuTheme
import sjrah.saku.designsystem.components.BodyLevel
import sjrah.saku.designsystem.components.LabelLevel
import sjrah.saku.designsystem.components.MonoLevel
import sjrah.saku.designsystem.components.SakuBody
import sjrah.saku.designsystem.components.SakuButton
import sjrah.saku.designsystem.components.SakuChip
import sjrah.saku.designsystem.components.SakuChipVariant
import sjrah.saku.designsystem.components.SakuFloatingHeader
import sjrah.saku.designsystem.components.SakuHeaderAction
import sjrah.saku.designsystem.components.SakuLabel
import sjrah.saku.designsystem.components.SakuMono
import sjrah.saku.designsystem.components.SakuSegment
import sjrah.saku.designsystem.components.SakuSegmentedControl
import sjrah.saku.designsystem.components.SakuTitle
import sjrah.saku.designsystem.components.TitleLevel
import sjrah.saku.designsystem.components.SakuTextField
import sjrah.saku.designsystem.components.SakuText

/**
 * Add record (design: `design/screens/add_record_ocr_manual`).
 *
 * A floating task-flow header over a manual entry form: record type, a hero amount field, merchant,
 * source account, category and the primary save action. The header's scan action and the segmented
 * control switch to the OCR panel, which can push a parsed receipt into the form. Capture itself is
 * still a visual panel; the form state is local and ready for the domain layer.
 */
@Composable
fun AddRecordScreen(
    onBack: () -> Unit,
    onSave: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SakuTheme.colors
    val spacing = SakuTheme.spacing

    var mode by remember { mutableStateOf(EntryMode.Manual) }
    var recordType by remember { mutableStateOf(RecordTypes.first()) }
    var amount by remember { mutableStateOf("48.50") }
    var merchant by remember { mutableStateOf("") }
    var source by remember { mutableStateOf(SourceAccounts.first()) }
    var category by remember { mutableStateOf(Categories.first()) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.surface),
    ) {
        SakuFloatingHeader(
            title = "Add record",
            subtitle = "OCR scan or manual",
            onBack = onBack,
            modifier = Modifier.padding(horizontal = spacing.pageMargin, vertical = spacing.sm),
            actions = {
                SakuHeaderAction(
                    icon = SakuIcons.DocumentScanner,
                    contentDescription = "Quick scan receipt",
                    onClick = { mode = EntryMode.Ocr },
                    highlighted = true,
                )
            },
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = spacing.pageMargin)
                .padding(top = spacing.lg, bottom = spacing.xl),
            verticalArrangement = Arrangement.spacedBy(spacing.section),
        ) {
            SakuSegmentedControl(
                segments = EntryModes,
                selectedIndex = mode.ordinal,
                onSelect = { mode = EntryMode.entries[it] },
            )

            when (mode) {
                EntryMode.Manual -> {
                    Row(horizontalArrangement = Arrangement.spacedBy(spacing.sm)) {
                        RecordTypes.forEach { type ->
                            SakuChip(
                                text = type,
                                variant = SakuChipVariant.Filter,
                                selected = recordType == type,
                                onClick = { recordType = type },
                            )
                        }
                    }

                    AmountCard(
                        amount = amount,
                        onAmountChange = { amount = sanitizeAmount(it) },
                    )

                    SakuTextField(
                        value = merchant,
                        onValueChange = { merchant = it },
                        label = "Merchant or title",
                        placeholder = "e.g. Whole Foods Market",
                    )

                    SourcePicker(
                        selected = source,
                        onSelect = { source = it },
                    )

                    CategoryPicker(
                        selected = category,
                        onSelect = { category = it },
                    )

                    SakuButton(
                        text = "Save record",
                        onClick = onSave,
                        icon = SakuIcons.Check,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = spacing.sm),
                    )
                }

                EntryMode.Ocr -> OcrPanel(
                    onUseData = {
                        amount = "6.75"
                        merchant = "Blue Bottle Coffee"
                        mode = EntryMode.Manual
                    },
                )
            }
        }
    }
}

private val RecordTypes = listOf("Expense", "Income", "Transfer")

private val SourceAccounts = listOf(
    SourceAccount("Bank Jago", "4821"),
    SourceAccount("GoPay", "9104"),
    SourceAccount("BCA Savings", "7732"),
    SourceAccount("Vanguard", "3019"),
)

private val Categories = listOf("Dining", "Groceries", "Transport", "Subscriptions")

/** A wallet or bank account a record can be booked against. */
private data class SourceAccount(val name: String, val last4: String)

/** Manual typing vs receipt scanning. */
private enum class EntryMode { Manual, Ocr }

private val EntryModes = listOf(
    SakuSegment(label = "Type manually", icon = SakuIcons.Edit),
    SakuSegment(label = "Scan OCR", icon = SakuIcons.DocumentScanner),
)

/**
 * The scan panel: a capture dropzone and a sample parse. "Use data" pushes the parsed merchant and
 * amount into the manual form, the way the OCR result would land.
 */
@Composable
private fun OcrPanel(
    onUseData: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SakuTheme.colors
    val spacing = SakuTheme.spacing

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(SakuShapes.lg)
            .background(colors.surfaceContainerLow)
            .padding(spacing.lg),
        verticalArrangement = Arrangement.spacedBy(spacing.md),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(SakuShapes.md)
                .background(colors.surfaceContainerLowest)
                .padding(horizontal = spacing.md, vertical = spacing.xl),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(spacing.sm),
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(colors.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = SakuIcons.PhotoCamera,
                    contentDescription = null,
                    tint = colors.onPrimaryContainer,
                    modifier = Modifier.size(26.dp),
                )
            }
            SakuTitle(text = "Scan receipt or invoice", level = TitleLevel.Medium)
            SakuBody(
                text = "Extracts merchant, amount, date and category automatically.",
                level = BodyLevel.Medium,
                color = colors.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(SakuShapes.md)
                .background(colors.surfaceContainer)
                .padding(spacing.md),
            horizontalArrangement = Arrangement.spacedBy(spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                SakuMono(
                    text = "OCR ready · 98% match",
                    level = MonoLevel.Small,
                    color = SakuTheme.semantic.success,
                )
                SakuBody(
                    text = "Blue Bottle Coffee · $6.75",
                    level = BodyLevel.Medium,
                    maxLines = 1,
                )
            }
            SakuChip(
                text = "Use data",
                onClick = onUseData,
                containerColor = colors.primaryContainer,
                contentColor = colors.onPrimaryContainer,
            )
        }
    }
}

/**
 * The amount hero: a `surfaceContainerLow` card holding a small label and the figure set in
 * `display-lg-mobile` with tabular numerals, prefixed by a muted currency mark.
 */
@Composable
private fun AmountCard(
    amount: String,
    onAmountChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    currency: String = "USD",
    symbol: String = "$",
) {
    val colors = SakuTheme.colors
    val spacing = SakuTheme.spacing
    val figureStyle = SakuTheme.type.displayLargeMobile.copy(
        color = colors.onSurface,
        fontFeatureSettings = "tnum",
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(SakuShapes.lg)
            .background(colors.surfaceContainerLow)
            .padding(spacing.lg),
        verticalArrangement = Arrangement.spacedBy(spacing.xs),
    ) {
        SakuLabel(
            text = "Amount ($currency)",
            level = LabelLevel.Medium,
            color = colors.onSurfaceVariant,
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(spacing.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SakuText(
                text = symbol,
                style = SakuTheme.type.headlineLarge,
                color = colors.onSurfaceVariant,
            )
            BasicTextField(
                value = amount,
                onValueChange = onAmountChange,
                modifier = Modifier.weight(1f),
                textStyle = figureStyle,
                singleLine = true,
                cursorBrush = SolidColor(colors.primary),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                decorationBox = { innerTextField ->
                    if (amount.isEmpty()) {
                        SakuText(text = "0.00", style = figureStyle, color = colors.outline)
                    }
                    innerTextField()
                },
            )
        }
    }
}

/**
 * Two-column account grid: name on the left, masked code on the right, the selected tile filled with
 * `secondaryContainer`.
 */
@Composable
private fun SourcePicker(
    selected: SourceAccount,
    onSelect: (SourceAccount) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SakuTheme.colors
    val spacing = SakuTheme.spacing

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(spacing.sm),
    ) {
        SakuLabel(
            text = "Source account",
            level = LabelLevel.Medium,
            color = colors.onSurfaceVariant,
        )
        Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
            SourceAccounts.chunked(2).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(spacing.sm)) {
                    row.forEach { account ->
                        SourceTile(
                            account = account,
                            selected = account == selected,
                            onClick = { onSelect(account) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    if (row.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun SourceTile(
    account: SourceAccount,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SakuTheme.colors
    val content = if (selected) colors.onSecondaryContainer else colors.onSurface

    Row(
        modifier = modifier
            .clip(SakuShapes.md)
            .background(if (selected) colors.secondaryContainer else colors.surfaceContainerLow)
            .clickable(role = Role.RadioButton, onClick = onClick)
            .padding(SakuTheme.spacing.md),
        horizontalArrangement = Arrangement.spacedBy(SakuTheme.spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SakuLabel(
            text = account.name,
            level = LabelLevel.Medium,
            color = content,
            maxLines = 1,
            modifier = Modifier.weight(1f),
        )
        SakuMono(
            text = account.last4,
            level = MonoLevel.Small,
            color = if (selected) content else colors.onSurfaceVariant,
        )
    }
}

/** Single-select category chips that wrap onto a second line on narrow screens. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CategoryPicker(
    selected: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SakuTheme.colors
    val spacing = SakuTheme.spacing

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(spacing.sm),
    ) {
        SakuLabel(
            text = "Category",
            level = LabelLevel.Medium,
            color = colors.onSurfaceVariant,
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(spacing.sm),
            verticalArrangement = Arrangement.spacedBy(spacing.sm),
        ) {
            Categories.forEach { name ->
                SakuChip(
                    text = name,
                    variant = SakuChipVariant.Filter,
                    selected = selected == name,
                    onClick = { onSelect(name) },
                )
            }
        }
    }
}

/** Keeps the amount field to `digits[.digits]` with at most two decimals. */
private fun sanitizeAmount(input: String): String {
    val filtered = input.filter { it.isDigit() || it == '.' }
    val firstDot = filtered.indexOf('.')
    if (firstDot < 0) return filtered.take(9)

    val whole = filtered.substring(0, firstDot).take(9)
    val decimals = filtered.substring(firstDot + 1).filter { it.isDigit() }.take(2)
    return "$whole.$decimals"
}
