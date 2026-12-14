package com.kavra.app

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.Button
import android.widget.EditText
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import java.util.Locale
import java.util.UUID

class MainActivity : Activity() {
    private lateinit var chat: LinearLayout
    private lateinit var scroll: ScrollView
    private lateinit var input: EditText
    private lateinit var send: Button
    private lateinit var level: TextView
    private lateinit var previewBar: View
    private lateinit var previewContainer: LinearLayout

    private val history = ArrayList<Pair<String, String>>()
    private val phrases = listOf("Bunu daha basit anlat", "Bir örnek verir misin?", "Beni bu konuda ölç")
    private val mediaRe = Regex("\\[\\[media:([A-Za-z0-9]+)\\]\\]")

    private val reqMultiImg = 71
    private val reqVoice = 72
    private val reqCamera = 73
    private val reqPdf = 74
    private val reqCamPerm = 75

    private var tts: TextToSpeech? = null
    private var ttsReady = false

    private data class PendingItem(val mimeType: String, val b64: String, val thumb: Bitmap?, val label: String)
    private val pendingItems = ArrayList<PendingItem>()

    private var welcome: View? = null
    private var typing: View? = null
    private var actions: View? = null
    private var busy = false
    private var sessionId = UUID.randomUUID().toString()
    private var asked = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Store.screenShield(this)) {
            window.setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE)
        }
        setContentView(R.layout.activity_main)
        chat = findViewById(R.id.chat)
        scroll = findViewById(R.id.scroll)
        input = findViewById(R.id.input)
        send = findViewById(R.id.send)
        level = findViewById(R.id.level)
        previewBar = findViewById(R.id.previewBar)
        previewContainer = findViewById(R.id.previewContainer)

        findViewById<Button>(R.id.btnLive).setOnClickListener {
            if (!hasKey()) startActivity(Intent(this, KeyGuideActivity::class.java))
            else startActivity(Intent(this, LiveActivity::class.java))
        }
        findViewById<Button>(R.id.btnSettings).setOnClickListener { startActivity(Intent(this, SettingsActivity::class.java)) }
        findViewById<Button>(R.id.btnHistory).setOnClickListener { showHistoryDialog() }
        findViewById<Button>(R.id.btnNew).setOnClickListener { newChat() }
        findViewById<Button>(R.id.btnCards).setOnClickListener { startActivity(Intent(this, DecksActivity::class.java)) }
        findViewById<Button>(R.id.btnAttach).setOnClickListener { showAttachMenu() }
        findViewById<Button>(R.id.btnMic).setOnClickListener { startVoiceInput() }
        findViewById<Button>(R.id.btnRemoveImg).setOnClickListener { clearPending() }
        send.setOnClickListener { sendMsg(input.text.toString()) }

        tts = TextToSpeech(this) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val res = tts?.setLanguage(Locale("tr", "TR"))
                ttsReady = res != TextToSpeech.LANG_MISSING_DATA && res != TextToSpeech.LANG_NOT_SUPPORTED
            }
        }

        history.addAll(Store.chat(this))
        for ((r, t) in history) addBubble(shown(t), r == "user")
        if (history.isNotEmpty() && history.last().first == "model" && !Hw.on(this) && !Hw.boss(this)) addActions()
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

    private fun shown(t: String): String = t.replace(mediaRe, "📎 ").trim()

    private fun updateLevel() {
        level.text = when {
            Hw.boss(this) -> "👑 Patron Özel Modu · Sınırsız Tam Erişim"
            Hw.on(this) -> "📚 Ödev Modu · Sınırsız"
            else -> "${Store.age(this)} yaş seviyesinde anlatıyorum"
        }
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
        pendingItems.clear()
        previewContainer.removeAllViews()
        previewBar.visibility = View.GONE
    }

    private fun renderPreviews() {
        previewContainer.removeAllViews()
        if (pendingItems.isEmpty()) {
            previewBar.visibility = View.GONE
            return
        }
        previewBar.visibility = View.VISIBLE
        val d = resources.displayMetrics.density
        for (item in pendingItems) {
            if (item.thumb != null) {
                val iv = ImageView(this@MainActivity)
                iv.setImageBitmap(item.thumb)
                iv.scaleType = ImageView.ScaleType.CENTER_CROP
                val lp = LinearLayout.LayoutParams((54 * d).toInt(), (54 * d).toInt())
                lp.rightMargin = (8 * d).toInt()
                previewContainer.addView(iv, lp)
            } else {
                val badge = TextView(this@MainActivity)
                badge.text = "📄 ${item.label.take(18)}"
                badge.textSize = 13f
                badge.setTextColor(0xFF1E3A8A.toInt())
                badge.setBackgroundResource(R.drawable.bg_chip)
                val p = (10 * d).toInt()
                badge.setPadding(p, p, p, p)
                val lp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)
                lp.rightMargin = (8 * d).toInt()
                previewContainer.addView(badge, lp)
            }
        }
    }

    private fun showAttachMenu() {
        val opts = arrayOf("🖼️ Çoklu Fotoğraf Seç", "📸 Kamerayla Soru Çek", "📄 PDF Belgesi Ekle")
        AlertDialog.Builder(this)
            .setTitle("Dosya veya Görsel Ekle")
            .setItems(opts) { _, which ->
                when (which) {
                    0 -> pickMultiPhoto()
                    1 -> openCamera()
                    2 -> pickPdf()
                }
            }
            .show()
    }

    private fun pickMultiPhoto() {
        val i = Intent(Intent.ACTION_GET_CONTENT)
        i.type = "image/*"
        i.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true)
        i.addCategory(Intent.CATEGORY_OPENABLE)
        runCatching { startActivityForResult(Intent.createChooser(i, "Fotoğrafları seç"), reqMultiImg) }
            .onFailure { addBubble("⚠ Fotoğraf seçici açılamadı.", false) }
    }

    private fun openCamera() {
        if (checkSelfPermission(Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.CAMERA), reqCamPerm)
            return
        }
        val i = Intent(MediaStore.ACTION_IMAGE_CAPTURE)
        runCatching { startActivityForResult(i, reqCamera) }
            .onFailure { Toast.makeText(this, "Kamera açılamadı.", Toast.LENGTH_SHORT).show() }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == reqCamPerm && grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            openCamera()
        }
    }

    private fun pickPdf() {
        val i = Intent(Intent.ACTION_GET_CONTENT)
        i.type = "application/pdf"
        i.addCategory(Intent.CATEGORY_OPENABLE)
        runCatching { startActivityForResult(i, reqPdf) }
            .onFailure { addBubble("⚠ PDF seçici açılamadı.", false) }
    }

    private fun startVoiceInput() {
        if (busy) return
        val i = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "tr-TR")
        i.putExtra(RecognizerIntent.EXTRA_PROMPT, "Kavra seni dinliyor…")
        runCatching { startActivityForResult(i, reqVoice) }
            .onFailure { Toast.makeText(this, "Sesli yazma desteklenmiyor.", Toast.LENGTH_SHORT).show() }
    }

    private fun speakText(raw: String) {
        if (!ttsReady) {
            Toast.makeText(this, "Sesli okuma motoru hazır değil.", Toast.LENGTH_SHORT).show()
            return
        }
        if (tts?.isSpeaking == true) {
            tts?.stop()
            return
        }
        val clean = raw.replace(Regex("[#*•📷📄📎]"), " ").trim()
        tts?.speak(clean, TextToSpeech.QUEUE_FLUSH, null, UUID.randomUUID().toString())
    }

    override fun onDestroy() {
        tts?.stop()
        tts?.shutdown()
        super.onDestroy()
    }
    private fun showWelcome() {
        val d = resources.displayMetrics.density
        val box = LinearLayout(this@MainActivity).apply { orientation = LinearLayout.VERTICAL }
        val pad = (16 * d).toInt(); box.setPadding(pad, pad, pad, pad)
        box.background = GradientDrawable().apply { setColor(0xFFFFFFFF.toInt()); cornerRadius = 20 * d; setStroke(1, 0xFFDDE2EA.toInt()) }

        val title = TextView(this@MainActivity).apply {
            text = "Merhaba, ben Kavra 👋"; textSize = 22f; setTypeface(null, Typeface.BOLD); setTextColor(0xFF1E3A8A.toInt())
        }
        box.addView(title)

        val sub = TextView(this@MainActivity).apply {
            text = "Şu an ${Store.age(this@MainActivity)} yaş seviyesinde anlatıyorum. Soldaki 📎 simgesinden çoklu fotoğraf, kamera veya PDF ekleyebilir; üstteki Live butonundan sesli sohbet başlatabilirsin."
            textSize = 15f; setTextColor(0xFF4B5563.toInt()); setPadding(0, (6 * d).toInt(), 0, (6 * d).toInt())
        }
        box.addView(sub)

        val ph = (14 * d).toInt(); val pv = (10 * d).toInt()
        for (c in listOf("Kesirleri öğret", "Üslü sayılar nedir?", "3 + 4 × 2 hesap makinesine nasıl yazılır?", "Kesirler konusunda beni ölç", "15 yaş seviyesine çık")) {
            val chip = TextView(this@MainActivity).apply {
                text = c; textSize = 15f; setTextColor(0xFF1E3A8A.toInt())
                setBackgroundResource(R.drawable.bg_chip); setPadding(ph, pv, ph, pv); setOnClickListener { sendMsg(c) }
            }
            val lp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            lp.topMargin = (8 * d).toInt()
            box.addView(chip, lp)
        }

        val lp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        val m = (6 * d).toInt(); lp.setMargins(m, m, m, m)
        chat.addView(box, lp); welcome = box
    }

    private fun addImageBubble(bmp: Bitmap) {
        val d = resources.displayMetrics.density
        val iv = ImageView(this@MainActivity).apply {
            setImageBitmap(bmp); adjustViewBounds = true; maxWidth = (180 * d).toInt(); scaleType = ImageView.ScaleType.FIT_CENTER
        }
        val lp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        val m = (5 * d).toInt(); lp.setMargins(m, m, m, m); lp.gravity = Gravity.END
        chat.addView(iv, lp)
        scroll.post { scroll.fullScroll(View.FOCUS_DOWN) }
    }
    private fun addBubble(text: String, mine: Boolean): TextView {
        val d = resources.displayMetrics.density
        val tv = TextView(this@MainActivity).apply {
            this.text = text.replace("**", "").replace(Regex("(?m)^\\s*\\* "), "• ")
            textSize = 16f; setLineSpacing(0f, 1.15f); setTextIsSelectable(true)
            maxWidth = resources.displayMetrics.widthPixels * 85 / 100
            setTextColor(if (mine) 0xFFFFFFFF.toInt() else 0xFF1F2937.toInt())
            setPadding((14 * d).toInt(), (10 * d).toInt(), (14 * d).toInt(), (10 * d).toInt())
        }
        val big = 18 * d; val small = 4 * d
        tv.background = GradientDrawable().apply {
            setColor(if (mine) 0xFF2563EB.toInt() else 0xFFFFFFFF.toInt())
            if (!mine) setStroke(1, 0xFFDDE2EA.toInt())
            cornerRadii = if (mine) floatArrayOf(big, big, big, big, small, small, big, big) else floatArrayOf(big, big, big, big, big, big, small, small)
        }
        val lp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        val m = (5 * d).toInt(); lp.setMargins(m, m, m, m); lp.gravity = if (mine) Gravity.END else Gravity.START
        chat.addView(tv, lp)
        if (!mine && !text.startsWith("⚠") && text != "Kavra düşünüyor…") {
            val listenBtn = TextView(this@MainActivity).apply {
                this.text = "🔊 Dinle / Durdur"; textSize = 12f; setTextColor(0xFF2563EB.toInt())
                setPadding((10 * d).toInt(), (2 * d).toInt(), (10 * d).toInt(), (6 * d).toInt())
                setOnClickListener { speakText(tv.text.toString()) }
            }
            val blp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            blp.leftMargin = m; blp.gravity = Gravity.START
            chat.addView(listenBtn, blp)
        }
        scroll.post { scroll.fullScroll(View.FOCUS_DOWN) }
        return tv
    }

    private fun showHistoryDialog() {
        if (busy) return
        val list = ChatHistory.getAll(this)
        if (list.isEmpty()) { Toast.makeText(this, "Henüz kayıtlı sohbet geçmişi yok.", Toast.LENGTH_SHORT).show(); return }
        val labels = list.map { "${it.title}\n(${it.date})" }.toTypedArray()
        AlertDialog.Builder(this)
            .setTitle("Geçmiş Sohbetler (Silmek için basılı tut)")
            .setItems(labels) { _, which ->
                val selected = list[which]
                if (history.isNotEmpty()) ChatHistory.saveSession(this, sessionId, history)
                sessionId = selected.id; history.clear(); history.addAll(selected.messages)
                Store.saveChat(this, history); ImageStore.clear(); clearPending(); resetViews()
                for ((r, t) in history) addBubble(shown(t), r == "user")
                if (history.isNotEmpty() && history.last().first == "model" && !Hw.on(this) && !Hw.boss(this)) addActions()
            }
            .setNegativeButton("Kapat", null).show()
            .listView.setOnItemLongClickListener { _, _, pos, _ ->
                val target = list[pos]
                AlertDialog.Builder(this).setTitle("Sohbeti Sil").setMessage("Seçili sohbet silinsin mi?")
                    .setPositiveButton("Sil") { _, _ -> ChatHistory.deleteSession(this, target.id); Toast.makeText(this, "Sohbet silindi.", Toast.LENGTH_SHORT).show() }
                    .setNegativeButton("Vazgeç", null).show()
                true
            }
    }

    private fun hideWelcome() { welcome?.let { chat.removeView(it) }; welcome = null }
    private fun removeActions() { actions?.let { chat.removeView(it) }; actions = null }

    private fun addActions() {
        removeActions()
        val d = resources.displayMetrics.density
        val hs = HorizontalScrollView(this).apply { isHorizontalScrollBarEnabled = false }
        val row = LinearLayout(this@MainActivity).apply { orientation = LinearLayout.HORIZONTAL }
        val ph = (14 * d).toInt(); val pv = (8 * d).toInt()
        val items = listOf(
            "💡 Daha basit anlat" to { sendMsg("Bunu daha basit anlat") },
            "🧩 Örnek ver" to { sendMsg("Bir örnek verir misin?") },
            "🎯 Beni ölç" to { sendMsg("Beni bu konuda ölç") },
            "🃏 Kart yap" to { openCards() }
        )
        for ((label, action) in items) {
            val chip = TextView(this@MainActivity).apply {
                text = label; textSize = 14f; setTextColor(0xFF1E3A8A.toInt())
                setBackgroundResource(R.drawable.bg_chip); setPadding(ph, pv, ph, pv)
                setOnClickListener { action() }
            }
            val lp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            lp.rightMargin = (8 * d).toInt()
            row.addView(chip, lp)
        }
        hs.addView(row)
        val lp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        val m = (6 * d).toInt(); lp.setMargins(m, m, m, m)
        chat.addView(hs, lp); actions = hs
        scroll.post { scroll.fullScroll(View.FOCUS_DOWN) }
    }

    private fun sendMsg(raw: String, allowMeasure: Boolean = true) {
        val t = raw.trim()
        if (busy) return
        if (t.isEmpty() && pendingItems.isEmpty()) return

        if (pendingItems.isEmpty() && Codes.isHwCode(t)) { input.setText(""); toggleHw(); return }
        if (pendingItems.isEmpty() && Codes.isBossCode(t)) { input.setText(""); toggleBoss(); return }
        if (!hasKey()) { startActivity(Intent(this, KeyGuideActivity::class.java)); return }

        val boss = Hw.boss(this)
        val hw = Hw.on(this)

        if (!boss && Brain.isCheatingAttempt(t)) {
            input.setText(""); hideWelcome()
            addBubble(t, true)
            addBubble("⚠️ Uyarı: Kavra AI sınavlarda kopya çekme taktikleri veya yöntemleri paylaşmaz. Konuyu gerçekten öğrenmek istersen sana adım adım anlatabilirim!", false)
            return
        }

        val hasMedia = pendingItems.isNotEmpty()
        input.setText(""); hideWelcome(); removeActions()

        if (allowMeasure && !hw && !boss && !hasMedia && Measure.isMeasure(t)) { startMeasure(t); return }
        if (!hw && !boss) { Brain.detectAge(t)?.let { Store.setAge(this, it); updateLevel() } }

        val tagBuilder = StringBuilder()
        if (hasMedia) {
            for (item in pendingItems) {
                val id = UUID.randomUUID().toString().replace("-", "").take(12)
                ImageStore.put(MediaAttachment(id, item.mimeType, item.b64, item.label))
                tagBuilder.append("[[media:$id]]")
                if (item.thumb != null) addImageBubble(item.thumb)
                else addBubble("📄 Ekli PDF: ${item.label}", true)
            }
            clearPending()
        }

        val fullMsg = tagBuilder.toString() + (if (t.isEmpty()) "Ekli dosyaları incele." else t)
        if (t.isNotEmpty()) addBubble(t, true)
        history.add("user" to fullMsg)
        setBusy(true)
        typing = addBubble("Kavra düşünüyor…", false).also { it.setTypeface(null, Typeface.ITALIC) }

        val sys = when { boss -> Hw.BOSS_PROMPT; hw -> Hw.PROMPT; else -> Brain.system(this) }
        val snap = ArrayList(history.takeLast(20))
        Thread {
            val r = runCatching { Gemini.chat(this, sys, snap) }
            runOnUiThread {
                typing?.let { chat.removeView(it) }
                typing = null; setBusy(false)
                r.onSuccess {
                    history.add("model" to it)
                    Store.saveChat(this, history)
                    ChatHistory.saveSession(this, sessionId, history)
                    addBubble(it, false)
                    if (!hw && !boss) addActions()
                }.onFailure {
                    history.removeAt(history.size - 1)
                    addBubble("⚠ " + Gemini.friendly(it), false)
                }
            }
        }.start()
    }

    private fun toggleHw() {
        val now = !Hw.on(this)
        Hw.setOn(this, now)
        history.clear(); Store.clearChat(this); ImageStore.clear(); clearPending(); resetViews(); updateLevel()
        if (now) {
            addBubble("Sinirsiz Odev Modu acildi. Coklu fotograf, kamera veya PDF ekleyip gonder. Kapatmak icin sifreyi tekrar yaz.", false)
        } else {
            Toast.makeText(this, "Odev modu kapandi", Toast.LENGTH_SHORT).show()
            showWelcome()
        }
    }

    private fun toggleBoss() {
        val now = !Hw.boss(this)
        Hw.setBoss(this, now)
        history.clear(); Store.clearChat(this); ImageStore.clear(); clearPending(); resetViews(); updateLevel()
        if (now) {
            addBubble("Hos geldin Omer Faruk Danis! Patron Ozel Modu aktif. Tum kisitlamalar kaldirildi.", false)
        } else {
            Toast.makeText(this, "Patron modu kapandi", Toast.LENGTH_SHORT).show()
            showWelcome()
        }
    }

    private fun lastTopic(): String {
        for (i in history.indices.reversed()) {
            val (r, t) = history[i]
            val st = shown(t)
            if (r == "user" && st.length >= 8 && st !in phrases) return st.take(60)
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
            addBubble("Hangi konuda olceyim? Ornegin: Kesirler konusunda beni olc.", false)
            return
        }
        addBubble("Tamam, seni olcuyorum. 5 kisa soru hazirliyorum...", false)
        val ctx = history.takeLast(8).joinToString("\n") {
            (if (it.first == "user") "Ogrenci: " else "Kavra: ") + shown(it.second).take(500)
        }
        startActivity(Intent(this, QuizActivity::class.java).putExtra("topic", topic).putExtra("ctx", ctx))
    }


    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (resultCode != RESULT_OK || data == null) return
        when (requestCode) {
            reqVoice -> {
                val spoken = data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()?.trim()
                if (!spoken.isNullOrEmpty()) {
                    val cur = input.text.toString().trim()
                    input.setText(if (cur.isEmpty()) spoken else "$cur $spoken")
                    input.setSelection(input.text.length)
                }
            }
            reqCamera -> {
                val bmp = data.extras?.get("data") as? Bitmap ?: return
                Thread {
                    runCatching { Images.prepareBitmap(bmp) }.onSuccess { (b64, thumb) ->
                        runOnUiThread {
                            pendingItems.add(PendingItem("image/jpeg", b64, thumb, "Kamera"))
                            renderPreviews()
                        }
                    }
                }.start()
            }
            reqMultiImg -> {
                val uris = ArrayList<Uri>()
                data.clipData?.let { cd -> for (i in 0 until cd.itemCount) uris.add(cd.getItemAt(i).uri) }
                if (uris.isEmpty()) data.data?.let { uris.add(it) }
                if (uris.isEmpty()) return
                Thread {
                    for (uri in uris) {
                        runCatching { Images.prepare(this, uri) }.onSuccess { (b64, thumb) ->
                            runOnUiThread {
                                pendingItems.add(PendingItem("image/jpeg", b64, thumb, "Foto"))
                                renderPreviews()
                            }
                        }
                    }
                }.start()
            }
            reqPdf -> {
                val uri = data.data ?: return
                Thread {
                    runCatching { Images.preparePdf(this, uri) }.onSuccess { (b64, name) ->
                        runOnUiThread {
                            pendingItems.add(PendingItem("application/pdf", b64, null, name))
                            renderPreviews()
                        }
                    }.onFailure { e ->
                        runOnUiThread { addBubble("⚠ " + (e.message ?: "PDF okunamadi"), false) }
                    }
                }.start()
            }
        }
    }
}
