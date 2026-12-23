package com.kavra.app

import android.app.Activity
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

class PlannerActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val d = resources.displayMetrics.density
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#131314"))
        }

        val header = TextView(this).apply {
            text = "📅 Akıllı Ders Planlayıcı"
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

        val etExam = EditText(this).apply { hint = "Sınav / Hedef (örn: Matematik Yazılısı - 10 gün kaldı)" }
        val etTopics = EditText(this).apply { hint = "Zorlandığın konular (örn: Üslü sayılar, Kesirler)" }
        val tvOut = TextView(this).apply {
            text = "Hata Defterindeki zayıf konuların otomatik olarak plana dahil edilir."
            textSize = 15f
            setTextColor(Color.parseColor("#E3E3E3"))
            setPadding(0, (14 * d).toInt(), 0, 0)
        }
        val btn = Button(this, null, 0, R.style.BtnPrimary).apply {
            text = "✨ Bana Özel Çalışma Planı Oluştur"
            setOnClickListener {
                val exam = etExam.text.toString().trim().ifEmpty { "Yaklaşan Sınav" }
                val topics = etTopics.text.toString().trim()
                val weak = MistakeStore.getAll(this@PlannerActivity).take(5).joinToString(", ") { it.topic }
                isEnabled = false
                tvOut.text = "Plan hazırlanıyor…"
                val prompt = "Öğrenci yaşı: ${Store.age(this@PlannerActivity)}. Hedef: $exam. Ek konular: $topics. Hata defterindeki zayıf konular: $weak. " +
                    "Günlük 35-45 dakikalık, gerçekçi ve motive edici mikro çalışma planı hazırla. Markdown kullanma, düz madde işaretleri kullan."
                Thread {
                    val r = runCatching { Gemini.chat(this@PlannerActivity, "Sen uzman bir eğitim planlayıcısısın. Türkçe ve sade yaz.", listOf("user" to prompt)) }
                    runOnUiThread {
                        isEnabled = true
                        r.onSuccess {
                            Store.addXp(this@PlannerActivity, 10)
                            tvOut.text = it.replace("**", "")
                        }.onFailure {
                            tvOut.text = "✖ " + Gemini.friendly(it)
                        }
                    }
                }.start()
            }
        }

        body.addView(etExam)
        body.addView(etTopics)
        body.addView(btn, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, (48 * d).toInt()).apply { topMargin = (10 * d).toInt() })
        body.addView(tvOut)
        scroll.addView(body)
        root.addView(scroll, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        setContentView(root)
    }
}
