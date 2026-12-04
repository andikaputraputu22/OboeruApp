package com.acs.oboeruapp.core.audio

import android.content.Context
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import java.util.Locale
import java.util.concurrent.atomic.AtomicLong
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class AndroidJapaneseSpeechPlayer(
    context: Context,
) : JapaneseSpeechPlayer {

    private val appContext = context.applicationContext
    private val lock = Any()
    private val utteranceCounter = AtomicLong(0L)

    private var tts: TextToSpeech? = null
    private var isInitialized = false
    private var isJapaneseAvailable = false
    private var pendingInitStatus: Int? = null
    private var pendingUtterance: PendingUtterance? = null
    private var activeUtteranceId: String? = null

    private val _isSpeaking = MutableStateFlow(false)
    override val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    init {
        initEngineIfNeeded()
    }

    override fun speak(text: String, slow: Boolean) {
        val sanitized = JapaneseSpeechTextSanitizer.extractJapaneseForSpeech(text)
        if (sanitized.isEmpty()) return

        synchronized(lock) {
            if (!isInitialized) {
                pendingUtterance = PendingUtterance(sanitized, slow)
                initEngineIfNeeded()
                return
            }
            if (!isJapaneseAvailable) {
                _isSpeaking.value = false
                return
            }
            speakLocked(sanitized, slow)
        }
    }

    override fun stop() {
        synchronized(lock) {
            pendingUtterance = null
            activeUtteranceId = null
            runCatching { tts?.stop() }
            _isSpeaking.value = false
        }
    }

    private fun initEngineIfNeeded() {
        synchronized(lock) {
            if (tts != null) return
            runCatching {
                val engine = TextToSpeech(appContext) { status ->
                    synchronized(lock) {
                        val currentEngine = tts
                        if (currentEngine == null) {
                            // Handle rare OEM engines that invoke onInit synchronously before constructor returns.
                            pendingInitStatus = status
                        } else {
                            handleInitLocked(currentEngine, status)
                        }
                    }
                }
                tts = engine
                val earlyStatus = pendingInitStatus
                if (earlyStatus != null) {
                    pendingInitStatus = null
                    handleInitLocked(engine, earlyStatus)
                }
            }.onFailure {
                isInitialized = true
                isJapaneseAvailable = false
                pendingInitStatus = null
                pendingUtterance = null
                _isSpeaking.value = false
            }
        }
    }

    private fun handleInitLocked(engine: TextToSpeech, status: Int) {
        isInitialized = true
        if (status == TextToSpeech.SUCCESS) {
            val langResult = engine.setLanguage(Locale.JAPAN)
            isJapaneseAvailable = langResult != TextToSpeech.LANG_MISSING_DATA &&
                langResult != TextToSpeech.LANG_NOT_SUPPORTED
            engine.setOnUtteranceProgressListener(progressListener)

            val queued = pendingUtterance
            pendingUtterance = null
            if (queued != null && isJapaneseAvailable) {
                speakLocked(queued.text, queued.slow)
            }
        } else {
            isJapaneseAvailable = false
            pendingUtterance = null
            _isSpeaking.value = false
        }
    }

    private fun speakLocked(text: String, slow: Boolean) {
        val engine = tts ?: return
        val utteranceId = "oboeru_jp_${utteranceCounter.incrementAndGet()}"
        activeUtteranceId = utteranceId
        engine.setSpeechRate(if (slow) SLOW_SPEECH_RATE else NORMAL_SPEECH_RATE)
        engine.setPitch(1.0f)

        val result = runCatching {
            engine.speak(text, TextToSpeech.QUEUE_FLUSH, Bundle(), utteranceId)
        }.getOrDefault(TextToSpeech.ERROR)

        if (result == TextToSpeech.SUCCESS) {
            _isSpeaking.value = true
        } else {
            activeUtteranceId = null
            _isSpeaking.value = false
        }
    }

    private val progressListener = object : UtteranceProgressListener() {
        override fun onStart(utteranceId: String?) {
            synchronized(lock) {
                if (utteranceId == activeUtteranceId) {
                    _isSpeaking.value = true
                }
            }
        }

        override fun onDone(utteranceId: String?) {
            synchronized(lock) {
                if (utteranceId == activeUtteranceId) {
                    activeUtteranceId = null
                    _isSpeaking.value = false
                }
            }
        }

        @Deprecated("Deprecated in Java")
        override fun onError(utteranceId: String?) {
            synchronized(lock) {
                if (utteranceId == activeUtteranceId) {
                    activeUtteranceId = null
                    _isSpeaking.value = false
                }
            }
        }

        override fun onError(utteranceId: String?, errorCode: Int) {
            synchronized(lock) {
                if (utteranceId == activeUtteranceId) {
                    activeUtteranceId = null
                    _isSpeaking.value = false
                }
            }
        }

        override fun onStop(utteranceId: String?, interrupted: Boolean) {
            synchronized(lock) {
                if (utteranceId == activeUtteranceId) {
                    activeUtteranceId = null
                    _isSpeaking.value = false
                }
            }
        }
    }

    private data class PendingUtterance(
        val text: String,
        val slow: Boolean,
    )

    private companion object {
        const val NORMAL_SPEECH_RATE = 0.92f
        const val SLOW_SPEECH_RATE = 0.62f
    }
}
