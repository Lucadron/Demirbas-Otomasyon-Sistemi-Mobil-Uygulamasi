package com.dosayim.app.utils

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import kotlinx.coroutines.suspendCancellableCoroutine
import java.util.Locale
import kotlin.coroutines.resume

/**
 * Sesli girdi (Speech to Text) yardımcı sınıfı
 * Google Speech Recognition API kullanır
 */
object VoiceInputUtil {

    /**
     * Sesli girdi ile metin alır
     *
     * @param context Android context
     * @param prompt Kullanıcıya gösterilecek mesaj
     * @param language Dil kodu (varsayılan: Türkçe)
     * @return Tanınan metin veya null
     */
    suspend fun getVoiceInput(
        context: Context,
        prompt: String = "Konuşun...",
        language: String = "tr-TR"
    ): String? = suspendCancellableCoroutine { continuation ->

        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            continuation.resume(null)
            return@suspendCancellableCoroutine
        }

        val speechRecognizer = SpeechRecognizer.createSpeechRecognizer(context)

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, language)
            putExtra(RecognizerIntent.EXTRA_PROMPT, prompt)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }

        speechRecognizer.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {}

            override fun onBeginningOfSpeech() {}

            override fun onRmsChanged(rmsdB: Float) {}

            override fun onBufferReceived(buffer: ByteArray?) {}

            override fun onEndOfSpeech() {}

            override fun onError(error: Int) {
                speechRecognizer.destroy()
                continuation.resume(null)
            }

            override fun onResults(results: Bundle?) {
                val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                val text = matches?.firstOrNull()
                speechRecognizer.destroy()
                continuation.resume(text)
            }

            override fun onPartialResults(partialResults: Bundle?) {}

            override fun onEvent(eventType: Int, params: Bundle?) {}
        })

        continuation.invokeOnCancellation {
            speechRecognizer.cancel()
            speechRecognizer.destroy()
        }

        speechRecognizer.startListening(intent)
    }

    /**
     * Sesli girdi aktivitesi başlatır (alternatif yöntem)
     * Intent ile sistem arayüzünü kullanır
     */
    fun createVoiceInputIntent(
        prompt: String = "Konuşun...",
        language: String = "tr-TR"
    ): Intent {
        return Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, language)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, language)
            putExtra(RecognizerIntent.EXTRA_ONLY_RETURN_LANGUAGE_PREFERENCE, language)
            putExtra(RecognizerIntent.EXTRA_PROMPT, prompt)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }
    }

    /**
     * Cihazda ses tanıma desteği var mı?
     */
    fun isVoiceInputAvailable(context: Context): Boolean {
        return SpeechRecognizer.isRecognitionAvailable(context)
    }
}
