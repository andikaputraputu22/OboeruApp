package com.acs.oboeruapp.core.audio

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.ObjCSignatureOverride
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import platform.AVFAudio.AVAudioSession
import platform.AVFAudio.AVAudioSessionCategoryOptionDuckOthers
import platform.AVFAudio.AVAudioSessionCategoryPlayback
import platform.AVFAudio.AVSpeechBoundary
import platform.AVFAudio.AVSpeechSynthesisVoice
import platform.AVFAudio.AVSpeechSynthesizer
import platform.AVFAudio.AVSpeechSynthesizerDelegateProtocol
import platform.AVFAudio.AVSpeechUtterance
import platform.AVFAudio.setActive
import platform.darwin.NSObject
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue

@OptIn(ExperimentalForeignApi::class)
class IosJapaneseSpeechPlayer : JapaneseSpeechPlayer {

    private val synthesizer = AVSpeechSynthesizer()
    private var cachedJapaneseVoice: AVSpeechSynthesisVoice? = null

    private var activeUtterance: AVSpeechUtterance? = null
    private val _isSpeaking = MutableStateFlow(false)
    override val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    // Keep strong reference so Kotlin/Native GC never collects the weak AVSpeechSynthesizer delegate.
    private val delegate = object : NSObject(), AVSpeechSynthesizerDelegateProtocol {
        @ObjCSignatureOverride
        override fun speechSynthesizer(
            synthesizer: AVSpeechSynthesizer,
            didStartSpeechUtterance: AVSpeechUtterance,
        ) {
            dispatch_async(dispatch_get_main_queue()) {
                if (didStartSpeechUtterance == activeUtterance) {
                    _isSpeaking.value = true
                }
            }
        }

        @ObjCSignatureOverride
        override fun speechSynthesizer(
            synthesizer: AVSpeechSynthesizer,
            didFinishSpeechUtterance: AVSpeechUtterance,
        ) {
            dispatch_async(dispatch_get_main_queue()) {
                if (activeUtterance == null || didFinishSpeechUtterance == activeUtterance) {
                    activeUtterance = null
                    _isSpeaking.value = false
                }
            }
        }

        @ObjCSignatureOverride
        override fun speechSynthesizer(
            synthesizer: AVSpeechSynthesizer,
            didCancelSpeechUtterance: AVSpeechUtterance,
        ) {
            dispatch_async(dispatch_get_main_queue()) {
                if (activeUtterance == null || didCancelSpeechUtterance == activeUtterance) {
                    activeUtterance = null
                    _isSpeaking.value = false
                }
            }
        }
    }

    init {
        synthesizer.delegate = delegate
    }

    override fun speak(text: String, slow: Boolean) {
        val sanitized = JapaneseSpeechTextSanitizer.extractJapaneseForSpeech(text)
        if (sanitized.isEmpty()) return

        dispatch_async(dispatch_get_main_queue()) {
            configureAudioSession()

            val voiceToUse = cachedJapaneseVoice
                ?: AVSpeechSynthesisVoice.voiceWithLanguage("ja-JP").also { cachedJapaneseVoice = it }

            val utterance = AVSpeechUtterance.speechUtteranceWithString(sanitized).apply {
                voice = voiceToUse
                rate = if (slow) SLOW_SPEECH_RATE else NORMAL_SPEECH_RATE
                pitchMultiplier = 1.0f
            }

            // Assign activeUtterance before stopping the previous utterance so didCancel for the old
            // utterance never flickers _isSpeaking back to false while switching sentences.
            activeUtterance = utterance
            _isSpeaking.value = true
            if (synthesizer.isSpeaking()) {
                synthesizer.stopSpeakingAtBoundary(AVSpeechBoundary.AVSpeechBoundaryImmediate)
            }
            synthesizer.speakUtterance(utterance)
        }
    }

    override fun stop() {
        dispatch_async(dispatch_get_main_queue()) {
            activeUtterance = null
            if (synthesizer.isSpeaking()) {
                synthesizer.stopSpeakingAtBoundary(AVSpeechBoundary.AVSpeechBoundaryImmediate)
            }
            _isSpeaking.value = false
        }
    }

    private fun configureAudioSession() {
        val session = AVAudioSession.sharedInstance()
        session.setCategory(
            category = AVAudioSessionCategoryPlayback,
            withOptions = AVAudioSessionCategoryOptionDuckOthers,
            error = null,
        )
        session.setActive(true, error = null)
    }

    private companion object {
        const val NORMAL_SPEECH_RATE = 0.45f
        const val SLOW_SPEECH_RATE = 0.30f
    }
}
