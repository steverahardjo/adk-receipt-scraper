package sjrah.saku.feature.expenses

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.painterResource
import sjrah.saku.designsystem.SakuIcons
import sjrah.saku.designsystem.SakuTheme
import sjrah.saku.designsystem.components.BodyLevel
import sjrah.saku.designsystem.components.LabelLevel
import sjrah.saku.designsystem.components.MonoLevel
import sjrah.saku.designsystem.components.SakuBody
import sjrah.saku.designsystem.components.SakuChip
import sjrah.saku.designsystem.components.SakuDisplay
import sjrah.saku.designsystem.components.SakuIconButton
import sjrah.saku.designsystem.components.SakuIconTile
import sjrah.saku.designsystem.components.LocalSakuToast
import sjrah.saku.designsystem.components.SakuLabel
import sjrah.saku.designsystem.components.SakuListCard
import sjrah.saku.designsystem.components.SakuMono
import sjrah.saku.designsystem.components.SakuProofContent
import sjrah.saku.designsystem.components.SakuProofKind
import sjrah.saku.designsystem.components.SakuProofRow
import sjrah.saku.designsystem.components.SakuProofViewer
import sjrah.saku.designsystem.components.SakuSheet
import sjrah.saku.designsystem.components.SakuTag
import sjrah.saku.designsystem.components.SakuTitle
import sjrah.saku.designsystem.components.SakuToastData
import sjrah.saku.designsystem.components.SakuToastDuration
import sjrah.saku.designsystem.components.SakuToastTone
import sjrah.saku.designsystem.components.TitleLevel
import sjrah.saku.domain.Proof
import sjrah.saku.domain.ProofKind
import sjrah.saku.domain.Transaction
import sjrah.saku.domain.TransactionKind
import sjrah.saku.resources.Res
import sjrah.saku.resources.saku_proof_invoice
import sjrah.saku.resources.saku_proof_receipt

/**
 * One row of the ledger, opened: what it was, what it cost, and the paper behind it.
 *
 * The sheet answers a single question — "what is this charge?" — so everything on it is derived from
 * the [row] itself: the signed figure, the currency it was charged in, the day and time, the pocket
 * it was filed under, and whatever note the record carries. Nothing here is editable; a wrong figure
 * is a different action (an edit flow), and pretending otherwise in a sheet people open to *check*
 * something would be the fastest way to lose their trust.
 *
 * @param initialProofIndex opens that proof straight away — used by the screenshot harness.
 */
@Composable
internal fun TransactionDetailSheet(
    row: Transaction,
    onDismiss: () -> Unit,
    onAddProof: () -> Unit,
    modifier: Modifier = Modifier,
    initialProofIndex: Int? = null,
) {
    val colors = SakuTheme.colors
    val semantic = SakuTheme.semantic
    val spacing = SakuTheme.spacing

    val proofs = row.proofs.map { it.toContent() }
    var openProof by remember(row, initialProofIndex) {
        mutableStateOf(initialProofIndex?.let { proofs.getOrNull(it) })
    }
    val amountColor = when (row.kind) {
        TransactionKind.Expense -> colors.onSurface
        TransactionKind.Income -> semantic.positive
        TransactionKind.Transfer -> colors.primary
    }

    SakuSheet(onDismiss = onDismiss, modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(spacing.md),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SakuIconTile(
                icon = row.pocket.icon(),
                contentDescription = null,
                size = 40.dp,
                iconSize = 18.dp,
                containerColor = colors.surfaceContainer,
                contentColor = colors.onSurfaceVariant,
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                SakuTitle(
                    text = row.merchant,
                    level = TitleLevel.Large,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                SakuMono(
                    text = "${row.pocket} · ${row.time}",
                    level = MonoLevel.Small,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                )
            }
            SakuIconButton(
                icon = SakuIcons.Close,
                contentDescription = "Close",
                onClick = onDismiss,
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
            SakuMono(
                text = "AMOUNT PAID",
                level = MonoLevel.Caption,
                color = colors.onSurfaceVariant,
                maxLines = 1,
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                verticalAlignment = Alignment.Bottom,
            ) {
                SakuDisplay(text = row.amountLabel, color = amountColor, maxLines = 1)
                // The currency sits beside the figure, not baked into it: a formatter that hardcodes
                // a symbol cannot be told apart from a row that was actually charged in it.
                SakuMono(
                    text = row.currency,
                    level = MonoLevel.Medium,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                    modifier = Modifier.padding(bottom = spacing.sm),
                )
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SakuTag(text = row.kind.label)
                SakuMono(
                    text = row.date.longLabel,
                    level = MonoLevel.Small,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                )
            }
        }

        DetailsSection(row = row)

        ProofsSection(
            proofs = proofs,
            onOpen = { openProof = it },
            onAddProof = onAddProof,
        )
    }

    openProof?.let { proof ->
        SakuProofViewer(proof = proof, onDismiss = { openProof = null })
    }
}

/** The record itself: date, time, pocket, type and note, with the note carrying the only prose. */
@Composable
private fun DetailsSection(row: Transaction) {
    val colors = SakuTheme.colors
    val spacing = SakuTheme.spacing

    Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
        SectionHeader(title = "Details", trailing = "READ ONLY")
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.surfaceContainerLow)
                .padding(horizontal = spacing.lg, vertical = spacing.xs),
        ) {
            DetailRow(label = "Date", value = row.date.longLabel, showDivider = false)
            DetailRow(label = "Time", value = row.time)
            DetailRow(label = "Pocket", value = row.pocket)
            DetailRow(label = "Type", value = row.kind.label)
            DetailRow(
                label = "Note",
                value = row.note.ifBlank { "No note added" },
                muted = row.note.isBlank(),
                showDivider = false,
            )
        }
    }
}

/** One label/value line: the label is a micro-caption, the value the only thing in reading size. */
@Composable
private fun DetailRow(
    label: String,
    value: String,
    muted: Boolean = false,
    showDivider: Boolean = true,
) {
    val colors = SakuTheme.colors
    val spacing = SakuTheme.spacing

    Column {
        if (showDivider) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(colors.outlineVariant),
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = spacing.md),
            horizontalArrangement = Arrangement.spacedBy(spacing.md),
            verticalAlignment = Alignment.Top,
        ) {
            SakuMono(
                text = label.uppercase(),
                level = MonoLevel.Caption,
                color = colors.onSurfaceVariant,
                maxLines = 1,
                modifier = Modifier.padding(top = 2.dp),
            )
            SakuLabel(
                text = value,
                level = LabelLevel.Large,
                color = if (muted) colors.onSurfaceVariant else colors.onSurface,
                maxLines = 3,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

/**
 * The receipts behind the row.
 *
 * An empty section states that nothing was kept rather than vanishing: "no receipt" is information,
 * and it is the one a person opening this sheet is most likely to be looking for at tax time.
 */
@Composable
internal fun ProofsSection(
    proofs: List<SakuProofContent>,
    onOpen: (SakuProofContent) -> Unit,
    onAddProof: () -> Unit,
    label: String = "Proofs",
    emptyMessage: String = "No receipt attached. Add a photo or a PDF to keep the paper with the row.",
) {
    val colors = SakuTheme.colors
    val spacing = SakuTheme.spacing

    Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
        SectionHeader(
            title = label,
            trailing = when (proofs.size) {
                0 -> "NONE"
                1 -> "1 ATTACHED"
                else -> "${proofs.size} ATTACHED"
            },
        )
        if (proofs.isEmpty()) {
            SakuBody(
                text = emptyMessage,
                level = BodyLevel.Medium,
                color = colors.onSurfaceVariant,
            )
        } else {
            SakuListCard {
                proofs.forEachIndexed { index, proof ->
                    SakuProofRow(
                        proof = proof,
                        showDivider = index > 0,
                        onClick = { onOpen(proof) },
                    )
                }
            }
        }
        SakuChip(
            text = "Add proof",
            onClick = onAddProof,
            leadingIcon = SakuIcons.AttachFile,
            containerColor = colors.surfaceContainerHigh,
            contentColor = colors.onSurface,
        )
    }
}

/** A section rule: uppercase mono title on the left, a mono count or caveat on the right. */
@Composable
private fun SectionHeader(title: String, trailing: String) {
    val colors = SakuTheme.colors
    val spacing = SakuTheme.spacing

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SakuMono(
            text = title.uppercase(),
            level = MonoLevel.Caption,
            color = colors.onSurface,
            maxLines = 1,
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .height(1.dp)
                .background(colors.outlineVariant),
        )
        SakuMono(
            text = trailing,
            level = MonoLevel.Caption,
            color = colors.onSurfaceVariant,
            maxLines = 1,
        )
    }
}

/**
 * A [Proof] as the design system draws it.
 *
 * The bundled samples are the seam: a proof names its kind, and the kind picks the sample document.
 * Once a real picker lands, this mapping is the single function that has to change.
 */
@Composable
internal fun Proof.toContent(): SakuProofContent = SakuProofContent(
    name = name,
    caption = caption,
    kind = when (kind) {
        ProofKind.Image -> SakuProofKind.Image
        ProofKind.Pdf -> SakuProofKind.Pdf
    },
    image = painterResource(
        when (kind) {
            ProofKind.Image -> Res.drawable.saku_proof_receipt
            ProofKind.Pdf -> Res.drawable.saku_proof_invoice
        },
    ),
    pageLabel = pageLabel,
)

/**
 * Which row's detail is open, if any — the one piece of state a list needs to make its rows tappable.
 *
 * The screen hands this to its rows and to [TransactionDetailHost]; nothing else has to know that a
 * sheet is involved, which is what lets Home's recent list open the same sheet without owning a
 * second copy of it.
 */
@Stable
class TransactionDetailState internal constructor(initial: Transaction?) {
    var row: Transaction? by mutableStateOf(initial)
        private set

    fun open(row: Transaction) {
        this.row = row
    }

    fun close() {
        row = null
    }
}

/** The detail state a page keeps for as long as it is on screen. */
@Composable
fun rememberTransactionDetailState(initialRow: Transaction? = null): TransactionDetailState =
    remember { TransactionDetailState(initialRow) }

/**
 * Draws whatever [state] has open: the row's sheet, and the toast that says a proof cannot be
 * attached until the document picker exists.
 *
 * @param initialProofIndex opens that row's proof straight away — used by the screenshot harness.
 */
@Composable
fun TransactionDetailHost(
    state: TransactionDetailState,
    initialProofIndex: Int? = null,
) {
    val toast = LocalSakuToast.current
    val row = state.row ?: return

    TransactionDetailSheet(
        row = row,
        onDismiss = state::close,
        onAddProof = {
            // The picker is a platform seam like the CSV export's: say so instead of pretending.
            toast?.show(
                SakuToastData(
                    title = "Not wired yet",
                    message = "Attaching a proof needs the document picker.",
                    tone = SakuToastTone.Neutral,
                    duration = SakuToastDuration.Long,
                ),
            )
        },
        initialProofIndex = initialProofIndex,
    )
}
