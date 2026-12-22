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
    companion object {
        var croppedResult: Triple<String, Bitmap, String>? = null
    }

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
    private val drawRe = Regex("\\[\\[DRAW:([^\\]]+)\\]\\]")
    private val mapRe = Regex("\\[\\[MINDMAP:([^\\]]+)\\]\\]")

    private val reqMultiImg = 71
    private val reqVoice = 72
    private val reqCamera = 73
    private val reqPdf = 74
    private val reqCamPerm = 75
    private val reqCrop = 76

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

        findViewById<Button>(R.id.btnLive).setOnClickListener { showLiveMenu() }
        findViewById<Button>(R.id.btnSettings).setOnClickListener { startActivity(Intent(this, SettingsActivity::class.java)) }
        findViewById<Button>(R.id.btnHistory).setOnClickListener { showToolsMenu() }
        findViewById<Button>(R.id.btnPast).setOnClickListener { showHistoryDialog() }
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
        if (Store.pinHash(this).isNotEmpty() && !LockActivity.unlockedThisSession) {
            startActivity(Intent(this, LockActivity::class.java))
            return
        }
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

    private fun showLiveMenu() {
        if (!hasKey()) { startActivity(Intent(this, KeyGuideActivity::class.java)); return }
        val opts = arrayOf("🎙️ Serbest Canlı Sesli Sohbet", "🎓 Sesli Sözlü Sınavı (5 Soru + Not)")
        AlertDialog.Builder(this)
            .setTitle("Kavra Live Sesli Mod")
            .setItems(opts) { _, which ->
                startActivity(Intent(this, LiveActivity::class.java).putExtra("oral_exam", which == 1))
            }
            .show()
    }

    private fun startTimedMock() {
        val et = EditText(this).apply { hint = "Deneme Konusu / Dersi (örn: LGS Matematik, TYT Fizik)" }
        AlertDialog.Builder(this)
            .setTitle("⏱️ Süreli Deneme (7.5 Dk · 3Y 1D Net)")
            .setView(et)
            .setPositiveButton("Sınavı Başlat") { _, _ ->
                val t = et.text.toString().trim().ifEmpty { "Genel Kültür ve Mantık" }
                startActivity(Intent(this, QuizActivity::class.java).putExtra("topic", t).putExtra("timed", true))
            }
            .setNegativeButton("İptal", null)
            .show()
    }

    private fun showToolsMenu() {
        val opts = arrayOf(
            "🏆 Günlük Görevler, Rozetler & Sınav Sayacı",
            "📋 MEB Açık Uçlu Sınav Senaryosu",
            "⏱️ Süreli Deneme Simülatörü (Net Hesaplı)",
            "🇬🇧 İngilizce Kelime & Telaffuz Koçu",
            "📚 Çevrimdışı Formül & Kavram Cep Kitabı",
            "📓 Akıllı Hata Defteri (${MistakeStore.getAll(this).size})",
            "📅 Akıllı Ders Planlayıcı",
            "🧮 Bilimsel Hesap Makinesi",
            "⏱️ 25 Dk Odak Sayacı (Pomodoro)",
            "📜 Kayıtlı Sohbet Geçmişi"
        )
        AlertDialog.Builder(this)
            .setTitle("Kavra Süper Araçlar")
            .setItems(opts) { _, which ->
                when (which) {
                    0 -> DailyHub.show(this) { updateLevel() }
                    1 -> sendMsg("MEB tarzı açık uçlu bir sınav senaryosu hazırla. Önce hangi ders ve sınıf olduğunu sor.")
                    2 -> startTimedMock()
                    3 -> sendMsg("Benimle İngilizce Kelime ve Telaffuz Koçu modunda çalış. Bana seviyeme uygun 1 İngilizce kelime ve örnek cümle ver, okunuşunu yaz ve benden bu kelimeyi cümle içinde kullanmamı iste (mikrofonla söyleyeceğim).")
                    4 -> FormulaLibrary.show(this)
                    5 -> startActivity(Intent(this, MistakeBookActivity::class.java))
                    6 -> startActivity(Intent(this, PlannerActivity::class.java))
                    7 -> CalcDialog.show(this) { msg -> sendMsg(msg, false) }
                    8 -> PomodoroTimer.show(this) { updateLevel() }
                    9 -> showHistoryDialog()
                }
            }
            .show()
    }

    private fun shown(t: String): String = t.replace(mediaRe, "📎 ").trim()

    private fun updateLevel() {
        val badge = "${Store.rank(this)} · ${Store.xp(this)} XP · 🔥${Store.streak(this)}"
        level.text = when {
            !Store.decoyActive && Hw.boss(this) -> "👑 Patron Modu · $badge"
            !Store.decoyActive && Hw.on(this) -> "📚 Ödev Modu · $badge"
            else -> "${Store.age(this)} yaş · $badge"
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
                val iv = ImageView(this)
                iv.setImageBitmap(item.thumb)
                iv.scaleType = ImageView.ScaleType.CENTER_CROP
                val lp = LinearLayout.LayoutParams((54 * d).toInt(), (54 * d).toInt())
                lp.rightMargin = (8 * d).toInt()
                previewContainer.addView(iv, lp)
            } else {
                val badge = TextView(this)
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
        val opts = arrayOf("✂️ Soruyu Kırp & Odakla (Galeri)", "📸 Kamerayla Soru Çek & Kırp", "🖼️ Çoklu Fotoğraf Seç", "📄 PDF Belgesi Ekle")
        AlertDialog.Builder(this)
            .setTitle("Görsel veya Belge Ekle")
            .setItems(opts) { _, which ->
                when (which) {
                    0 -> pickCropPhoto()
                    1 -> openCamera()
                    2 -> pickMultiPhoto()
                    3 -> pickPdf()
                }
            }
            .show()
    }

    private fun pickCropPhoto() {
        val i = Intent(Intent.ACTION_GET_CONTENT).apply { type = "image/*"; addCategory(Intent.CATEGORY_OPENABLE) }
        runCatching { startActivityForResult(i, reqCrop) }
    }    private fun pickMultiPhoto() {
        val i = Intent(Intent.ACTION_GET_CONTENT).apply {
            type = "image/*"
            putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true)
            addCategory(Intent.CATEGORY_OPENABLE)
        }
        runCatching { startActivityForResult(Intent.createChooser(i, "Fotoğrafları seç"), reqMultiImg) }
    }

    private fun openCamera() {
        if (checkSelfPermission(Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.CAMERA), reqCamPerm)
            return
        }
        runCatching { startActivityForResult(Intent(MediaStore.ACTION_IMAGE_CAPTURE), reqCamera) }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == reqCamPerm && grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            openCamera()
        }
    }

    private fun pickPdf() {
        val i = Intent(Intent.ACTION_GET_CONTENT).apply { type = "application/pdf"; addCategory(Intent.CATEGORY_OPENABLE) }
        runCatching { startActivityForResult(i, reqPdf) }
    }

    private fun startVoiceInput() {
        if (busy) return
        val i = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "tr-TR")
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Kavra seni dinliyor…")
        }
        runCatching { startActivityForResult(i, reqVoice) }
    }

    private fun speakText(raw: String) {
        if (!ttsReady) return
        if (tts?.isSpeaking == true) { tts?.stop(); return }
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
        val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val pad = (16 * d).toInt(); box.setPadding(pad, pad, pad, pad)
        box.background = GradientDrawable().apply { setColor(0xFFFFFFFF.toInt()); cornerRadius = 20 * d; setStroke(1, 0xFFDDE2EA.toInt()) }

        val title = TextView(this).apply {
            text = "Merhaba, ben Kavra 👋"; textSize = 21f; setTypeface(null, Typeface.BOLD); setTextColor(0xFF1E3A8A.toInt())
        }
        val sub = TextView(this).apply {
            text = "Seviye: ${Store.age(this@MainActivity)} yaş · ${Store.rank(this@MainActivity)} (${Store.xp(this@MainActivity)} XP)\n" +
                "Soldaki 📎 ile soru kırpıp 3 farklı modda çalışabilir, 'Geçmiş' menüsünden Hata Defteri ve Hesap Makinesine ulaşabilirsin."
            textSize = 14f; setTextColor(0xFF4B5563.toInt()); setPadding(0, (6 * d).toInt(), 0, (6 * d).toInt())
        }
        box.addView(title)
        box.addView(sub)

        val ph = (14 * d).toInt(); val pv = (9 * d).toInt()
        val starters = listOf(
            "Kesirleri görsel şekille öğret",
            "Pisagor teoremini üçgen çizerek anlat",
            "Zihin haritası ile hücre organelleri",
            "Kesirler konusunda beni ölç",
            "15 yaş seviyesine çık"
        )
        for (c in starters) {
            val chip = TextView(this).apply {
                text = c; textSize = 14f; setTextColor(0xFF1E3A8A.toInt())
                setBackgroundResource(R.drawable.bg_chip); setPadding(ph, pv, ph, pv); setOnClickListener { sendMsg(c) }
            }
            val lp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = (7 * d).toInt() }
            box.addView(chip, lp)
        }
        val lp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        val m = (6 * d).toInt(); lp.setMargins(m, m, m, m)
        chat.addView(box, lp); welcome = box
        AnimHelper.slideFadeIn(box)
    }

    private fun addImageBubble(bmp: Bitmap) {
        val d = resources.displayMetrics.density
        val iv = ImageView(this).apply {
            setImageBitmap(bmp); adjustViewBounds = true; maxWidth = (180 * d).toInt(); scaleType = ImageView.ScaleType.FIT_CENTER
        }
        val lp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        val m = (5 * d).toInt(); lp.setMargins(m, m, m, m); lp.gravity = Gravity.END
        chat.addView(iv, lp)
        AnimHelper.slideFadeIn(iv)
        scroll.post { scroll.fullScroll(View.FOCUS_DOWN) }
    }

    private fun addBubble(rawText: String, mine: Boolean): TextView {
        val d = resources.displayMetrics.density
        val m = (5 * d).toInt()

        val drawMatch = drawRe.find(rawText)
        val mapMatch = mapRe.find(rawText)
        val cleanText = rawText
            .replace(drawRe, "")
            .replace(mapRe, "")
            .replace("**", "")
            .replace(Regex("(?m)^\\s*\\* "), "• ")
            .trim()

        val tv = TextView(this).apply {
            text = cleanText.ifEmpty { "Görsel şema hazırlandı:" }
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
        lp.setMargins(m, m, m, m); lp.gravity = if (mine) Gravity.END else Gravity.START
        chat.addView(tv, lp)
        AnimHelper.slideFadeIn(tv)

        if (!mine && drawMatch != null) {
            val wb = WhiteboardView(this, drawMatch.groupValues[1])
            val wlp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            wlp.setMargins(m, m, m, m)
            chat.addView(wb, wlp)
            AnimHelper.slideFadeIn(wb)
        }

        if (!mine && mapMatch != null) {
            val mm = MindMapView(this, mapMatch.groupValues[1])
            val mlp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            mlp.setMargins(m, m, m, m)
            chat.addView(mm, mlp)
            AnimHelper.slideFadeIn(mm)
        }

        if (!mine && !rawText.startsWith("⚠") && rawText != "Kavra düşünüyor…") {
            val listenBtn = TextView(this).apply {
                text = "🔊 Dinle / Durdur"; textSize = 12f; setTextColor(0xFF2563EB.toInt())
                setPadding((10 * d).toInt(), (2 * d).toInt(), (10 * d).toInt(), (6 * d).toInt())
                setOnClickListener { speakText(tv.text.toString()) }
            }
            val blp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            blp.leftMargin = m; blp.gravity = Gravity.START
            chat.addView(listenBtn, blp)
        }
        scroll.post { scroll.fullScroll(View.FOCUS_DOWN) }
        return tv
    }    private fun showHistoryDialog() {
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
                    .setPositiveButton("Sil") { _, _ -> ChatHistory.deleteSession(this, target.id) }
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
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val ph = (13 * d).toInt(); val pv = (8 * d).toInt()
        val items = listOf(
            "📖 Konuyu Baştan Öğret" to { sendMsg("Bu konuyu hiç bilmiyormuşum gibi en temelden başlayarak adım adım baştan öğret. Her adımda bana tek bir mini soru sor.") },
            "💡 Daha basit anlat" to { sendMsg("Bunu daha basit anlat") },
            "🎓 Bana Öğrettir (Feynman)" to { sendMsg("Şimdi rolleri değişelim: sen hiçbir şey bilmeyen meraklı bir öğrenci ol, ben sana bu konuyu kendi cümlelerimle anlatayım. Eksiklerimi soru sorarak bul.") },
            "⚔️ Beni İkna Et (Münazara)" to { sendMsg("Bu konuyla ilgili bilerek hatalı veya eksik bir karşıt görüş savun; ben de bilimsel/mantıksal kanıtlarla seni ikna etmeye çalışayım.") },
            "🏰 Hafıza Sarayı (Kodla)" to { sendMsg("Bu konudaki en önemli bilgileri unutmamam için bana eğlenceli bir hikâye, tekerleme veya akrostiş şifre üret.") },
            "🧠 Zihin Haritası Çiz" to { sendMsg("Bu konuyu [[MINDMAP:...]] formatında ana başlık ve alt dallara ayırarak zihin haritası çıkar.") },
            "🎯 Beni ölç" to { sendMsg("Beni bu konuda ölç") },
            "🃏 Kart yap" to { openCards() }
        )
        for ((label, action) in items) {
            val chip = TextView(this).apply {
                text = label; textSize = 13f; setTextColor(0xFF1E3A8A.toInt())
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

        if (pendingItems.isEmpty() && Codes.isTrollCode(t)) {
            input.setText("")
            TrollOverlay.trigger(this) { speakText(it) }
            return
        }
        if (pendingItems.isEmpty() && Codes.isHwCode(t)) { input.setText(""); toggleHw(); return }
        if (pendingItems.isEmpty() && Codes.isBossCode(t)) { input.setText(""); toggleBoss(); return }
        if (!hasKey()) { startActivity(Intent(this, KeyGuideActivity::class.java)); return }

        val boss = !Store.decoyActive && Hw.boss(this)
        val hw = !Store.decoyActive && Hw.on(this)

        if (!boss && Brain.isCheatingAttempt(t)) {
            input.setText(""); hideWelcome()
            addBubble(t, true)
            addBubble("⚠️ Uyarı: Kavra AI sınavlarda kopya çekme taktikleri veya yöntemleri paylaşmaz. Konuyu gerçekten öğrenmek istersen adım adım anlatabilirim!", false)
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
                    if (!Store.decoyActive) ChatHistory.saveSession(this, sessionId, history)
                    Store.addXp(this, 5)
                    updateLevel()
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
        if (now) addBubble("📚 Sınırsız Ödev Modu açıldı. Kapatmak için şifreyi tekrar yaz.", false)
        else { Toast.makeText(this, "Ödev modu kapandı", Toast.LENGTH_SHORT).show(); showWelcome() }
    }

    private fun toggleBoss() {
        val now = !Hw.boss(this)
        Hw.setBoss(this, now)
        history.clear(); Store.clearChat(this); ImageStore.clear(); clearPending(); resetViews(); updateLevel()
        if (now) addBubble("👑 Hoş geldin Ömer Faruk Danış! Patron Özel Modu aktif.", false)
        else { Toast.makeText(this, "Patron modu kapandi", Toast.LENGTH_SHORT).show(); showWelcome() }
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
            addBubble("Hangi konuda ölçeyim? Örneğin: Kesirler konusunda beni ölç.", false)
            return
        }
        addBubble("Tamam, seni ölçüyorum. 5 kısa soru hazırlıyorum… 🎯", false)
        val ctx = history.takeLast(8).joinToString("\n") {
            (if (it.first == "user") "Öğrenci: " else "Kavra: ") + shown(it.second).take(500)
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
            reqCrop -> {
                val uri = data.data ?: return
                startActivityForResult(Intent(this, CropActivity::class.java).putExtra("uri", uri.toString()), 77)
            }
            77 -> {
                val res = croppedResult ?: return
                croppedResult = null
                if (res.third == "__QUIZ_FROM_IMAGE__") {
                    val id = UUID.randomUUID().toString().replace("-", "").take(12)
                    ImageStore.put(MediaAttachment(id, "image/jpeg", res.first, "Test Görseli"))
                    startActivity(Intent(this, QuizActivity::class.java).putExtra("topic", "Görsel Konu Testi").putExtra("media_id", id))
                    return
                }
                pendingItems.add(PendingItem("image/jpeg", res.first, res.second, "Kırpılan Soru"))
                renderPreviews()
                if (res.third.isNotEmpty()) sendMsg(res.third, false)
            }
            reqCamera -> {
                val bmp = data.extras?.get("data") as? Bitmap ?: return
                CropActivity.tempBitmap = bmp
                startActivityForResult(Intent(this, CropActivity::class.java), 77)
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
