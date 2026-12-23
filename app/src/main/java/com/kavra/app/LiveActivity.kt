package com.kavra.app

import android.Manifest
import android.animation.ObjectAnimator
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.view.WindowManager
import android.widget.Button
import android.widget.TextView
import java.util.Locale
import java.util.UUID

class LiveActivity : Activity() {
    private lateinit var tvStatus: TextView
    private lateinit var tvUser: TextView
    private lateinit var tvAi: TextView
    private lateinit var btnAction: Button
    private var sr: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var active = true
    private var listening = false
    private var pulseAnim: ObjectAnimator? = null
    private var oralExamMode = false
    private val liveHistory = ArrayList<Pair<String, String>>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Store.screenShield(this)) {
            window.setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE)
        }
        setContentView(R.layout.activity_live)
        tvStatus = findViewById(R.id.tvLiveStatus)
        tvUser = findViewById(R.id.tvUserHeard)
        tvAi = findViewById(R.id.tvAiSpoken)
        btnAction = findViewById(R.id.btnLiveAction)
        oralExamMode = intent.getBooleanExtra("oral_exam", false)

        pulseAnim = AnimHelper.startPulse(tvStatus)

        findViewById<Button>(R.id.btnLiveClose).setOnClickListener { finish() }
        btnAction.setOnClickListener {
            stopSpeaking()
            startListening()
        }

        liveHistory.addAll(Store.chat(this).takeLast(10))

        tts = TextToSpeech(this) { status ->
            if (status == TextToSpeech.SUCCESS) {
                Voice.setup(tts)
                tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {}
                    override fun onDone(utteranceId: String?) {
                        runOnUiThread { if (active) startListening() }
                    }
                    override fun onError(utteranceId: String?) {
                        runOnUiThread { if (active) startListening() }
                    }
                })
                ttsReady = true
                if (oralExamMode) {
                    val intro = "Sözlü sınavı başladı! Hangi dersten ve konudan sözlü olmak istersin?"
                    tvAi.text = intro
                    speakOut(intro)
                } else {
                    checkPermissionAndStart()
                }
            }
        }
    }

    private fun checkPermissionAndStart() {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), 99)
        } else {
            initRecognizer()
            startListening()
        }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 99 && grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            initRecognizer()
            startListening()
        } else {
            tvStatus.text = "Mikrofon izni verilmedi."
        }
    }

    private fun initRecognizer() {
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            tvStatus.text = "Bu cihazda ses tanıma servisi bulunamadı."
            return
        }
        sr?.destroy()
        sr = SpeechRecognizer.createSpeechRecognizer(this)
        sr?.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                listening = true
                tvStatus.text = if (oralExamMode) "🎓 Sözlü Sınavı: Seni dinliyorum…" else "🟢 Seni dinliyorum, konuş…"
                btnAction.text = "Dinleniyor…"
            }
            override fun onBeginningOfSpeech() {
                tvStatus.text = "🎙️ Ses algılandı…"
            }
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {
                listening = false
                tvStatus.text = "⏳ Düşünüyorum…"
            }
            override fun onError(error: Int) {
                listening = false
                tvStatus.text = "Tekrar dinlemek için dokun"
                btnAction.text = "Konuş"
            }
            override fun onResults(results: Bundle?) {
                listening = false
                val spoken = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()?.trim()
                if (!spoken.isNullOrEmpty()) {
                    handleSpoken(spoken)
                } else if (active) {
                    startListening()
                }
            }
            override fun onPartialResults(partialResults: Bundle?) {
                val p = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                if (!p.isNullOrEmpty()) tvUser.text = "Sen: $p"
            }
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
    }

    private fun startListening() {
        if (!active || listening) return
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            checkPermissionAndStart()
            return
        }
        if (sr == null) initRecognizer()
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "tr-TR")
        intent.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
        runCatching { sr?.startListening(intent) }
    }

    private fun handleSpoken(text: String) {
        tvUser.text = "Sen: $text"
        if (Brain.isCheatingAttempt(text)) {
            val warn = "Sınavda kopya çekme yöntemleri konusunda yardımcı olamam. İstersen konuyu birlikte hızlıca çalışabiliriz."
            tvAi.text = warn
            speakOut(warn)
            return
        }
        tvStatus.text = "🧠 Kavra cevap hazırlıyor…"
        liveHistory.add("user" to text)
        val extra = if (oralExamMode) {
            "\nŞu an SESLİ SÖZLÜ SINAVI yapıyorsun. Öğrenciyi tahtaya kaldırmış gibi tek seferde 1 kısa sözlü sorusu sor, cevabını kısaca değerlendir ve 5. sorunun sonunda 100 üzerinden sözlü notu ver."
        } else {
            "\nCanlı sesli konuşma modundasın. Kısa, doğal ve akıcı cümlelerle konuş (en fazla 3-4 cümle)."
        }
        val sys = Brain.system(this) + extra
        val snap = ArrayList(liveHistory.takeLast(12))
        Thread {
            val res = runCatching { Gemini.chat(this, sys, snap) }
            runOnUiThread {
                if (!active) return@runOnUiThread
                res.onSuccess { ans ->
                    liveHistory.add("model" to ans)
                    Store.saveChat(this, liveHistory)
                    Store.addXp(this, 5)
                    tvAi.text = ans
                    speakOut(ans)
                }.onFailure {
                    tvStatus.text = "✖ " + Gemini.friendly(it)
                    btnAction.text = "Tekrar Dene"
                }
            }
        }.start()
    }

    private var player: android.media.MediaPlayer? = null
    private var turn = 0

    private fun stopSpeaking() {
        turn++
        player?.release()
        player = null
        tts?.stop()
    }

    private fun speakOut(raw: String) {
        val clean = Voice.clean(raw)
        stopSpeaking()
        val mine = turn
        Thread {
            val wav = GeminiTts.synth(this, clean)
            runOnUiThread {
                if (mine != turn || isDestroyed) return@runOnUiThread
                val ok = wav != null && runCatching {
                    player = android.media.MediaPlayer().apply {
                        setDataSource(wav.path)
                        setOnCompletionListener { if (active) startListening() }
                        prepare()
                        start()
                    }
                }.isSuccess
                // Gemini sesi alinamazsa telefonun sesi kullanilir
                if (!ok && ttsReady) tts?.speak(clean, TextToSpeech.QUEUE_FLUSH, null, UUID.randomUUID().toString())
            }
        }.start()
    }

    override fun onDestroy() {
        active = false
        pulseAnim?.cancel()
        sr?.destroy()
        stopSpeaking()
        tts?.shutdown()
        super.onDestroy()
    }
}
