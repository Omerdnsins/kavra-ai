package com.kavra.app

import android.app.Activity
import android.content.ClipboardManager
import android.content.Intent
import android.graphics.Typeface
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

class KeyGuideActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_key)
        val steps = findViewById<LinearLayout>(R.id.steps)
        addStep(steps, 1, "Google AI Studio'yu aç", "Aşağıdaki mavi düğmeye bas. Google hesabınla giriş yap (Gmail hesabın yeterli).")
        addStep(steps, 2, "Anahtar oluştur", "Sayfada \"Create API key\" (API anahtarı oluştur) düğmesine bas. Proje sorarsa yeni proje seçeneğini seç.")
        addStep(steps, 3, "Anahtarı kopyala", "Çıkan uzun yazıyı kopyala (genelde AIza ile başlar). Kopyala simgesine ya da yazıya uzun basabilirsin.")
        addStep(steps, 4, "Buraya dön ve yapıştır", "Kavra'ya geri dön, \"Yapıştır\"a bas, sonra \"Kaydet ve Test Et\"e bas.")

        val keyInput = findViewById<EditText>(R.id.keyInput)
        val status = findViewById<TextView>(R.id.status)
        val btnSave = findViewById<Button>(R.id.btnSave)

        findViewById<Button>(R.id.btnOpen).setOnClickListener {
            runCatching {
                startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://aistudio.google.com/apikey")))
            }.onFailure {
                Toast.makeText(this, "Tarayıcı açılamadı. aistudio.google.com/apikey adresine elle git.", Toast.LENGTH_LONG).show()
            }
        }

        findViewById<Button>(R.id.btnPaste).setOnClickListener {
            val cm = getSystemService(CLIPBOARD_SERVICE) as ClipboardManager
            val clip = cm.primaryClip
            val k = if (clip != null && clip.itemCount > 0) clip.getItemAt(0).coerceToText(this).toString().trim() else ""
            if (k.isEmpty()) {
                status.text = "Panoda metin yok. Önce anahtarı kopyala."
            } else {
                keyInput.setText(k)
                status.text = "Yapıştırıldı (${k.length} karakter). Şimdi Kaydet ve Test Et'e bas."
            }
        }

        btnSave.setOnClickListener {
            val k = keyInput.text.toString().trim()
            if (k.length < 20) {
                status.text = "Anahtar çok kısa görünüyor. Kopyalayıp Yapıştır'a bas."
                return@setOnClickListener
            }
            btnSave.isEnabled = false
            status.text = "Test ediliyor…"
            Thread {
                val r = runCatching { Gemini.testKey(this, k) }
                runOnUiThread {
                    btnSave.isEnabled = true
                    r.onSuccess {
                        val saved = runCatching { KeyVault.save(this, k) }.isSuccess
                        if (saved) {
                            keyInput.setText("")
                            status.text = "✔ Anahtar doğrulandı ve şifreli kaydedildi. Hazırsın!"
                            window.decorView.postDelayed({ finish() }, 1000)
                        } else {
                            status.text = "✖ Anahtar çalışıyor ama telefona kaydedilemedi."
                        }
                    }.onFailure {
                        status.text = "✖ " + Gemini.friendly(it)
                    }
                }
            }.start()
        }
    }

    private fun addStep(parent: LinearLayout, n: Int, title: String, desc: String) {
        val d = resources.displayMetrics.density
        val row = LinearLayout(this)
        row.orientation = LinearLayout.HORIZONTAL
        row.setPadding(0, (8 * d).toInt(), 0, (8 * d).toInt())

        val num = TextView(this)
        num.text = n.toString()
        num.gravity = Gravity.CENTER
        num.textSize = 16f
        num.setTextColor(0xFFFFFFFF.toInt())
        num.setTypeface(null, Typeface.BOLD)
        num.setBackgroundResource(R.drawable.bg_send)
        row.addView(num, LinearLayout.LayoutParams((36 * d).toInt(), (36 * d).toInt()))

        val col = LinearLayout(this)
        col.orientation = LinearLayout.VERTICAL
        val t = TextView(this)
        t.text = title
        t.textSize = 16f
        t.setTypeface(null, Typeface.BOLD)
        t.setTextColor(0xFF1F2937.toInt())
        val s = TextView(this)
        s.text = desc
        s.textSize = 14f
        s.setTextColor(0xFF4B5563.toInt())
        col.addView(t)
        col.addView(s)
        val lp = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        lp.leftMargin = (12 * d).toInt()
        row.addView(col, lp)
        parent.addView(row)
    }
}
