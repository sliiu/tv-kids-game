package com.example.tvgame.voice

import android.view.KeyEvent
import com.example.tvgame.i18n.AppLanguage

/**
 * Holds the currently visible quiz option row and turns transcripts /
 * number keys into a left-to-right selection.
 */
class VoiceAnswerController {
    data class Binding(
        val optionCount: Int,
        val aliases: () -> List<List<String>>,
        val onSelect: (Int) -> Unit
    )

    @Volatile
    var language: AppLanguage = AppLanguage.ZH

    @Volatile
    var onVoiceAssistRequested: (() -> Unit)? = null

    private val lock = Any()
    private var owner: Any? = null
    private var binding: Binding? = null
    private var lastSelectAtMs = 0L
    private val typed = StringBuilder()
    private var lastTypedAtMs = 0L

    val hasBinding: Boolean
        get() = synchronized(lock) { binding != null }

    fun attach(owner: Any, binding: Binding) {
        synchronized(lock) {
            this.owner = owner
            this.binding = binding
        }
    }

    fun detach(owner: Any) {
        synchronized(lock) {
            if (this.owner === owner) {
                this.owner = null
                this.binding = null
            }
        }
    }

    fun submitTranscripts(texts: List<String>, isFinal: Boolean): Boolean {
        val current = synchronized(lock) { binding } ?: return false
        for (text in texts) {
            val index = VoiceAnswerMatcher.match(
                raw = text,
                optionCount = current.optionCount,
                language = language,
                aliases = current.aliases(),
                allowWeak = isFinal
            )
            if (index != null) {
                return selectIndex(index)
            }
        }
        return false
    }

    fun selectIndex(index: Int): Boolean {
        val current = synchronized(lock) { binding } ?: return false
        if (index !in 0 until current.optionCount) return false
        val now = System.currentTimeMillis()
        if (now - lastSelectAtMs < SELECT_DEBOUNCE_MS) return true
        lastSelectAtMs = now
        current.onSelect(index)
        return true
    }

    @Suppress("DEPRECATION")
    fun handleKeyEvent(event: KeyEvent): Boolean {
        if (!hasBinding) return false
        if (event.action == KeyEvent.ACTION_MULTIPLE) {
            val chars = event.characters
            if (!chars.isNullOrBlank()) {
                return submitTranscripts(listOf(chars), isFinal = true)
            }
        }
        if (event.action != KeyEvent.ACTION_DOWN) return false

        val fromNumber = numberKeyIndex(event.keyCode)
        if (fromNumber != null) {
            return selectIndex(fromNumber)
        }
        if (event.keyCode == KeyEvent.KEYCODE_VOICE_ASSIST ||
            event.keyCode == KeyEvent.KEYCODE_SEARCH
        ) {
            onVoiceAssistRequested?.invoke()
            return false
        }

        val unicode = event.unicodeChar and 0xFFFF
        if (unicode == 0 || Character.isISOControl(unicode)) return false
        val now = System.currentTimeMillis()
        if (now - lastTypedAtMs > TYPING_GAP_MS) typed.setLength(0)
        lastTypedAtMs = now
        typed.append(unicode.toChar())
        submitTranscripts(listOf(typed.toString()), isFinal = typed.length >= 2)
        return false
    }

    companion object {
        private const val SELECT_DEBOUNCE_MS = 700L
        private const val TYPING_GAP_MS = 1400L

        private fun numberKeyIndex(keyCode: Int): Int? = when (keyCode) {
            KeyEvent.KEYCODE_1, KeyEvent.KEYCODE_NUMPAD_1 -> 0
            KeyEvent.KEYCODE_2, KeyEvent.KEYCODE_NUMPAD_2 -> 1
            KeyEvent.KEYCODE_3, KeyEvent.KEYCODE_NUMPAD_3 -> 2
            KeyEvent.KEYCODE_4, KeyEvent.KEYCODE_NUMPAD_4 -> 3
            KeyEvent.KEYCODE_5, KeyEvent.KEYCODE_NUMPAD_5 -> 4
            else -> null
        }
    }
}
