package sjrah.saku.domain

/**
 * The list shapes every snapshot shares.
 *
 * A vault, a ledger and a form all hand back the same thing — a snapshot with one row changed — so
 * the replace-or-append and the id minting live here rather than in whichever snapshot happened to
 * be written first, and every snapshot imports them from one place.
 */

/** [item] replaces the row with the same id, or joins the end when no row has it yet. */
internal fun <T> List<T>.upsertById(item: T, id: (T) -> String): List<T> {
    val key = id(item)
    return if (any { id(it) == key }) {
        map { if (id(it) == key) item else it }
    } else {
        this + item
    }
}

/** [item] replaces the row with the same id; a missing id is a no-op rather than an insert. */
internal fun <T> List<T>.replaceById(item: T, id: (T) -> String): List<T> {
    val key = id(item)
    return map { if (id(it) == key) item else it }
}

/** `gold` from "Gold", then `gold-2`, `gold-3` — the suffix is the only thing that keeps ids unique. */
internal fun freeId(name: String, taken: List<String>, fallback: String): String {
    val base = name.lowercase().filter { it.isLetterOrDigit() }.ifEmpty { fallback }
    if (base !in taken) return base
    var suffix = 2
    while ("$base-$suffix" in taken) suffix++
    return "$base-$suffix"
}
