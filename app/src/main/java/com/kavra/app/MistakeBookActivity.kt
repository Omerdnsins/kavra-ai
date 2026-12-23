package com.kavra.app

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

class MistakeBookActivity : Activity() {
    private lateinit var listLayout: LinearLayout
    private lateinit var btnMakeCards: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val d = resources.displayMetrics.density
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#131314"))
        }

        val header = TextView(this).apply {
            text = "📓 Akıllı Hata Defteri"
            textSize = 21f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.WHITE)
            setBackgroundResource(R.drawable.bg_header)
            val p = (16 * d).toInt()
            setPadding(p, p, p, p)
        }
        root.addView(header)

        btnMakeCards = Button(this, null, 0, R.style.BtnPrimary).apply {
            text = "🃏 Hatalarımdan Flash Kart Destesi Üret"
            setOnClickListener { generateDeckFromMistakes() }
        }
        val blp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, (48 * d).toInt()).apply {
            val m = (14 * d).toInt()
            setMargins(m, m, m, 0)
        }
        root.addView(btnMakeCards, blp)
        val btnPodcast = Button(this, null, 0, R.style.BtnAlt).apply {
            text = "🎧 Hatalarımdan Sesli Podcast Özeti Dinle"
            setOnClickListener {
                val items = MistakeStore.getAll(this@MistakeBookActivity)
                if (items.isEmpty()) {
                    android.widget.Toast.makeText(this@MistakeBookActivity, "Önce hata defterinde soru olmalı.", android.widget.Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }
                val summary = items.take(6).joinToString("; ") { "${it.topic}: ${it.question.take(80)}" }
                Results.setPending(this@MistakeBookActivity, "Hata defterimdeki şu konuları bana yolda dinleyebileceğim 2 dakikalık samimi bir radyo/podcast sunucusu gibi akıcı ve motive edici şekilde özetle (bitince Dinle butonuna basacağım): $summary")
                finish()
            }
        }
        root.addView(btnPodcast, blp)

        val scroll = ScrollView(this)
        listLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            val p = (14 * d).toInt()
            setPadding(p, p, p, p)
        }
        scroll.addView(listLayout)
        root.addView(scroll, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        setContentView(root)
    }

    override fun onResume() {
        super.onResume()
        refresh()
    }

    private fun generateDeckFromMistakes() {
        val items = MistakeStore.getAll(this)
        if (items.isEmpty()) {
            Toast.makeText(this, "Kart üretmek için önce hata defterinde soru olmalı.", Toast.LENGTH_SHORT).show()
            return
        }
        if (!runCatching { KeyVault.has(this) }.getOrDefault(false)) {
            startActivity(Intent(this, KeyGuideActivity::class.java))
            return
        }
        btnMakeCards.isEnabled = false
        btnMakeCards.text = "⏳ Kart destesi hazırlanıyor…"
        val summary = items.take(8).joinToString("\n") { "- Konu: ${it.topic} | Soru: ${it.question.take(120)} | Cevap: ${it.correctAnswer.take(80)}" }
        val sys = "Sen bir flash kart hazırlayıcısısın. Öğrencinin yanlış yaptığı sorulardan yola çıkarak tamamen özgün, telifsiz 8 adet pekiştirme kartı üret. " +
            "Sadece geçerli JSON dizisi döndür: [{\"q\":\"soru\",\"a\":\"kısa net cevap\"}]. Markdown kullanma."

        Thread {
            val res = runCatching {
                val raw = Gemini.chat(this, sys, listOf("user" to "Hatalarım:\n$summary"))
                val cards = Decks.parse(raw)
                if (cards.isEmpty()) throw RuntimeException("Kartlar oluşturulamadı.")
                cards
            }
            runOnUiThread {
                btnMakeCards.isEnabled = true
                btnMakeCards.text = "🃏 Hatalarımdan Flash Kart Destesi Üret"
                res.onSuccess { cards ->
                    val decks = Decks.load(this)
                    decks.add(0, Deck("Hata Tekrarı (${cards.size} Kart)", cards.toMutableList()))
                    Decks.save(this, decks)
                    Store.addXp(this, 15)
                    Toast.makeText(this, "✔ Hata Tekrarı destesi Flash Kartlara eklendi! (+15 XP)", Toast.LENGTH_LONG).show()
                    startActivity(Intent(this, DecksActivity::class.java))
                }.onFailure {
                    Toast.makeText(this, "✖ " + Gemini.friendly(it), Toast.LENGTH_LONG).show()
                }
            }
        }.start()
    }

    private fun refresh() {
        listLayout.removeAllViews()
        val items = MistakeStore.getAll(this)
        val d = resources.displayMetrics.density
        if (items.isEmpty()) {
            val empty = TextView(this).apply {
                text = "Harika! Hata defterinde bekleyen yanlış soru yok.\nTest veya MEB senaryo sınavı çözdükçe yanlışların buraya otomatik eklenir."
                textSize = 15f
                setTextColor(Color.parseColor("#9AA0A6"))
            }
            listLayout.addView(empty)
            return
        }
        for (item in items) {
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setBackgroundResource(R.drawable.bg_card)
                val p = (14 * d).toInt()
                setPadding(p, p, p, p)
            }
            val meta = TextView(this).apply {
                text = "📌 ${item.topic} · ${item.date} · Tekrar: ${item.solvedCount} kez"
                textSize = 12f
                setTextColor(Color.parseColor("#2563EB"))
                setTypeface(null, Typeface.BOLD)
            }
            val qTv = TextView(this).apply {
                text = item.question
                textSize = 15f
                setTextColor(Color.parseColor("#E3E3E3"))
                setPadding(0, (6 * d).toInt(), 0, (10 * d).toInt())
            }
            val btnRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            val practice = Button(this, null, 0, R.style.BtnPrimary).apply {
                text = "🎯 Benzerini Çöz (+15 XP)"
                setOnClickListener {
                    MistakeStore.markSolved(this@MistakeBookActivity, item.id)
                    Store.addXp(this@MistakeBookActivity, 15)
                    Results.setPending(
                        this@MistakeBookActivity,
                        "Hata defterimdeki şu soruda zorlanmıştım: \"${item.question}\". Bana bununla aynı mantıkta ama sayıları ve hikâyesi tamamen farklı özgün bir soru üret ve adım adım çözdür."
                    )
                    finish()
                }
            }
            val del = Button(this, null, 0, R.style.BtnDanger).apply {
                text = "Sil"
                setOnClickListener {
                    MistakeStore.delete(this@MistakeBookActivity, item.id)
                    refresh()
                }
            }
            val p1 = LinearLayout.LayoutParams(0, (44 * d).toInt(), 2f).apply { rightMargin = (8 * d).toInt() }
            val p2 = LinearLayout.LayoutParams(0, (44 * d).toInt(), 1f)
            btnRow.addView(practice, p1)
            btnRow.addView(del, p2)

            card.addView(meta)
            card.addView(qTv)
            card.addView(btnRow)
            val clp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = (10 * d).toInt()
            }
            listLayout.addView(card, clp)
        }
    }
}
