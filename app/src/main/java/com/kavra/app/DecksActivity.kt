package com.kavra.app

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.graphics.Typeface
import android.os.Bundle
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView

class DecksActivity : Activity() {
    private lateinit var list: LinearLayout
    private lateinit var status: TextView
    private lateinit var topic: EditText
    private lateinit var btn: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_decks)
        list = findViewById(R.id.list)
        status = findViewById(R.id.status)
        topic = findViewById(R.id.topic)
        btn = findViewById(R.id.btnCreate)
        btn.setOnClickListener { create() }
        intent.getStringExtra("auto")?.let { if (it.isNotBlank()) { topic.setText(it); create() } }
    }

    override fun onResume() {
        super.onResume()
        refresh()
    }

    private fun cardSystem(): String =
        "Sen bir flash kart hazırlayıcısın. Türkçe yaz. Anlatım seviyesi: ${Store.age(this)} yaş; " +
        "sorular ve cevaplar bu yaşa uygun, kısa ve net olsun (yaş küçükse terim kullanma). " +
        "Sadece geçerli bir JSON dizisi döndür, başka hiçbir şey yazma, markdown kullanma. " +
        "Biçim: [{\"q\":\"soru\",\"a\":\"cevap\"}]. 8 kart üret. Cevaplar en fazla 2 cümle olsun. " +
        "Telifli metin kopyalama, kendi cümlelerinle yaz. " +
        "Hesaplama gerektiren kartlarda cevaba sayısal sonucu yazma; bilimsel hesap makinesine hangi tuş sırasıyla girileceğini yaz."

    private fun create() {
        val t = topic.text.toString().trim()
        if (t.isEmpty()) {
            status.text = "Önce bir konu yaz. Örnek: Kesirler"
            return
        }
        if (!runCatching { KeyVault.has(this) }.getOrDefault(false)) {
            startActivity(Intent(this, KeyGuideActivity::class.java))
            return
        }
        btn.isEnabled = false
        status.text = "Kartlar hazırlanıyor… (10-20 saniye sürebilir)"
        val sys = cardSystem()
        Thread {
            val r = runCatching {
                val raw = Gemini.chat(this, sys, listOf("user" to "Konu: $t"))
                val cards = Decks.parse(raw)
                if (cards.isEmpty()) throw RuntimeException("Kartlar okunamadı. Tekrar dene.")
                cards
            }
            runOnUiThread {
                btn.isEnabled = true
                r.onSuccess {
                    val decks = Decks.load(this)
                    decks.add(0, Deck(t.take(40), it.toMutableList()))
                    Decks.save(this, decks)
                    topic.setText("")
                    status.text = "✔ ${it.size} kart hazır!"
                    refresh()
                }.onFailure {
                    status.text = "✖ " + Gemini.friendly(it)
                }
            }
        }.start()
    }

    private fun confirm(msg: String, ok: () -> Unit) {
        AlertDialog.Builder(this)
            .setMessage(msg)
            .setPositiveButton("Evet") { _, _ -> ok() }
            .setNegativeButton("Vazgeç", null)
            .show()
    }

    private fun refresh() {
        list.removeAllViews()
        val decks = Decks.load(this)
        if (decks.isEmpty()) {
            val e = TextView(this)
            e.text = "Henüz deste yok. Yukarıya bir konu yazıp ilk destenı oluştur."
            e.textSize = 15f
            e.setTextColor(0xFF6B7280.toInt())
            list.addView(e)
            return
        }
        for ((i, d) in decks.withIndex()) addRow(i, d, decks)
    }

    private fun addRow(i: Int, d: Deck, decks: MutableList<Deck>) {
        val dn = resources.displayMetrics.density
        val box = LinearLayout(this)
        box.orientation = LinearLayout.VERTICAL
        box.setBackgroundResource(R.drawable.bg_card)
        val pad = (14 * dn).toInt()
        box.setPadding(pad, pad, pad, pad)

        val t = TextView(this)
        t.text = d.name
        t.textSize = 17f
        t.setTypeface(null, Typeface.BOLD)
        t.setTextColor(0xFF1F2937.toInt())
        val known = d.cards.count { it.box > 0 }
        val s = TextView(this)
        s.text = "${d.cards.size} kart · $known biliniyor"
        s.textSize = 13f
        s.setTextColor(0xFF6B7280.toInt())
        box.addView(t)
        box.addView(s)

        val row = LinearLayout(this)
        row.orientation = LinearLayout.HORIZONTAL
        val study = Button(this, null, 0, R.style.BtnPrimary)
        study.text = "Çalış"
        study.setOnClickListener {
            startActivity(Intent(this, StudyActivity::class.java).putExtra("deck", i))
        }
        val del = Button(this, null, 0, R.style.BtnDanger)
        del.text = "Sil"
        del.setOnClickListener {
            confirm("\"${d.name}\" destesi silinsin mi?") {
                decks.removeAt(i)
                Decks.save(this, decks)
                refresh()
            }
        }
        val bp = LinearLayout.LayoutParams(0, (48 * dn).toInt(), 1f)
        bp.rightMargin = (8 * dn).toInt()
        row.addView(study, bp)
        row.addView(del, LinearLayout.LayoutParams(0, (48 * dn).toInt(), 1f))
        val rp = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        )
        rp.topMargin = (10 * dn).toInt()
        box.addView(row, rp)

        val lp = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        )
        lp.bottomMargin = (10 * dn).toInt()
        list.addView(box, lp)
    }
}
