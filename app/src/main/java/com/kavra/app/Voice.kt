package com.kavra.app

import android.speech.tts.TextToSpeech
import java.util.Locale

object Voice {
    // Telefondaki en kaliteli Turkce sesi secer
    fun setup(t: TextToSpeech?) {
        if (t == null) return
        t.setLanguage(Locale("tr", "TR"))
        runCatching {
            t.voices.orEmpty()
                .filter { it.locale.language == "tr" && !it.features.contains(TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED) }
                .maxByOrNull { it.quality * 2 + (if (it.isNetworkConnectionRequired) 0 else 1) }
                ?.let { t.voice = it }
        }
        t.setSpeechRate(1.05f)
    }

    fun clean(s: String): String = s
        .replace(Regex("\\[\\[[\\s\\S]*?]]"), " ")
        .replace(Regex("[*#_`|>•]"), " ")
        .replace(Regex("\\p{So}"), " ")
        .replace(Regex("[ \\t]+"), " ")
        .trim()
}
