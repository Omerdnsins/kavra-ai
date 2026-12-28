package com.kavra.app

import android.app.Activity
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

class StatsActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val d = resources.displayMetrics.density
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#131314"))
        }

        val header = TextView(this).apply {
            text = "📊 Gelişim Karnesi ve Analiz"
            textSize = 21f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.WHITE)
            setBackgroundResource(R.drawable.bg_header)
            val p = (16 * d).toInt()
            setPadding(p, p, p, p)
        }
        root.addView(header)

        val scroll = ScrollView(this)
        val body = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            val p = (16 * d).toInt()
            setPadding(p, p, p, p)
        }

        val xp = Store.xp(this)
        val streak = Store.streak(this)
        val rank = Store.rank(this)
        val decks = Decks.load(this)
        val totalCards = decks.sumOf { it.cards.size }
        val knownCards = decks.sumOf { deck -> deck.cards.count { it.box > 0 } }
        val mistakes = MistakeStore.getAll(this).size
        val sessions = ChatHistory.getAll(this).size

        val summaryCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundResource(R.drawable.bg_card)
            val p = (16 * d).toInt()
            setPadding(p, p, p, p)
        }
        summaryCard.addView(TextView(this).apply {
            text = "👤 ${Store.userName(this@StatsActivity)} · $rank"
            textSize = 18f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#7CACF8"))
        })
        summaryCard.addView(TextView(this).apply {
            text = "• Toplam Puan: $xp XP\n" +
                "• Çalışma Serisi: $streak Gün 🔥\n" +
                "• Kayıtlı Ders Sohbeti: $sessions oturum\n" +
                "• Flash Kart Hakimiyeti: $knownCards / $totalCards kart\n" +
                "• Bekleyen Hata Defteri Sorusu: $mistakes adet"
            textSize = 15f
            setTextColor(Color.parseColor("#E3E3E3"))
            setPadding(0, (8 * d).toInt(), 0, 0)
        })
        body.addView(summaryCard)

        val chartTitle = TextView(this).apply {
            text = "📈 Aktivite Dağılım Grafiği"
            textSize = 17f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.WHITE)
            setPadding(0, (16 * d).toInt(), 0, (8 * d).toInt())
        }
        body.addView(chartTitle)

        val barData = listOf(
            "XP (÷10)" to (xp / 10).coerceAtLeast(1),
            "Bilinen Kart" to knownCards,
            "Sohbet" to sessions,
            "Hata Tekrar" to mistakes
        )
        body.addView(BarChartView(this, barData), LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, (210 * d).toInt()))

        val profCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundResource(R.drawable.bg_card)
            val p = (16 * d).toInt()
            setPadding(p, p, p, p)
        }
        profCard.addView(TextView(this).apply {
            text = "🧠 Yapay Zekâ Öğrenci Profili"
            textSize = 16f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#A8C7FA"))
        })
        profCard.addView(TextView(this).apply {
            val prof = Store.profile(this@StatsActivity)
            text = if (prof.isBlank()) "Henüz profil verisi oluşmadı. Tanımlama konuşması yaparak profilini oluşturabilirsin." else prof
            textSize = 14f
            setTextColor(Color.parseColor("#CBD5E1"))
            setPadding(0, (6 * d).toInt(), 0, 0)
        })
        body.addView(profCard, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            topMargin = (14 * d).toInt()
        })

        scroll.addView(body)
        root.addView(scroll, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        setContentView(root)
    }

    private class BarChartView(context: Context, private val items: List<Pair<String, Int>>) : View(context) {
        private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#1E1F20") }
        private val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#2563EB") }
        private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E3E3E3")
            textSize = 30f
            textAlign = Paint.Align.CENTER
        }

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val w = width.toFloat()
            val h = height.toFloat()
            canvas.drawRoundRect(RectF(0f, 0f, w, h), 28f, 28f, bgPaint)
            if (items.isEmpty()) return
            val maxVal = (items.maxOf { it.second }).coerceAtLeast(1)
            val colW = w / items.size
            val topPad = 45f
            val botPad = 55f
            val usableH = (h - topPad - botPad).coerceAtLeast(20f)

            items.forEachIndexed { i, (label, value) ->
                val cx = colW * i + colW / 2f
                val barH = (value.toFloat() / maxVal) * usableH
                val left = cx - colW * 0.24f
                val right = cx + colW * 0.24f
                val bottom = h - botPad
                val top = bottom - barH
                canvas.drawRoundRect(RectF(left, top, right, bottom), 14f, 14f, barPaint)
                canvas.drawText(value.toString(), cx, top - 10f, textPaint)
                canvas.drawText(label, cx, h - 18f, textPaint)
            }
        }
    }
}
