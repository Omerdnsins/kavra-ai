package com.kavra.app

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.TextView

class OnboardingActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val d = resources.displayMetrics.density
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#131314"))
        }

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundResource(R.drawable.bg_header)
            val p = (20 * d).toInt()
            setPadding(p, p, p, p)
        }
        header.addView(TextView(this).apply {
            text = "Kavra AI'ya Hoş Geldin 👋"
            textSize = 24f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.WHITE)
        })
        header.addView(TextView(this).apply {
            text = "Sana özel yapay zekâ koçunu 30 saniyede hazırlayalım."
            textSize = 14f
            setTextColor(Color.parseColor("#DBEAFE"))
        })
        root.addView(header)

        val scroll = ScrollView(this)
        val body = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            val p = (18 * d).toInt()
            setPadding(p, p, p, p)
        }

        fun cardBox(): LinearLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundResource(R.drawable.bg_card)
            val p = (16 * d).toInt()
            setPadding(p, p, p, p)
        }

        val c1 = cardBox()
        c1.addView(TextView(this).apply {
            text = "1. Sana nasıl hitap edelim?"
            textSize = 16f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#A8C7FA"))
        })
        val etName = EditText(this).apply {
            hint = "Adın veya takma adın (örn: Ali)"
            setTextColor(Color.WHITE)
            setHintTextColor(Color.GRAY)
            setText(Store.userName(this@OnboardingActivity))
        }
        c1.addView(etName)
        body.addView(c1)

        val c2 = cardBox()
        val tvAgeVal = TextView(this).apply {
            text = "2. Yaş / Sınıf Seviyesi: 15 yaş (Lise)"
            textSize = 16f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#A8C7FA"))
        }
        val seek = SeekBar(this).apply {
            max = 57
            progress = (Store.age(this@OnboardingActivity).coerceAtLeast(15) - 3)
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(s: SeekBar?, p: Int, fromUser: Boolean) {
                    val a = p + 3
                    val grp = when {
                        a <= 7 -> "Okul Öncesi / İlkokul Başlangıç"
                        a <= 14 -> "İlkokul / Ortaokul"
                        a <= 18 -> "Lise"
                        else -> "Üniversite / Yetişkin"
                    }
                    tvAgeVal.text = "2. Yaş / Sınıf Seviyesi: $a yaş ($grp)"
                }
                override fun onStartTrackingTouch(s: SeekBar?) {}
                override fun onStopTrackingTouch(s: SeekBar?) {}
            })
        }
        c2.addView(tvAgeVal)
        c2.addView(seek)
        val lp2 = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            topMargin = (12 * d).toInt()
        }
        body.addView(c2, lp2)

        val c3 = cardBox()
        c3.addView(TextView(this).apply {
            text = "3. Ana hedefin nedir?"
            textSize = 16f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#A8C7FA"))
        })
        val goals = listOf(
            "Okul dersleri ve yazılılara hazırlık",
            "LGS / YKS sınav maratonu",
            "Konuları sıfırdan ve mantığıyla öğrenmek",
            "İngilizce ve genel kültür gelişimi"
        )
        val rg = RadioGroup(this)
        goals.forEachIndexed { idx, g ->
            val rb = RadioButton(this).apply {
                text = g
                id = 1000 + idx
                setTextColor(Color.parseColor("#E3E3E3"))
                isChecked = idx == 0
            }
            rg.addView(rb)
        }
        c3.addView(rg)
        body.addView(c3, lp2)

        val btnStart = Button(this, null, 0, R.style.BtnPrimary).apply {
            text = "🚀 Kurulumu Tamamla ve Tanışalım"
            setOnClickListener {
                val name = etName.text.toString().trim().ifEmpty { "Öğrenci" }
                val age = seek.progress + 3
                val selectedGoal = goals.getOrElse(rg.checkedRadioButtonId - 1000) { goals[0] }
                Store.setUserName(this@OnboardingActivity, name)
                Store.setAge(this@OnboardingActivity, age)
                Store.setOnboardingDone(this@OnboardingActivity, true)
                val initProf = "Öğrenci adı: $name. Yaş seviyesi: $age. Hedef: $selectedGoal."
                if (Store.profile(this@OnboardingActivity).isBlank()) {
                    Store.setProfile(this@OnboardingActivity, initProf)
                }
                Results.setPending(
                    this@OnboardingActivity,
                    "[TANIMLAMA KONUŞMASI BAŞLAT] Merhaba! Ben $name, $age yaşındayım ve hedefim: $selectedGoal. Beni daha iyi tanıman ve bana özel ders profili çıkarman için bana sırayla 3 kısa tanışma sorusu sor!"
                )
                if (!KeyVault.has(this@OnboardingActivity)) {
                    startActivity(Intent(this@OnboardingActivity, KeyGuideActivity::class.java))
                }
                finish()
            }
        }
        val btnSkip = Button(this, null, 0, R.style.BtnAlt).apply {
            text = "Şimdilik Atla"
            setOnClickListener {
                Store.setOnboardingDone(this@OnboardingActivity, true)
                finish()
            }
        }
        val blp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, (52 * d).toInt()).apply {
            topMargin = (16 * d).toInt()
        }
        body.addView(btnStart, blp)
        body.addView(btnSkip, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, (46 * d).toInt()).apply {
            topMargin = (8 * d).toInt()
        })

        scroll.addView(body)
        root.addView(scroll, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        setContentView(root)
    }
}
