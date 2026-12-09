package sjrah.saku.domain

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * The languages the app ships: the display name and the tag the formatters use.
 *
 * Today this only decides how dates and numbers are printed — the copy is still English-only — so the
 * tag is what the preference stores, not a translation lookup key.
 */
enum class SakuLanguage(val label: String, val tag: String) {
    English("English (US)", "EN-US"),
    Indonesian("Bahasa Indonesia", "ID-ID"),
    Spanish("Español", "ES-ES"),
}

/**
 * An LLM provider the planner can run against on the user's own key.
 *
 * [keyPlaceholder] is the provider's key shape, so the field can hint at what belongs there, and
 * [model] is the default the planner asks for until a model picker exists.
 */
enum class AiProvider(
    val label: String,
    val model: String,
    val keyPlaceholder: String,
) {
    OpenAi("OpenAI", "gpt-4o-mini", "sk-..."),
    Anthropic("Anthropic", "claude-sonnet-4", "sk-ant-..."),
    Google("Google", "gemini-2.0-flash", "AIza..."),
}

/** Whether the planner is running on a key the device holds. */
enum class AiKeyStatus { NotConnected, Connected }

/** Shortest string that could plausibly be a provider key; anything shorter is a typo. */
const val MinApiKeyLength = 8

/**
 * The bring-your-own-key state for Saku AI.
 *
 * The key is held in memory and never rendered back to the user: [apiKey] exists for the request layer
 * that will call the provider, and the field shows a mask. There is no verification call yet, so
 * [submitKey] only rejects input that cannot be a key — connecting a well-formed but invalid key will
 * surface as a provider error on the first prompt.
 */
@Stable
class AiKeyState(
    provider: AiProvider = AiProvider.OpenAi,
    status: AiKeyStatus = AiKeyStatus.NotConnected,
) {
    var provider by mutableStateOf(provider)
        private set

    var status by mutableStateOf(status)
        private set

    private var key: String? = null

    /** The stored key for the request layer; `null` while disconnected. */
    val apiKey: String? get() = key

    /**
     * Switching provider drops the key: keys are issued per provider, and silently reusing one
     * against another would fail on the next prompt with a confusing error.
     */
    fun selectProvider(next: AiProvider) {
        if (next == provider) return
        provider = next
        key = null
        status = AiKeyStatus.NotConnected
    }

    /** @return whether [raw] looked like a key and was stored. */
    fun submitKey(raw: String): Boolean {
        val trimmed = raw.trim()
        if (trimmed.length < MinApiKeyLength) return false
        key = trimmed
        status = AiKeyStatus.Connected
        return true
    }

    /** Clearing the key, for a disconnect row or a sign-out. */
    fun forget() {
        key = null
        status = AiKeyStatus.NotConnected
    }
}
