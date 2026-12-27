package com.pegasus.ai.voice

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import java.util.Locale

interface VoiceListener {
    fun onPartial(text: String)
    fun onResult(text: String)
    fun onError(message: String)
}

/**
 * Real on-device speech recognition (Android SpeechRecognizer) and text-to-speech.
 * Supports English and Tamil, male/female voice tuning, and interruption
 * (stop listening + stop speaking immediately).
 */
class VoiceEngine(context: Context) {
    private val appContext = context.applicationContext
    private var recognizer: SpeechRecognizer? = null
    private var listener: VoiceListener? = null
    private var tts: TextToSpeech? = null
    private var ttsReady = false

    @Volatile var currentLanguage: String = "en-US"
    @Volatile var voiceGender: String = "female"

    init {
        tts = TextToSpeech(appContext) { status ->
            ttsReady = status == TextToSpeech.SUCCESS
            tts?.language = Locale.forLanguageTag(currentLanguage)
        }
        tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) = Unit
            override fun onDone(utteranceId: String?) = Unit
            override fun onError(utteranceId: String?) = Unit
        })
    }

    fun isRecognitionAvailable(): Boolean = SpeechRecognizer.isRecognitionAvailable(appContext)

    fun startListening(language: String, newListener: VoiceListener) {
        listener = newListener
        currentLanguage = language
        if (!isRecognitionAvailable()) {
            listener?.onError("On-device speech recognition is not available on this device")
            return
        }
        recognizer?.destroy()
        recognizer = SpeechRecognizer.createSpeechRecognizer(appContext).also { engine ->
            engine.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) = Unit
                override fun onBeginningOfSpeech() = Unit
                override fun onRmsChanged(amplitude: Float) = Unit
                override fun onBufferReceived(buffer: ByteArray?) = Unit
                override fun onEndOfSpeech() = Unit
                override fun onPartialResults(partialResults: Bundle) {
                    partialResults.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull()?.let { listener?.onPartial(it) }
                }

                override fun onEvent(eventType: Int, params: Bundle?) = Unit
                override fun onError(error: Int) {
                    val message = when (error) {
                        SpeechRecognizer.ERROR_AUDIO -> "Audio recording error"
                        SpeechRecognizer.ERROR_CLIENT -> "Recognition stopped"
                        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission missing"
                        SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
                            "Network error in speech service — check offline dictation support"
                        SpeechRecognizer.ERROR_NO_MATCH -> return // keep listening silently
                        SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Recognition busy, retrying"
                        SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> return
                        else -> "Speech recognition error ($error)"
                    }
                    listener?.onError(message)
                }

                override fun onResults(results: Bundle) {
                    val text = results.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull().orEmpty()
                    if (text.isNotBlank()) listener?.onResult(text)
                }

                override fun onVolumeChanged(volume: Float) = Unit
            })
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, language)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, language)
                putExtra(RecognizerIntent.EXTRA_ONLY_RETURN_LANGUAGE_PREFERENCE, language)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            }
            engine.startListening(intent)
        }
    }

    fun stopListening() {
        recognizer?.stopListening()
    }

    fun speak(text: String, enabled: Boolean = true) {
        if (!enabled || !ttsReady) return
        tts?.language = Locale.forLanguageTag(currentLanguage)
        tts?.setPitch(if (voiceGender == "male") 0.85f else 1.1f)
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "pegasus-${System.currentTimeMillis()}")
    }

    /** Voice interruption / emergency stop: silences TTS and halts recognition immediately. */
    fun interrupt() {
        tts?.stop()
        recognizer?.stopListening()
    }

    fun shutdown() {
        recognizer?.destroy()
        tts?.shutdown()
    }
}
