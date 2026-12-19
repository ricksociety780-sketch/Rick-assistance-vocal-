package com.rick.assistant

import android.content.Context
import android.speech.tts.TextToSpeech
import java.util.Locale

object Speaker {
    private var tts: TextToSpeech? = null
    private var ready = false
    fun say(ctx: Context, s: String) {
        if (tts == null) tts = TextToSpeech(ctx.applicationContext) {
            ready = it == TextToSpeech.SUCCESS
            if (ready) tts?.language = Locale.FRANCE
            if (ready) tts?.speak(s, TextToSpeech.QUEUE_FLUSH, null, "r")
        } else if (ready) tts?.speak(s, TextToSpeech.QUEUE_FLUSH, null, "r")
    }
}
