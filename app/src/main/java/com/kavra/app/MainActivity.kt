package com.kavra.app

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import java.util.Locale
import android.speech.tts.TextToSpeech
import android.speech.RecognizerIntent
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import java.util.UUID

class MainActivity : Activity() {
    private lateinit var chat: LinearLayout
    private lateinit var scroll: ScrollView
    private lateinit var input: EditText
    private lateinit var send: Button
    private lateinit var level: TextView
    private lateinit var previewBar: View
    private lateinit var previewImg: ImageView
    private lateinit var previewText: TextView
    private val history = ArrayList<Pair<String, String>>()
    private val phrases = listOf("Bunu daha basit anlat", "Bir örnek verir misin?", "Beni bu konuda ölç")
    private val imgRe = Regex("\\[\\[img:[A-Za-z0-9]+\\]\\]")
    private val pick = 71
    private val voiceReq = 72
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var pendingB64: String? = null
    private var pendingThumb: Bitmap? = null
    private var welcome: View? = null
    private var typing: View? = null
    private var actions: View? = null
    private var busy = false
    private var sessionId = UUID.randomUUID().toString()
    private var asked = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        chat = findViewById(R.id.chat)
        scroll = findViewById(R.id.scroll)
        input = findViewById(R.id.input)
        send = findViewById(R.id.send)
        level = findViewById(R.id.level)
        previewBar = findViewById(R.id.previewBar)
        previewImg = findViewById(R.id.previewImg)
        previewText = findViewById(R.id.previewText)
        findViewById<Button>(R.id.btnSettings).setOnClickListener {
            startActivity(Intent(this, SettingsActivity::class.java))
        }
        findViewById<Button>(R.id.btnHistory).setOnClickListener { showHistoryDialog() }
        findViewById<Button>(R.id.btnNew).setOnClickListener { newChat() }
        findViewById<Button>(R.id.btnCards).setOnClickListener {
            startActivity(Intent(this, DecksActivity::class.java))
        }
        findViewById<Button>(R.id.btnPhoto).setOnClickListener { pickPhoto() }
        tts = TextToSpeech(this) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val res = tts?.setLanguage(Locale("tr", "TR"))
                ttsReady = res != TextToSpeech.LANG_MISSING_DATA && res != TextToSpeech.LANG_NOT_SUPPORTED
            }
        }
        findViewById<Button>(R.id.btnMic).setOnClickListener { startVoiceInput() }

        findViewById<Button>(R.id.btnRemoveImg).setOnClickListener { clearPending() }
        send.setOnClickListener { sendMsg(input.text.toString()) }
        history.addAll(Store.chat(this))
        for ((r, t) in history) addBubble(shown(t), r == "user")
        if (history.isNotEmpty() && history.last().first == "model" && !Hw.on(this)) addActions()
    }

    override fun onResume() {
        super.onResume()
        updateLevel()
        if (!busy) {
            if (history.isNotEmpty() && Store.chat(this).isEmpty()) {
                history.clear()
                resetViews()
            }
            if (history.isEmpty() && (chat.childCount == 0 || welcome != null)) {
                resetViews()
                showWelcome()
            }
        }
        if (!asked && !hasKey()) {
            asked = true
            startActivity(Intent(this, KeyGuideActivity::class.java))
        }
        Results.takePending(this)?.let { sendMsg(it, false) }
    }

    private fun shown(t: String): String = t.replace(imgRe, "📷 ").trim()

    private fun updateLevel() {
        level.text = if (Hw.on(this))
            "Ödev modu · bugün ${Hw.left(this)} hak kaldı"
        else
            "${Store.age(this)} yaş seviyesinde anlatıyorum"
    }

    private fun hasKey(): Boolean = runCatching { KeyVault.has(this) }.getOrDefault(false)

    private fun setBusy(b: Boolean) {
        busy = b
        send.isEnabled = !b
        send.alpha = if (b) 0.5f else 1f
    }

    private fun resetViews() {
        chat.removeAllViews()
        welcome = null
        typing = null
        actions = null
    }

    private fun newChat() {
        if (busy) return
        if (history.isNotEmpty()) ChatHistory.saveSession(this, sessionId, history)
        sessionId = UUID.randomUUID().toString()
        history.clear()
        Store.clearChat(this)
        ImageStore.clear()
        clearPending()
        resetViews()
        showWelcome()
    }

    private fun clearPending() {
        pendingB64 = null
        pendingThumb = null
        previewBar.visibility = View.GONE
    }

    private fun pickPhoto() {
        val i = Intent(Intent.ACTION_GET_CONTENT)
        i.type = "image/*"
        i.addCategory(Intent.CATEGORY_OPENABLE)
        runCatching { startActivityForResult(i, pick) }
            .onFailure { addBubble("⚠ Fotoğraf seçici açılamadı.", false) }
    }

    
    private fun startVoiceInput() {
        if (busy) return
        val i = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "tr-TR")
        i.putExtra(RecognizerIntent.EXTRA_PROMPT, "Kavra seni dinliyor…")
        runCatching { startActivityForResult(i, voiceReq) }
            .onFailure { Toast.makeText(this, "Bu cihazda sesli yazma desteklenmiyor.", Toast.LENGTH_SHORT).show() }
    }

    private fun speakText(raw: String) {
        if (!ttsReady) {
            Toast.makeText(this, "Sesli okuma motoru hazır değil veya Türkçe dili yüklü değil.", Toast.LENGTH_SHORT).show()
            return
        }
        if (tts?.isSpeaking == true) {
            tts?.stop()
            return
        }
        val clean = raw.replace(Regex("[#*•📷]"), " ").trim()
        tts?.speak(clean, TextToSpeech.QUEUE_FLUSH, null, UUID.randomUUID().toString())
    }

    override fun onDestroy() {
        tts?.stop()
        tts?.shutdown()
        super.onDestroy()
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == voiceReq && resultCode == RESULT_OK) {
            val matches = data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            val spoken = matches?.firstOrNull()?.trim()
            if (!spoken.isNullOrEmpty()) {
                val cur = input.text.toString().trim()
                input.setText(if (cur.isEmpty()) spoken else "$cur $spoken")
                input.setSelection(input.text.length)
            }
            return
        }
        if (requestCode != pick || resultCode != RESULT_OK) return
        val uri = data?.data ?: return
        previewBar.visibility = View.VISIBLE
        previewText.text = "Fotoğraf hazırlanıyor…"
        previewImg.setImageDrawable(null)
        Thread {
            val r = runCatching { Images.prepare(this, uri) }
            runOnUiThread {
                r.onSuccess {
                    pendingB64 = it.first
                    pendingThumb = it.second
                    previewImg.setImageBitmap(it.second)
                    previewText.text = "Fotoğraf hazır. İstersen bir not yaz, sonra gönder."
                }.onFailure {
                    clearPending()
                    addBubble("⚠ Fotoğraf okunamadı: " + (it.message ?: ""), false)
                }
            }
        }.start()
    }

    private fun toggleHw() {
        val now = !Hw.on(this)
        Hw.setOn(this, now)
        history.clear()
        Store.clearChat(this)
        ImageStore.clear()
        clearPending()
        resetViews()
        updateLevel()
        if (now) {
            addBubble(
                "🔓 Ödev modu açıldı. Bugün ${Hw.left(this)} / ${Hw.LIMIT} hakkın var. " +
                    "Kitap sayfasının, sorunun ya da ders notunun fotoğrafını gönder (soldaki 📷). " +
                    "Modu kapatmak için kodu tekrar yaz.\n\nGeliştirici: ${Hw.CREDIT}",
                false
            )
        } else {
            Toast.makeText(this, "Ödev modu kapandı", Toast.LENGTH_SHORT).show()
            showWelcome()
        }
    }

    private fun lastTopic(): String {
        for (i in history.indices.reversed()) {
            val (r, t) = history[i]
            val s = shown(t)
            if (r == "user" && s.length >= 8 && s !in phrases) return s.take(60)
        }
        return ""
    }

    private fun openCards() {
        val i = Intent(this, DecksActivity::class.java)
        val t = lastTopic()
        if (t.isNotEmpty()) i.putExtra("auto", t)
        startActivity(i)
    }

    private fun startMeasure(t: String) {
        val topic = Measure.topic(t)
        addBubble(t, true)
        if (topic.isEmpty() && history.isEmpty()) {
            addBubble("Hangi konuda ölçeyim? Örneğin: \"Kesirler konusunda beni ölç\".", false)
            return
        }
        addBubble("Tamam, seni ölçüyorum. 5 kısa soru hazırlıyorum… 🎯", false)
        val ctx = history.takeLast(8).joinToString("\n") {
            (if (it.first == "user") "Öğrenci: " else "Kavra: ") + shown(it.second).take(500)
        }
        startActivity(
            Intent(this, QuizActivity::class.java).putExtra("topic", topic).putExtra("ctx", ctx)
        )
    }

    private fun sendMsg(raw: String, allowMeasure: Boolean = true) {
        val t = raw.trim()
        if (busy) return
        if (t.isEmpty() && pendingB64 == null) return
        if (pendingB64 == null && Codes.isCode(t)) {
            input.setText("")
            toggleHw()
            return
        }
        if (!hasKey()) {
            startActivity(Intent(this, KeyGuideActivity::class.java))
            return
        }
        val hw = Hw.on(this)
        val hasImg = pendingB64 != null
        var counted = false
        if (hw && (hasImg || history.isEmpty())) {
            if (!Hw.consume(this)) {
                addBubble("Bugünlük ${Hw.LIMIT} ödev hakkın doldu. Yarın yenilenir.", false)
                return
            }
            counted = true
            updateLevel()
        }
        val wasCounted = counted
        input.setText("")
        hideWelcome()
        removeActions()
        if (allowMeasure && !hw && !hasImg && Measure.isMeasure(t)) {
            startMeasure(t)
            return
        }
        if (!hw) {
            Brain.detectAge(t)?.let {
                Store.setAge(this, it)
                updateLevel()
            }
        }
        var text = t
        val b64 = pendingB64
        val thumb = pendingThumb
        if (b64 != null) {
            val id = UUID.randomUUID().toString().replace("-", "").take(12)
            ImageStore.put(id, b64)
            text = "[[img:$id]]" + (if (t.isEmpty()) "Bu fotoğrafa bak." else t)
            if (thumb != null) addImageBubble(thumb)
            clearPending()
        }
        if (t.isNotEmpty()) addBubble(t, true)
        history.add("user" to text)
        setBusy(true)
        typing = addBubble("Kavra düşünüyor…", false).also { it.setTypeface(null, Typeface.ITALIC) }
        val sys = if (hw) Hw.PROMPT else Brain.system(this)
        val snap = ArrayList(history.takeLast(20))
        Thread {
            val r = runCatching { Gemini.chat(this, sys, snap) }
            runOnUiThread {
                typing?.let { chat.removeView(it) }
                typing = null
                setBusy(false)
                r.onSuccess {
                    history.add("model" to it)
                    Store.saveChat(this, history)
                    ChatHistory.saveSession(this, sessionId, history)
                    addBubble(it, false)
                    if (!hw) addActions()
                }.onFailure {
                    history.removeAt(history.size - 1)
                    if (wasCounted) Hw.refund(this)
                    updateLevel()
                    addBubble("⚠ " + Gemini.friendly(it), false)
                }
            }
        }.start()
    }

    private fun hideWelcome() {
        welcome?.let { chat.removeView(it) }
        welcome = null
    }

    private fun removeActions() {
        actions?.let { chat.removeView(it) }
        actions = null
    }

    private fun addActions() {
        removeActions()
        val d = resources.displayMetrics.density
        val hs = HorizontalScrollView(this)
        hs.isHorizontalScrollBarEnabled = false
        val row = LinearLayout(this)
        row.orientation = LinearLayout.HORIZONTAL
        val ph = (14 * d).toInt()
        val pv = (8 * d).toInt()
        val items = listOf<Pair<String, () -> Unit>>(
            "💡 Daha basit anlat" to { sendMsg("Bunu daha basit anlat") },
            "🧩 Örnek ver" to { sendMsg("Bir örnek verir misin?") },
            "🎯 Beni ölç" to { sendMsg("Beni bu konuda ölç") },
            "🃏 Kart yap" to { openCards() }
        )
        for ((label, action) in items) {
            val chip = TextView(this)
            chip.text = label
            chip.textSize = 14f
            chip.setTextColor(0xFF1E3A8A.toInt())
            chip.setBackgroundResource(R.drawable.bg_chip)
            chip.setPadding(ph, pv, ph, pv)
            chip.setOnClickListener { action() }
            val lp = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
            )
            lp.rightMargin = (8 * d).toInt()
            row.addView(chip, lp)
        }
        hs.addView(row)
        val lp = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        )
        val m = (6 * d).toInt()
        lp.setMargins(m, m, m, m)
        chat.addView(hs, lp)
        actions = hs
        scroll.post { scroll.fullScroll(View.FOCUS_DOWN) }
    }

    private fun showWelcome() {
        val d = resources.displayMetrics.density
        val box = LinearLayout(this)
        box.orientation = LinearLayout.VERTICAL
        val pad = (16 * d).toInt()
        box.setPadding(pad, pad, pad, pad)
        val bg = GradientDrawable()
        bg.setColor(0xFFFFFFFF.toInt())
        bg.cornerRadius = 20 * d
        bg.setStroke(1, 0xFFDDE2EA.toInt())
        box.background = bg

        val title = TextView(this)
        title.text = "Merhaba, ben Kavra 👋"
        title.textSize = 22f
        title.setTypeface(null, Typeface.BOLD)
        title.setTextColor(0xFF1E3A8A.toInt())
        box.addView(title)

        val sub = TextView(this)
        sub.text = "Şu an ${Store.age(this)} yaş seviyesinde anlatıyorum. Bir konu seç ya da kendi sorunu yaz. " +
            "Fotoğraf göndermek için soldaki 📷'ya bas. İstediğin an \"beni ölç\" yazarak kendini test edebilirsin."
        sub.textSize = 15f
        sub.setTextColor(0xFF4B5563.toInt())
        sub.setPadding(0, (6 * d).toInt(), 0, (6 * d).toInt())
        box.addView(sub)

        val ph = (14 * d).toInt()
        val pv = (10 * d).toInt()
        val items = listOf(
            "Kesirleri öğret",
            "Üslü sayılar nedir?",
            "3 + 4 × 2 hesap makinesine nasıl yazılır?",
            "Bana yeni bir problem üret",
            "Kesirler konusunda beni ölç",
            "10 yaş seviyesine çık"
        )
        for (c in items) {
            val chip = TextView(this)
            chip.text = c
            chip.textSize = 15f
            chip.setTextColor(0xFF1E3A8A.toInt())
            chip.setBackgroundResource(R.drawable.bg_chip)
            chip.setPadding(ph, pv, ph, pv)
            chip.setOnClickListener { sendMsg(c) }
            val lp = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
            )
            lp.topMargin = (8 * d).toInt()
            box.addView(chip, lp)
        }

        val credit = TextView(this)
        credit.text = "Geliştirici: ${Hw.CREDIT}"
        credit.textSize = 12f
        credit.setTextColor(0xFF9CA3AF.toInt())
        credit.setPadding(0, (12 * d).toInt(), 0, 0)
        box.addView(credit)

        val lp = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        )
        val m = (6 * d).toInt()
        lp.setMargins(m, m, m, m)
        chat.addView(box, lp)
        welcome = box
    }

    private fun addImageBubble(bmp: Bitmap) {
        val d = resources.displayMetrics.density
        val iv = ImageView(this)
        iv.setImageBitmap(bmp)
        iv.adjustViewBounds = true
        iv.maxWidth = (200 * d).toInt()
        iv.scaleType = ImageView.ScaleType.FIT_CENTER
        val lp = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
        )
        val m = (5 * d).toInt()
        lp.setMargins(m, m, m, m)
        lp.gravity = Gravity.END
        iv.layoutParams = lp
        chat.addView(iv)
        scroll.post { scroll.fullScroll(View.FOCUS_DOWN) }
    }

    private fun addBubble(text: String, mine: Boolean): TextView {
        val d = resources.displayMetrics.density
        val tv = TextView(this)
        tv.text = text.replace("**", "").replace(Regex("(?m)^\\s*\\* "), "• ")
        tv.textSize = 16f
        tv.setLineSpacing(0f, 1.15f)
        tv.setTextIsSelectable(true)
        tv.maxWidth = resources.displayMetrics.widthPixels * 85 / 100
        tv.setTextColor(if (mine) 0xFFFFFFFF.toInt() else 0xFF1F2937.toInt())
        val ph = (14 * d).toInt()
        val pv = (10 * d).toInt()
        tv.setPadding(ph, pv, ph, pv)
        val big = 18 * d
        val small = 4 * d
        val bg = GradientDrawable()
        bg.setColor(if (mine) 0xFF2563EB.toInt() else 0xFFFFFFFF.toInt())
        if (!mine) bg.setStroke(1, 0xFFDDE2EA.toInt())
        bg.cornerRadii = if (mine)
            floatArrayOf(big, big, big, big, small, small, big, big)
        else
            floatArrayOf(big, big, big, big, big, big, small, small)
        tv.background = bg
        val lp = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
        )
        val m = (5 * d).toInt()
        lp.setMargins(m, m, m, m)
        lp.gravity = if (mine) Gravity.END else Gravity.START
        tv.layoutParams = lp
        chat.addView(tv)
        if (!mine && !text.startsWith("⚠") && text != "Kavra düşünüyor…") {
            val listenBtn = TextView(this)
            listenBtn.text = "🔊 Dinle / Durdur"
            listenBtn.textSize = 12f
            listenBtn.setTextColor(0xFF2563EB.toInt())
            listenBtn.setPadding((10 * d).toInt(), (2 * d).toInt(), (10 * d).toInt(), (6 * d).toInt())
            listenBtn.setOnClickListener { speakText(tv.text.toString()) }
            val blp = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
            )
            blp.leftMargin = m
            blp.gravity = Gravity.START
            chat.addView(listenBtn, blp)
        }
        scroll.post { scroll.fullScroll(View.FOCUS_DOWN) }
        return tv
    }

    private fun showHistoryDialog() {
        if (busy) return
        val list = ChatHistory.getAll(this)
        if (list.isEmpty()) {
            Toast.makeText(this, "Henüz kayıtlı sohbet geçmişi yok.", Toast.LENGTH_SHORT).show()
            return
        }
        val labels = list.map { "${it.title}\n(${it.date})" }.toTypedArray()
        AlertDialog.Builder(this)
            .setTitle("Geçmiş Sohbetler (Silmek için basılı tut)")
            .setItems(labels) { _, which ->
                val selected = list[which]
                if (history.isNotEmpty()) ChatHistory.saveSession(this, sessionId, history)
                sessionId = selected.id
                history.clear()
                history.addAll(selected.messages)
                Store.saveChat(this, history)
                ImageStore.clear()
                clearPending()
                resetViews()
                for ((r, t) in history) addBubble(shown(t), r == "user")
                if (history.isNotEmpty() && history.last().first == "model" && !Hw.on(this)) addActions()
            }
            .setNegativeButton("Kapat", null)
            .show()
            .listView.setOnItemLongClickListener { _, _, pos, _ ->
                val target = list[pos]
                AlertDialog.Builder(this)
                    .setTitle("Sohbeti Sil")
                    .setMessage("\"${target.title}\" silinsin mi?")
                    .setPositiveButton("Sil") { _, _ ->
                        ChatHistory.deleteSession(this, target.id)
                        Toast.makeText(this, "Sohbet silindi.", Toast.LENGTH_SHORT).show()
                    }
                    .setNegativeButton("Vazgeç", null)
                    .show()
                true
            }
    }

}
