package pl.kognitest

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer

/**
 * Ciągłe rozpoznawanie mowy po polsku.
 * Systemowy SpeechRecognizer kończy nasłuch po każdej wypowiedzi (lub ciszy),
 * więc po każdym wyniku / błędzie uruchamiamy go ponownie, dopóki [stop] nie zostanie wywołane.
 * Wszystkie metody wywołuj z głównego wątku.
 */
class ContinuousRecognizer(
    context: Context,
    private val onText: (String) -> Unit,
    private val onPartial: (String) -> Unit,
    private val onListening: (Boolean) -> Unit,
    private val onFatalError: (String) -> Unit,
) {
    private val recognizer: SpeechRecognizer = SpeechRecognizer.createSpeechRecognizer(context)
    private val handler = Handler(Looper.getMainLooper())
    private var active = false

    private val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
        putExtra(RecognizerIntent.EXTRA_LANGUAGE, "pl-PL")
        putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "pl-PL")
        putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
        putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, context.packageName)
    }

    init {
        recognizer.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) = onListening(true)
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() = onListening(false)
            override fun onEvent(eventType: Int, params: Bundle?) {}

            override fun onPartialResults(partialResults: Bundle?) {
                partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()?.let(onPartial)
            }

            override fun onResults(results: Bundle?) {
                onPartial("")
                results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()?.let(onText)
                restart(150)
            }

            override fun onError(error: Int) {
                onListening(false)
                when (error) {
                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> {
                        active = false
                        onFatalError("Brak zgody na użycie mikrofonu.")
                    }
                    SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED,
                    SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE -> {
                        active = false
                        onFatalError("Rozpoznawanie mowy po polsku jest niedostępne na tym urządzeniu.")
                    }
                    // brak mowy, cisza, timeout, chwilowy błąd sieci, zajęty silnik – po prostu słuchamy dalej
                    SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> {
                        recognizer.cancel()
                        restart(400)
                    }
                    else -> restart(250)
                }
            }
        })
    }

    private fun restart(delayMs: Long) {
        handler.removeCallbacksAndMessages(null)
        if (!active) return
        handler.postDelayed({
            if (active) runCatching { recognizer.startListening(intent) }
        }, delayMs)
    }

    fun start() {
        if (active) return
        active = true
        runCatching { recognizer.startListening(intent) }
            .onFailure { onFatalError("Nie udało się uruchomić rozpoznawania mowy.") }
    }

    fun stop() {
        active = false
        handler.removeCallbacksAndMessages(null)
        runCatching { recognizer.cancel() }
        onListening(false)
        onPartial("")
    }

    fun destroy() {
        stop()
        runCatching { recognizer.destroy() }
    }
}
