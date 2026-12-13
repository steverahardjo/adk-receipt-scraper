package sjrah.saku.domain

/**
 * What a proof is.
 *
 * The split is not cosmetic: a photo is one image the user took, a PDF is a document with pages, and
 * the viewer draws them differently (fit-to-width vs page-by-page with a page counter).
 */
enum class ProofKind(val label: String) {
    /** A photograph of the paper receipt. */
    Image("Photo"),

    /** A PDF invoice, statement or e-receipt. */
    Pdf("PDF"),
}

/**
 * One piece of evidence attached to a [Transaction] — the receipt behind the row.
 *
 * There is no file path here on purpose. Until the app can read what the user picked, a proof is
 * identified by what it *is* (name, kind, weight, pages) and the screen resolves that to a bundled
 * sample. When a real picker lands, this type gains a URI and nothing else has to move.
 */
data class Proof(
    val id: String,
    val name: String,
    val kind: ProofKind,
    /** Already formatted — `1.2 MB`. */
    val sizeLabel: String,
    /** When it was attached, in the ledger's own words — `Added Dec 7`. */
    val addedLabel: String,
    val pages: Int = 1,
) {
    /** `Photo · 1.2 MB` / `PDF · 2 pages · 480 KB` — the mono line under a thumbnail. */
    val caption: String
        get() = when {
            kind == ProofKind.Pdf && pages > 1 -> "PDF · $pages pages · $sizeLabel"
            else -> "${kind.label} · $sizeLabel"
        }

    /** `Page 1 of 1` — the viewer's footer; null for a single-image proof, which has no pages. */
    val pageLabel: String?
        get() = if (kind == ProofKind.Pdf) "Page 1 of $pages" else null
}

/**
 * The two sample proofs the fixture ledger carries.
 *
 * Sample data: `tools/generate-proof-samples.py` draws the images these describe, and the design
 * system's viewer reads the matching drawable. One photo and one PDF so the detail sheet demonstrates
 * both paths rather than one repeated.
 */
val sampleReceiptProof = Proof(
    id = "p-receipt-1",
    name = "Receipt · Blue Bottle.jpg",
    kind = ProofKind.Image,
    sizeLabel = "1.2 MB",
    addedLabel = "Added Dec 13",
)

val sampleInvoiceProof = Proof(
    id = "p-invoice-1",
    name = "Invoice · Whole Foods.pdf",
    kind = ProofKind.Pdf,
    sizeLabel = "480 KB",
    addedLabel = "Added Dec 1",
)

/**
 * A booking confirmation: two pages of PDF with no figure on them, which is why the commitment it
 * belongs to has no amount. It is the second caller of the viewer, and the one that proves a proof
 * can hang off something that was never a transaction.
 */
val sampleBookingProof = Proof(
    id = "p-booking-1",
    name = "Confirmation · SIN.pdf",
    kind = ProofKind.Pdf,
    sizeLabel = "310 KB",
    addedLabel = "Added Dec 2",
    pages = 2,
)
