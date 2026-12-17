package com.example.tvgame.voice

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.util.Log
import com.example.tvgame.i18n.AppLanguage

/**
 * Thin SpeechRecognizer wrapper. Restarts after silence / no-match so a toddler
 * can shout an answer any time during the listening window.
 */
class VoiceAnswerRecognizer(
    context: Context,
    private val onTranscripts: (texts: List<String>, isFinal: Boolean) -> Boolean,
    private val onListeningChanged: (Boolean) -> Unit
) {
    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())
    private var recognizer: SpeechRecognizer? = null
    private var language: AppLanguage = AppLanguage.ZH
    private var wantListening = false
    private var released = false
    private var restarting = false

    val isAvailable: Boolean
        get() = SpeechRecognizer.isRecognitionAvailable(appContext)

    fun setLanguage(language: AppLanguage) {
        if (this.language == language) return
        this.language = language
        if (wantListening) bumpListen()
    }

    fun setListening(listen: Boolean) {
        if (released) return
        wantListening = listen
        if (listen) {
            startInternal()
        } else {
            stopInternal()
        }
    }

    fun bumpListen() {
        if (released || !wantListening) return
        stopInternal()
        mainHandler.postDelayed({ if (wantListening && !released) startInternal() }, 180L)
    }

    fun release() {
        released = true
        wantListening = false
        mainHandler.removeCallbacksAndMessages(null)
        stopInternal()
        runCatching { recognizer?.destroy() }
        recognizer = null
        onListeningChanged(false)
    }

    private fun ensureRecognizer(): SpeechRecognizer? {
        if (released) return null
        if (!isAvailable) return null
        val existing = recognizer
        if (existing != null) return existing
        return runCatching {
            SpeechRecognizer.createSpeechRecognizer(appContext).also { created ->
                created.setRecognitionListener(Listener())
                recognizer = created
            }
        }.onFailure {
            Log.w(TAG, "SpeechRecognizer unavailable", it)
        }.getOrNull()
    }

    private fun startInternal() {
        if (released || !wantListening || restarting) return
        val engine = ensureRecognizer() ?: return
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, language.speechLanguageTag())
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, language.speechLanguageTag())
            putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, appContext.packageName)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 900L)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 650L)
        }
        runCatching {
            engine.startListening(intent)
            onListeningChanged(true)
        }.onFailure {
            Log.w(TAG, "startListening failed", it)
            onListeningChanged(false)
            scheduleRestart(420L)
        }
    }

    private fun stopInternal() {
        restarting = false
        runCatching { recognizer?.cancel() }
        onListeningChanged(false)
    }

    private fun scheduleRestart(delayMs: Long) {
        if (released || !wantListening || restarting) return
        restarting = true
        onListeningChanged(false)
        mainHandler.postDelayed({
            restarting = false
            if (wantListening && !released) startInternal()
        }, delayMs)
    }

    private inner class Listener : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) {
            onListeningChanged(true)
        }

        override fun onBeginningOfSpeech() = Unit

        override fun onRmsChanged(rmsdB: Float) = Unit

        override fun onBufferReceived(buffer: ByteArray?) = Unit

        override fun onEndOfSpeech() = Unit

        override fun onError(error: Int) {
            when (error) {
                SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS,
                SpeechRecognizer.ERROR_CLIENT -> {
                    onListeningChanged(false)
                    if (error == SpeechRecognizer.ERROR_CLIENT) {
                        scheduleRestart(700L)
                    }
                }
                SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> scheduleRestart(900L)
                SpeechRecognizer.ERROR_NETWORK,
                SpeechRecognizer.ERROR_NETWORK_TIMEOUT,
                SpeechRecognizer.ERROR_SERVER -> scheduleRestart(1200L)
                else -> scheduleRestart(380L)
            }
        }

        override fun onResults(results: Bundle?) {
            val texts = results?.stringList(SpeechRecognizer.RESULTS_RECOGNITION).orEmpty()
            val consumed = texts.isNotEmpty() && onTranscripts(texts, true)
            if (wantListening && !consumed) {
                scheduleRestart(240L)
            } else if (wantListening) {
                scheduleRestart(900L)
            } else {
                onListeningChanged(false)
            }
        }

        override fun onPartialResults(partialResults: Bundle?) {
            val texts = partialResults?.stringList(SpeechRecognizer.RESULTS_RECOGNITION).orEmpty()
            if (texts.isNotEmpty()) {
                onTranscripts(texts, false)
            }
        }

        override fun onEvent(eventType: Int, params: Bundle?) = Unit
    }

    private fun Bundle.stringList(key: String): List<String> =
        getStringArrayList(key)?.mapNotNull { it?.trim()?.takeIf(String::isNotEmpty) }.orEmpty()

    companion object {
        private const val TAG = "VoiceAnswer"
    }
}
