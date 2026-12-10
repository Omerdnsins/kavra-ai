
package com.kavra.app



import android.app.Activity

import android.os.Bundle

import android.view.Gravity

import android.view.View

import android.view.ViewGroup

import android.widget.Button

import android.widget.LinearLayout

import android.widget.ProgressBar

import android.widget.ScrollView

import android.widget.TextView



class QuizActivity : Activity() {

    private val questions = ArrayList<Q>()

    private val wrong = ArrayList<Q>()

    private var idx = 0

    private var score = 0

    private var answered = false

    private var topic = ""

    private lateinit var scroll: ScrollView

    private lateinit var tvLoading: TextView

    private lateinit var quizBox: View

    private lateinit var resultBox: View

    private lateinit var tvProgress: TextView

    private lateinit var bar: ProgressBar

    private lateinit var tvQuestion: TextView

    private lateinit var options: LinearLayout

    private lateinit var tvExplain: TextView

    private lateinit var btnNext: Button



    override fun onCreate(savedInstanceState: Bundle?) {

        super.onCreate(savedInstanceState)

        setContentView(R.layout.activity_quiz)

        scroll = findViewById(R.id.scroll)

        tvLoading = findViewById(R.id.tvLoading)

        quizBox = findViewById(R.id.quizBox)

        resultBox = findViewById(R.id.resultBox)

        tvProgress = findViewById(R.id.tvProgress)

        bar = findViewById(R.id.bar)

        tvQuestion = findViewById(R.id.tvQuestion)

        options = findViewById(R.id.options)

        tvExplain = findViewById(R.id.tvExplain)

        btnNext = findViewById(R.id.btnNext)



        topic = intent.getStringExtra("topic") ?: ""

        val ctx = intent.getStringExtra("ctx") ?: ""

        findViewById<TextView>(R.id.tvTitle).text = if (topic.isBlank()) "Ölçme" else "Ölçme: $topic"

        btnNext.setOnClickListener { next() }

        findViewById<Button>(R.id.btnDone).setOnClickListener { finish() }

        findViewById<Button>(R.id.btnTalk).setOnClickListener { talk() }



        val sys = Measure.system(Store.age(this))

        val subject = if (topic.isBlank()) "(aşağıdaki konuşmadan çıkar)" else topic

        val user = "Konu: $subject\n\nSon konuşma:\n$ctx"

        Thread {

            val r = runCatching {

                val raw = Gemini.chat(this, sys, listOf("user" to user))

                val qs = Quizzes.parse(raw)

                if (qs.size < 2) throw RuntimeException("Sorular hazırlanamadı. Geri dönüp tekrar dene.")

                qs

            }

            runOnUiThread {

                r.onSuccess {

                    questions.addAll(it)

                    showQuestion()

                }.onFailure {

                    tvLoading.text = "✖ " + Gemini.friendly(it) + "\n\nGeri dönmek için geri tuşuna bas."

                }

            }

        }.start()

    }



    private fun pad(v: View) {

        val p = (14 * resources.displayMetrics.density).toInt()

        v.setPadding(p, p, p, p)

    }



    private fun showQuestion() {

        val q = questions[idx]

        answered = false

        tvLoading.visibility = View.GONE

        resultBox.visibility = View.GONE

        quizBox.visibility = View.VISIBLE

        tvProgress.text = "Soru ${idx + 1} / ${questions.size}"

        bar.max = questions.size

        bar.progress = idx

        tvQuestion.text = q.q

        tvExplain.visibility = View.GONE

        btnNext.visibility = View.GONE

        options.removeAllViews()

        val d = resources.displayMetrics.density

        for ((i, o) in q.o.withIndex()) {

            val b = Button(this, null, 0, R.style.BtnAlt)

            b.text = o

            b.gravity = Gravity.START or Gravity.CENTER_VERTICAL

            pad(b)

            b.setOnClickListener { choose(i) }

            val lp = LinearLayout.LayoutParams(

                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT

            )

            lp.topMargin = (8 * d).toInt()

            options.addView(b, lp)

        }

        scroll.post { scroll.fullScroll(View.FOCUS_UP) }

    }



    private fun choose(i: Int) {

        if (answered) return

        answered = true

        val q = questions[idx]

        val ok = i == q.c

        if (ok) score++ else wrong.add(q)

        for (k in 0 until options.childCount) {

            val v = options.getChildAt(k) as Button

            if (k == q.c) {

                v.setBackgroundResource(R.drawable.bg_btn_ok)

                v.setTextColor(0xFF065F46.toInt())

            } else if (k == i) {

                v.setBackgroundResource(R.drawable.bg_btn_danger)

                v.setTextColor(0xFFB91C1C.toInt())

            }

            pad(v)

        }

        val head = if (ok) "✔ Doğru!" else "✖ Doğrusu: " + q.o[q.c]

        tvExplain.text = if (q.e.isNotEmpty()) head + "\n\n" + q.e else head

        tvExplain.visibility = View.VISIBLE

        btnNext.text = if (idx == questions.size - 1) "Sonucu gör" else "Sonraki soru"

        btnNext.visibility = View.VISIBLE

        bar.progress = idx + 1

        scroll.post { scroll.fullScroll(View.FOCUS_DOWN) }

    }



    private fun next() {

        idx++

        if (idx >= questions.size) showResult() else showQuestion()

    }



    private fun showResult() {

        quizBox.visibility = View.GONE

        resultBox.visibility = View.VISIBLE

        val total = questions.size

        tvProgress.text = "Ölçme bitti"

        findViewById<TextView>(R.id.tvScore).text = "$score / $total"

        val ratio = score.toFloat() / total

        findViewById<TextView>(R.id.tvVerdict).text = when {

            ratio >= 0.8f -> "Harika! Bu konuyu iyi kavramışsın 🌟"

            ratio >= 0.5f -> "İyi gidiyorsun, birkaç nokta tekrar ister 👍"

            else -> "Başlangıç noktanı bulduk, birlikte sağlamlaştıracağız 💪"

        }

        findViewById<TextView>(R.id.tvWeak).text = if (wrong.isEmpty())

            "Hiç yanlışın yok, tebrikler!"

        else

            "Tekrar bakılacaklar:\n" + wrong.joinToString("\n") { "• " + it.q.take(90) }

        findViewById<Button>(R.id.btnTalk).visibility = if (wrong.isEmpty()) View.GONE else View.VISIBLE

        Results.record(this, if (topic.isBlank()) "Sohbet konusu" else topic, score, total, wrong.map { it.q.take(40) })

        scroll.post { scroll.fullScroll(View.FOCUS_UP) }

    }



    private fun talk() {

        val sb = StringBuilder("Ölçmede şu soruları yanlış yaptım. Bunları sırayla, seviyeme uygun ve sade anlatır mısın?\n")

        for (q in wrong) {

            sb.append("\nSoru: ").append(q.q.take(150))

            sb.append("\nDoğru cevap: ").append(q.o[q.c].take(80)).append("\n")

        }

        Results.setPending(this, sb.toString())

        finish()

    }

}

