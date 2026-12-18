package com.kavra.app

import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class CropActivity : Activity() {
    companion object {
        var tempBitmap: Bitmap? = null
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val d = resources.displayMetrics.density
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#0F172A"))
        }

        val top = TextView(this).apply {
            text = "✂️ Soruyu veya Konuyu Çerçevele & Mod Seç"
            textSize = 17f
            setTextColor(Color.WHITE)
            val p = (14 * d).toInt()
            setPadding(p, p, p, p)
        }
        root.addView(top)

        val cropView = CropView(this)
        val cvLp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f)
        root.addView(cropView, cvLp)

        val uriStr = intent.getStringExtra("uri")
        val bmp = if (uriStr != null) {
            runCatching {
                contentResolver.openInputStream(Uri.parse(uriStr))?.use { BitmapFactory.decodeStream(it) }
            }.getOrNull()
        } else {
            tempBitmap
        }

        if (bmp == null) {
            finish()
            return
        }
        cropView.setBitmap(bmp)

        val btnRow = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            val p = (10 * d).toInt()
            setPadding(p, p, p, p)
        }

        fun sendWithMode(modePrompt: String) {
            val cropped = cropView.getCroppedBitmap() ?: bmp
            val (b64, thumb) = Images.prepareBitmap(cropped)
            MainActivity.croppedResult = Triple(b64, thumb, modePrompt)
            tempBitmap = null
            setResult(RESULT_OK, Intent())
            finish()
        }

        val bTeach = Button(this, null, 0, R.style.BtnPrimary).apply {
            text = "🎓 Bu Görseldeki Konuyu Sıfırdan Öğret"
            setOnClickListener {
                sendWithMode("[GÖRSELDEN SIFIRDAN ÖĞRETİM MODU] Bu görseldeki konuyu ve mantığı bana hiç bilmiyormuşum gibi en temelden başlayarak adım adım öğret. Önce temel mantığı anlat ve tek bir anlama sorusu sor; ben cevaplamadan sonraki aşamaya geçme.")
            }
        }
        val b1 = Button(this, null, 0, R.style.BtnAlt).apply {
            text = "🪜 Soruyu Adım Adım Çözdür (Kilitli İpuçları)"
            setOnClickListener { sendWithMode("Bu soruyu 3 kilitli adımda öğret. Önce sadece 1. adımı sor, cevabımı bekle.") }
        }
        val b2 = Button(this, null, 0, R.style.BtnAlt).apply {
            text = "🔍 Çözümümü Kontrol Et (Hata Avcısı)"
            setOnClickListener { sendWithMode("Defterdeki kendi çözümümü gönderdim. Satır satır kontrol et, cevabı söylemeden ilk hata yaptığım satırı göster.") }
        }
        val bQuiz = Button(this, null, 0, R.style.BtnAlt).apply {
            text = "📝 Bu Görselden 5 Soruluk Test Çıkar"
            setOnClickListener { sendWithMode("__QUIZ_FROM_IMAGE__") }
        }
                val b3 = Button(this, null, 0, R.style.BtnAlt).apply {
            text = "💬 Sadece Görseli Ekle (Soruyu Ben Yazacağım)"
            setOnClickListener { sendWithMode("") }
        }

        val lp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, (42 * d).toInt()).apply {
            topMargin = (6 * d).toInt()
        }
        btnRow.addView(bTeach, lp)
        btnRow.addView(b1, lp)
        btnRow.addView(b2, lp)
        btnRow.addView(bQuiz, lp)
        btnRow.addView(b3, lp)
        root.addView(btnRow)
        setContentView(root)
    }
}
