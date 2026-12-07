package sjrah.saku.feature.addrecord

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import sjrah.saku.designsystem.SakuIcons
import sjrah.saku.designsystem.SakuTheme
import sjrah.saku.designsystem.components.BodyLevel
import sjrah.saku.designsystem.components.LabelLevel
import sjrah.saku.designsystem.components.SakuBody
import sjrah.saku.designsystem.components.SakuButton
import sjrah.saku.designsystem.components.SakuButtonVariant
import sjrah.saku.designsystem.components.SakuCard
import sjrah.saku.designsystem.components.SakuChip
import sjrah.saku.designsystem.components.SakuChipVariant
import sjrah.saku.designsystem.components.SakuIconButton
import sjrah.saku.designsystem.components.SakuLabel
import sjrah.saku.designsystem.components.SakuTextField

/**
 * Add record (design: `design/screens/add_record_ocr_manual`).
 *
 * The OCR capture card is visual only for now; the manual form is wired to local state and ready for
 * the domain layer.
 */
@Composable
fun AddRecordScreen(
    onBack: () -> Unit,
    onSave: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SakuTheme.colors
    val spacing = SakuTheme.spacing

    var recordType by remember { mutableStateOf("Expense") }
    var amount by remember { mutableStateOf("") }
    var merchant by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Dining") }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = spacing.pageMargin, vertical = spacing.section),
        verticalArrangement = Arrangement.spacedBy(spacing.section),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(spacing.md),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SakuIconButton(
                icon = SakuIcons.ArrowBack,
                contentDescription = "Back",
                onClick = onBack,
            )
            Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
                SakuLabel(
                    text = "Add record",
                    level = LabelLevel.Medium,
                    color = colors.onSurfaceVariant,
                )
                SakuLabel(
                    text = "OCR scan or manual",
                    level = LabelLevel.Small,
                    color = colors.outline,
                )
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(spacing.sm)) {
            listOf("Expense", "Income", "Transfer").forEach { type ->
                SakuChip(
                    text = type,
                    variant = SakuChipVariant.Filter,
                    selected = recordType == type,
                    onClick = { recordType = type },
                )
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(spacing.sm)) {
            listOf("Dining", "Groceries", "Transport", "Subscriptions").forEach { name ->
                SakuChip(
                    text = name,
                    variant = SakuChipVariant.Filter,
                    selected = category == name,
                    onClick = { category = name },
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(spacing.lg)) {
            SakuTextField(
                value = amount,
                onValueChange = { amount = it },
                label = "Amount (USD)",
                placeholder = "0.00",
                prefix = "$",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                textStyle = SakuTheme.type.headlineMedium,
            )
            SakuTextField(
                value = merchant,
                onValueChange = { merchant = it },
                label = "Merchant or title",
                placeholder = "Blue Bottle Coffee",
                leadingIcon = SakuIcons.Search,
            )
        }

        SakuCard(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SakuLabel(
                        text = "Scan a receipt",
                        level = LabelLevel.Medium,
                        color = colors.onSurfaceVariant,
                    )
                }
                SakuBody(
                    text = "Extracts merchant, amount, date and category automatically. OCR capture " +
                        "lands with the platform integration.",
                    level = BodyLevel.Small,
                    color = colors.onSurfaceVariant,
                )
            }
        }

        SakuButton(
            text = "Save record",
            onClick = onSave,
            icon = SakuIcons.Check,
            modifier = Modifier.fillMaxWidth(),
        )
        SakuButton(
            text = "Scan with camera",
            onClick = {},
            variant = SakuButtonVariant.Tonal,
            icon = SakuIcons.PhotoCamera,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
