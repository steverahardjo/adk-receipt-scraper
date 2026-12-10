package sjrah.saku.domain

/**
 * What an NFC tag can say about a holding — and what it cannot.
 *
 * A tag is written once and read for years, so it never carries a balance: a figure burned into a
 * sticker is wrong the next morning. It carries the identity (the card's name, the institution, the
 * masked tail) and the reader types the amount, which is the one field only the human knows.
 *
 * ```text
 * saku:holding?name=Bank+Mandiri&kind=debit&institution=Everyday+debit&mask=5502
 * name=Bank Mandiri&kind=debit&mask=5502
 * name: Bank Mandiri
 * kind: debit
 * Bank Mandiri
 * ```
 *
 * The last shape is a tag somebody wrote a label onto with a phone: it names the holding and says
 * nothing else, which is still better than a sticker that does nothing.
 */
data class HoldingTag(
    val name: String,
    val kind: AssetKind? = null,
    val institution: String = "",
    val mask: String = "",
) {
    companion object {
        /** Longest payload still read as a bare label rather than as somebody else's URL. */
        private const val LABEL_LIMIT = 48

        private const val SCHEME = "saku:"

        /** The four keys a holding tag may carry; anything else in the payload is ignored. */
        private val KEYS = setOf("name", "kind", "institution", "mask")

        /**
         * Read [payload] into a tag, or null when it is not about a holding.
         *
         * Structured payloads win over the bare label: a tag carries `name=` and is parsed as the
         * query it is, wherever the query sits — behind `saku:`, behind a URL, or on its own.
         */
        fun parse(payload: String): HoldingTag? {
            val text = payload.trim()
            if (text.isEmpty()) return null

            val query = when {
                text.startsWith(SCHEME, ignoreCase = true) -> text.substringAfter('?', "")
                '=' in text -> text
                isKeyValueLines(text) -> text
                else -> null
            }
            val fields = query?.let(::fields).orEmpty()

            val name = fields["name"].orEmpty().trim()
            if (name.isNotEmpty()) {
                return HoldingTag(
                    name = name,
                    kind = fields["kind"]?.let(::kindOf),
                    institution = fields["institution"].orEmpty().trim(),
                    mask = formatMask(fields["mask"].orEmpty()),
                )
            }
            if (query != null) return null

            // Nothing structured: it is a label, unless it looks like a link somebody else's sticker
            // happens to hold. A URL is not a holding name and reading it as one is a small lie.
            if (text.contains("://") || text.length > LABEL_LIMIT) return null
            return HoldingTag(name = text)
        }

        /** `name: Bank Mandiri` on its own line is structured; `Bank Mandiri` is not. */
        private fun isKeyValueLines(text: String): Boolean =
            text.lineSequence().any { line ->
                line.substringBefore(':', "").trim().lowercase() in KEYS
            }

        /** `?a=1&b=2` or one pair per line; unknown keys are kept and simply never read. */
        private fun fields(query: String): Map<String, String> =
            query.split('&', '\n')
                .mapNotNull { row ->
                    val separator = row.indexOfFirst { it == '=' || it == ':' }
                    if (separator <= 0) return@mapNotNull null
                    val key = row.substring(0, separator).trim().lowercase()
                    if (key.isEmpty()) return@mapNotNull null
                    key to decode(row.substring(separator + 1).trim())
                }
                .toMap()

        /** Percent and plus decoding — the tag form of a query is a URL's query. */
        private fun decode(raw: String): String {
            val out = StringBuilder(raw.length)
            var index = 0
            while (index < raw.length) {
                when (val char = raw[index]) {
                    '+' -> {
                        out.append(' ')
                        index++
                    }

                    '%' -> {
                        val hex = raw.substring(index + 1, minOf(index + 3, raw.length))
                        val code = if (hex.length == 2) hex.toIntOrNull(16) else null
                        if (code == null) {
                            out.append(char)
                            index++
                        } else {
                            out.append(code.toChar())
                            index += 3
                        }
                    }

                    else -> {
                        out.append(char)
                        index++
                    }
                }
            }
            return out.toString()
        }

        /** `debit`, `Debit`, `e-wallet`, `E-Wallet`, `gold`, `stock` — the kind, by name or label. */
        private fun kindOf(value: String): AssetKind? {
            val wanted = value.filter { it.isLetterOrDigit() }
            return AssetKind.entries.firstOrNull { kind ->
                kind.name.equals(value, ignoreCase = true) ||
                    kind.label.equals(value, ignoreCase = true) ||
                    kind.name.filter { it.isLetterOrDigit() }.equals(wanted, ignoreCase = true) ||
                    kind.label.filter { it.isLetterOrDigit() }.equals(wanted, ignoreCase = true)
            }
        }
    }
}
