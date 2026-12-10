package com.hye.presentation.manager

import android.annotation.SuppressLint
import android.content.Context
import android.speech.tts.TextToSpeech
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TTSManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private var tts: TextToSpeech? = null
    private var isReady = false  // TTS 초기화 완료 상태를 추적


    fun initTTS(onInitComplete: () -> Unit = {}) {
        if (tts != null) {
            if (isReady) onInitComplete()
            return
        }
        tts = TextToSpeech(context) { status ->
            val result = tts?.setLanguage(Locale.KOREA)
            isReady = status == TextToSpeech.SUCCESS &&
                    result != TextToSpeech.LANG_MISSING_DATA &&
                    result != TextToSpeech.LANG_NOT_SUPPORTED
            if (isReady) {
                tts?.setSpeechRate(0.8f)
                onInitComplete()
            }
        }
    }

    fun readText(text: String) {
        if (isReady) tts?.speak(text, TextToSpeech.QUEUE_ADD, null, null)
    }

    fun pause() { tts?.stop() }

    fun release() {
        tts?.stop()
        tts?.shutdown()
        tts = null        // 다시 init 가능하도록
        isReady = false
    }
}

