
package com.kavra.app



import android.app.Activity

import android.content.Intent

import android.graphics.Typeface

import android.graphics.drawable.GradientDrawable

import android.os.Bundle

import android.view.Gravity

import android.view.View

import android.view.ViewGroup

import android.widget.Button

import android.widget.EditText

import android.widget.HorizontalScrollView

import android.widget.LinearLayout

import android.widget.ScrollView

import android.widget.TextView



class MainActivity : Activity() {

    private lateinit var chat: LinearLayout

    private lateinit var scroll: ScrollView

    private lateinit var input: EditText

    private lateinit var send: Button

    private lateinit var level: TextView

    private val history = ArrayList<Pair<String, String>>()

    private val phrases = listOf("Bunu daha basit anlat", "Bir örnek verir misin?", "Beni bu konuda ölç")

    private var welcome: View? = null

    private var typing: View? = null

    private var actions: View? = null

    private var busy = false

    private var asked = false



    override fun onCreate(savedInstanceState: Bundle?) {

        super.onCreate(savedInstanceState)

        setContentView(R.layout.activity_main)

        chat = findViewById(R.id.chat)

        scroll = findViewById(R.id.scroll)

        input = findViewById(R.id.input)

        send = findViewById(R.id.send)

        level = findViewById(R.id.level)

        findViewById<Button>(R.id.btnSettings).setOnClickListener {

            startActivity(Intent(this, SettingsActivity::class.java))

        }

        findViewById<Button>(R.id.btnNew).setOnClickListener { newChat() }

        findViewById<Button>(R.id.btnCards).setOnClickListener {

            startActivity(Intent(this, DecksActivity::class.java))

        }

        send.setOnClickListener { sendMsg(input.text.toString()) }

        history.addAll(Store.chat(this))

        for ((r, t) in history) addBubble(t, r == "user")

        if (history.isNotEmpty() && history.last().first == "model") addActions()

    }



    override fun onResume() {

        super.onResume()

        level.text = "${Store.age(this)} yaş seviyesinde anlatıyorum"

        if (!busy) {

            if (history.isNotEmpty() && Store.chat(this).isEmpty()) {

                history.clear()

                resetViews()

                showWelcome()

            } else if (history.isEmpty()) {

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

        history.clear()

        Store.clearChat(this)

        resetViews()

        showWelcome()

    }



    private fun lastTopic(): String {

        for (i in history.indices.reversed()) {

            val (r, t) = history[i]

            if (r == "user" && t.length >= 8 && t !in phrases) return t.take(60)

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

            addBubble("Hangi konuda ölçeyim? Örneğin: \"Kesirler konusunda beni ölç\".", false)

            return

        }

        addBubble("Tamam, seni ölçüyorum. 5 kısa soru hazırlıyorum… 🎯", false)

        val ctx = history.takeLast(8).joinToString("\n") {

            (if (it.first == "user") "Öğrenci: " else "Kavra: ") + it.second.take(500)

        }

        startActivity(

            Intent(this, QuizActivity::class.java).putExtra("topic", topic).putExtra("ctx", ctx)

        )

    }



    private fun sendMsg(raw: String, allowMeasure: Boolean = true) {

        val t = raw.trim()

        if (t.isEmpty() || busy) return

        if (!hasKey()) {

            startActivity(Intent(this, KeyGuideActivity::class.java))

            return

        }

        input.setText("")

        hideWelcome()

        removeActions()

        if (allowMeasure && Measure.isMeasure(t)) {

            startMeasure(t)

            return

        }

        Brain.detectAge(t)?.let {

            Store.setAge(this, it)

            level.text = "$it yaş seviyesinde anlatıyorum"

        }

        addBubble(t, true)

        history.add("user" to t)

        setBusy(true)

        typing = addBubble("Kavra düşünüyor…", false).also { it.setTypeface(null, Typeface.ITALIC) }

        val sys = Brain.system(this)

        val snap = ArrayList(history.takeLast(20))

        Thread {

            val r = runCatching { Gemini.chat(this, sys, snap) }

            runOnUiThread {

                typing?.let { chat.removeView(it) }

                typing = null

                setBusy(false)

                r.onSuccess {

                    history.add("model" to it)

                    Store.saveChat(this, history)

                    addBubble(it, false)

                    addActions()

                }.onFailure {

                    history.removeAt(history.size - 1)

                    addBubble("⚠ " + Gemini.friendly(it), false)

                }

            }

        }.start()

    }




    private fun hideWelcome() {

        welcome?.let { chat.removeView(it) }

        welcome = null

    }



    private fun removeActions() {

        actions?.let { chat.removeView(it) }

        actions = null

    }



    private fun addActions() {

        removeActions()

        val d = resources.displayMetrics.density

        val hs = HorizontalScrollView(this)

        hs.isHorizontalScrollBarEnabled = false

        val row = LinearLayout(this)

        row.orientation = LinearLayout.HORIZONTAL

        val ph = (14 * d).toInt()

        val pv = (8 * d).toInt()

        val items = listOf<Pair<String, () -> Unit>>(

            "💡 Daha basit anlat" to { sendMsg("Bunu daha basit anlat") },

            "🧩 Örnek ver" to { sendMsg("Bir örnek verir misin?") },

            "🎯 Beni ölç" to { sendMsg("Beni bu konuda ölç") },

            "🃏 Kart yap" to { openCards() }

        )

        for ((label, action) in items) {

            val chip = TextView(this)

            chip.text = label

            chip.textSize = 14f

            chip.setTextColor(0xFF1E3A8A.toInt())

            chip.setBackgroundResource(R.drawable.bg_chip)

            chip.setPadding(ph, pv, ph, pv)

            chip.setOnClickListener { action() }

            val lp = LinearLayout.LayoutParams(

                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT

            )

            lp.rightMargin = (8 * d).toInt()

            row.addView(chip, lp)

        }

        hs.addView(row)

        val lp = LinearLayout.LayoutParams(

            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT

        )

        val m = (6 * d).toInt()

        lp.setMargins(m, m, m, m)

        chat.addView(hs, lp)

        actions = hs

        scroll.post { scroll.fullScroll(View.FOCUS_DOWN) }

    }



    private fun showWelcome() {

        val d = resources.displayMetrics.density

        val box = LinearLayout(this)

        box.orientation = LinearLayout.VERTICAL

        val pad = (16 * d).toInt()

        box.setPadding(pad, pad, pad, pad)

        val bg = GradientDrawable()

        bg.setColor(0xFFFFFFFF.toInt())

        bg.cornerRadius = 20 * d

        bg.setStroke(1, 0xFFDDE2EA.toInt())

        box.background = bg



        val title = TextView(this)

        title.text = "Merhaba, ben Kavra 👋"

        title.textSize = 22f

        title.setTypeface(null, Typeface.BOLD)

        title.setTextColor(0xFF1E3A8A.toInt())

        box.addView(title)



        val sub = TextView(this)

        sub.text = "Şu an ${Store.age(this)} yaş seviyesinde anlatıyorum. Bir konu seç ya da kendi sorunu yaz. " +

            "İstediğin an \"beni ölç\" yazarak kendini test edebilirsin."

        sub.textSize = 15f

        sub.setTextColor(0xFF4B5563.toInt())

        sub.setPadding(0, (6 * d).toInt(), 0, (6 * d).toInt())

        box.addView(sub)



        val ph = (14 * d).toInt()

        val pv = (10 * d).toInt()

        val items = listOf(

            "Kesirleri öğret",

            "Üslü sayılar nedir?",

            "3 + 4 × 2 hesap makinesine nasıl yazılır?",

            "Bana yeni bir problem üret",

            "Kesirler konusunda beni ölç",

            "10 yaş seviyesine çık"

        )

        for (c in items) {

            val chip = TextView(this)

            chip.text = c

            chip.textSize = 15f

            chip.setTextColor(0xFF1E3A8A.toInt())

            chip.setBackgroundResource(R.drawable.bg_chip)

            chip.setPadding(ph, pv, ph, pv)

            chip.setOnClickListener { sendMsg(c) }

            val lp = LinearLayout.LayoutParams(

                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT

            )

            lp.topMargin = (8 * d).toInt()

            box.addView(chip, lp)

        }



        val lp = LinearLayout.LayoutParams(

            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT

        )

        val m = (6 * d).toInt()

        lp.setMargins(m, m, m, m)

        chat.addView(box, lp)

        welcome = box

    }



    private fun addBubble(text: String, mine: Boolean): TextView {

        val d = resources.displayMetrics.density

        val tv = TextView(this)

        tv.text = text.replace("**", "")

        tv.textSize = 16f

        tv.setLineSpacing(0f, 1.15f)

        tv.setTextIsSelectable(true)

        tv.maxWidth = resources.displayMetrics.widthPixels * 85 / 100

        tv.setTextColor(if (mine) 0xFFFFFFFF.toInt() else 0xFF1F2937.toInt())

        val ph = (14 * d).toInt()

        val pv = (10 * d).toInt()

        tv.setPadding(ph, pv, ph, pv)

        val big = 18 * d

        val small = 4 * d

        val bg = GradientDrawable()

        bg.setColor(if (mine) 0xFF2563EB.toInt() else 0xFFFFFFFF.toInt())

        if (!mine) bg.setStroke(1, 0xFFDDE2EA.toInt())

        bg.cornerRadii = if (mine)

            floatArrayOf(big, big, big, big, small, small, big, big)

        else

            floatArrayOf(big, big, big, big, big, big, small, small)

        tv.background = bg

        val lp = LinearLayout.LayoutParams(

            ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT

        )

        val m = (5 * d).toInt()

        lp.setMargins(m, m, m, m)

        lp.gravity = if (mine) Gravity.END else Gravity.START

        tv.layoutParams = lp

        chat.addView(tv)

        scroll.post { scroll.fullScroll(View.FOCUS_DOWN) }

        return tv

    }

}

