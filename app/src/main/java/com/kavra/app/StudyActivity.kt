package com.kavra.app

import android.app.Activity
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.TextView

class StudyActivity : Activity() {
    private lateinit var decks: MutableList<Deck>
    private val queue = ArrayList<Card>()
    private var total = 0
    private var done = 0
    private var showingAnswer = false
    private var finished = false
    private lateinit var tvCard: TextView
    private lateinit var tvLabel: TextView
    private lateinit var tvHint: TextView
    private lateinit var tvProgress: TextView
    private lateinit var btnKnow: Button
    private lateinit var btnMiss: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_study)
        tvCard = findViewById(R.id.tvCard)
        tvLabel = findViewById(R.id.tvLabel)
        tvHint = findViewById(R.id.tvHint)
        tvProgress = findViewById(R.id.tvProgress)
        btnKnow = findViewById(R.id.btnKnow)
        btnMiss = findViewById(R.id.btnMiss)

        decks = Decks.load(this)
        val di = intent.getIntExtra("deck", -1)
        if (di !in decks.indices || decks[di].cards.isEmpty()) {
            finish()
            return
        }
        findViewById<TextView>(R.id.tvTitle).text = decks[di].name
        queue.addAll(decks[di].cards.shuffled())
        total = queue.size
        tvCard.setOnClickListener { flip() }
        btnKnow.setOnClickListener { answer(true) }
        btnMiss.setOnClickListener { answer(false) }
        showNext()
    }

    private fun style(answer: Boolean) {
        val d = resources.displayMetrics.density
        tvCard.setBackgroundResource(if (answer) R.drawable.bg_chip else R.drawable.bg_card)
        val p = (24 * d).toInt()
        tvCard.setPadding(p, p, p, p)
        tvCard.setTextColor(if (answer) 0xFFA8C7FA.toInt() else 0xFFE3E3E3.toInt())
    }

    private fun setButtons(visible: Boolean) {
        val v = if (visible) View.VISIBLE else View.INVISIBLE
        btnKnow.visibility = v
        btnMiss.visibility = v
    }

    private fun showNext() {
        tvProgress.text = "$done / $total bilindi"
        style(false)
        setButtons(false)
        if (queue.isEmpty()) {
            finished = true
            Store.addXp(this, 25)
            tvLabel.text = "BİTTİ (+25 XP)"
            tvCard.text = "🎉 Harikasın! Bu destedeki tüm kartları bildin ve +25 XP kazandın!"
            tvHint.text = "Çıkmak için karta dokun"
            return
        }
        showingAnswer = false
        tvLabel.text = "SORU"
        tvCard.text = queue[0].q
        tvHint.text = "Cevabı görmek için karta dokun"
        AnimHelper.slideFadeIn(tvCard)
    }

    private fun flip() {
        if (finished) {
            finish()
            return
        }
        AnimHelper.flipCard(tvCard) {
            showingAnswer = !showingAnswer
            style(showingAnswer)
            tvLabel.text = if (showingAnswer) "CEVAP" else "SORU"
            tvCard.text = if (showingAnswer) queue[0].a else queue[0].q
            tvHint.text = if (showingAnswer) "Bildin mi?" else "Cevabı görmek için karta dokun"
            setButtons(showingAnswer)
        }
    }

    private fun answer(known: Boolean) {
        if (queue.isEmpty()) return
        val c = queue.removeAt(0)
        if (known) {
            c.box += 1
            done++
        } else {
            c.box = 0
            queue.add(c)
        }
        Decks.save(this, decks)
        showNext()
    }
}
