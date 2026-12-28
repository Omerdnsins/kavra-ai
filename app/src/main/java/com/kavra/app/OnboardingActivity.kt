package com.kavra.app

import android.app.Activity
import android.content.ClipboardManager
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast

class OnboardingActivity : Activity() {
    private var step = 0
    private lateinit var progressBar: ProgressBar
    private lateinit var tvStepBadge: TextView
    private lateinit var tvTitle: TextView
    private lateinit var tvSubtitle: TextView
    private lateinit var stepContainer: LinearLayout
    private lateinit var btnBack: Button
    private lateinit var btnNext: Button

    private var userName = ""
    private var userAge = 15
    private var selectedGoalIdx = 0
    private var keyVerified = false

    private val goals = listOf(
        "Okul dersleri ve yazılılara hazırlık",
        "LGS / YKS sınav maratonu",
        "Konuları sıfırdan ve mantığıyla öğrenmek",
        "İngilizce ve genel kültür gelişimi"
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        RemoteConfig.syncAsync(this)
        userName = Store.userName(this).let { if (it == "Öğrenci") "" else it }
        userAge = Store.age(this).coerceIn(3, 60)
        keyVerified = runCatching { KeyVault.has(this) }.getOrDefault(false)

        val d = resources.displayMetrics.density
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#131314"))
        }

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#1D4ED8"))
            val p = (20 * d).toInt()
            setPadding(p, p, p, p)
        }

        tvStepBadge = TextView(this).apply {
            textSize = 12f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#93C5FD"))
        }
        header.addView(tvStepBadge)

        progressBar = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 100
            progress = 25
        }
        header.addView(progressBar, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, (8 * d).toInt()).apply {
            topMargin = (6 * d).toInt()
            bottomMargin = (12 * d).toInt()
        })

        tvTitle = TextView(this).apply {
            textSize = 23f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.WHITE)
        }
        header.addView(tvTitle)

        tvSubtitle = TextView(this).apply {
            textSize = 14f
            setTextColor(Color.parseColor("#DBEAFE"))
            setPadding(0, (4 * d).toInt(), 0, 0)
        }
        header.addView(tvSubtitle)
        root.addView(header)

        val scroll = ScrollView(this)
        stepContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            val p = (18 * d).toInt()
            setPadding(p, p, p, p)
        }
        scroll.addView(stepContainer)
        root.addView(scroll, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))

        val navBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setBackgroundColor(Color.parseColor("#1E1F20"))
            val p = (14 * d).toInt()
            setPadding(p, p, p, p)
        }

        btnBack = Button(this).apply {
            text = "← Geri"; setTextColor(Color.WHITE); setBackgroundColor(Color.parseColor("#334155"))
            setOnClickListener {
                if (step > 0) {
                    step--
                    renderStep()
                }
            }
        }
        btnNext = Button(this).apply {
            text = "İleri →"; setTextColor(Color.WHITE); setBackgroundColor(Color.parseColor("#2563EB"))
        }

        navBar.addView(btnBack, LinearLayout.LayoutParams(0, (48 * d).toInt(), 1f).apply {
            rightMargin = (8 * d).toInt()
        })
        navBar.addView(btnNext, LinearLayout.LayoutParams(0, (48 * d).toInt(), 2f))
        root.addView(navBar)

        setContentView(root)
        renderStep()
    }

    private fun cardBox(): LinearLayout {
        val d = resources.displayMetrics.density
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#1E1F20"))
            val p = (16 * d).toInt()
            setPadding(p, p, p, p)
        }
    }

    private fun renderStep() {
        val d = resources.displayMetrics.density
        stepContainer.removeAllViews()
        progressBar.progress = (step + 1) * 25
        tvStepBadge.text = "ADIM ${step + 1} / 4"
        btnBack.visibility = if (step == 0) View.GONE else View.VISIBLE

        when (step) {
            0 -> {
                tvTitle.text = "Kavra AI'ya Hoş Geldin 👋"
                tvSubtitle.text = "Sana özel yapay zekâ ders koçunu birkaç adımda hazırlayalım."
                btnNext.text = "Devam Et →"; setTextColor(Color.WHITE); setBackgroundColor(Color.parseColor("#2563EB"))

                val card = cardBox()
                card.addView(TextView(this).apply {
                    text = "Sana nasıl hitap edelim?"
                    textSize = 16f
                    setTypeface(null, Typeface.BOLD)
                    setTextColor(Color.parseColor("#A8C7FA"))
                })
                val etName = EditText(this).apply {
                    hint = "Adın veya takma adın (örn: Ali)"
                    setTextColor(Color.WHITE)
                    setHintTextColor(Color.GRAY)
                    setText(userName)
                }
                card.addView(etName)

                card.addView(TextView(this).apply {
                    text = "✨ Kavra AI neler yapabilir?\n• Sorularını adım adım ve mantığıyla çözer\n• Flash kartlar ve hata defteri ile eksiklerini kapatır\n• Sesli sohbet ve beyaz tahta ile konuları görselleştirir"
                    textSize = 13f
                    setTextColor(Color.parseColor("#CBD5E1"))
                    setPadding(0, (14 * d).toInt(), 0, 0)
                })
                stepContainer.addView(card)

                btnNext.setOnClickListener {
                    userName = etName.text.toString().trim().ifEmpty { "Öğrenci" }
                    Store.setUserName(this, userName)
                    step = 1
                    renderStep()
                }
            }

            1 -> {
                tvTitle.text = "Seviye ve Hedefin 🎯"
                tvSubtitle.text = "Anlatım dilini yaşına ve sınav hedefine göre ayarlayalım."
                btnNext.text = "API Kurulumuna Geç →"; setTextColor(Color.WHITE); setBackgroundColor(Color.parseColor("#2563EB"))

                val cAge = cardBox()
                val tvAge = TextView(this).apply {
                    text = ageText(userAge)
                    textSize = 16f
                    setTypeface(null, Typeface.BOLD)
                    setTextColor(Color.parseColor("#A8C7FA"))
                }
                val seek = SeekBar(this).apply {
                    max = 57
                    progress = userAge - 3
                    setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                        override fun onProgressChanged(s: SeekBar?, p: Int, fromUser: Boolean) {
                            userAge = p + 3
                            tvAge.text = ageText(userAge)
                        }
                        override fun onStartTrackingTouch(s: SeekBar?) {}
                        override fun onStopTrackingTouch(s: SeekBar?) {}
                    })
                }
                cAge.addView(tvAge)
                cAge.addView(seek)
                stepContainer.addView(cAge)

                val cGoal = cardBox()
                cGoal.addView(TextView(this).apply {
                    text = "Ana hedefin hangisi?"
                    textSize = 16f
                    setTypeface(null, Typeface.BOLD)
                    setTextColor(Color.parseColor("#A8C7FA"))
                })
                val rg = RadioGroup(this)
                goals.forEachIndexed { idx, g ->
                    rg.addView(RadioButton(this).apply {
                        text = g
                        id = 2000 + idx
                        setTextColor(Color.parseColor("#E3E3E3"))
                        isChecked = idx == selectedGoalIdx
                    })
                }
                cGoal.addView(rg)
                stepContainer.addView(cGoal, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                    topMargin = (12 * d).toInt()
                })

                btnNext.setOnClickListener {
                    selectedGoalIdx = (rg.checkedRadioButtonId - 2000).coerceIn(0, goals.size - 1)
                    Store.setAge(this, userAge)
                    step = 2
                    renderStep()
                }
            }

            2 -> {
                tvTitle.text = "Ücretsiz API Anahtarı 🔑"
                tvSubtitle.text = "Yapay zekâyı çalıştırmak için 1 dakikada ücretsiz Google Gemini anahtarı al."
                btnNext.text = if (keyVerified) "Son Adıma Geç →" else "Şimdilik Atla →"

                val guideCard = cardBox()
                guideCard.addView(TextView(this).apply {
                    text = "Adım Adım Nasıl Alınır?"
                    textSize = 16f
                    setTypeface(null, Typeface.BOLD)
                    setTextColor(Color.parseColor("#A8C7FA"))
                })

                RemoteConfig.apiGuideSteps(this).forEach { s ->
                    guideCard.addView(TextView(this).apply {
                        text = s
                        textSize = 13.5f
                        setTextColor(Color.parseColor("#E3E3E3"))
                        setPadding(0, (8 * d).toInt(), 0, 0)
                    })
                }

                val btnOpenStudio = Button(this).apply {
                    text = "🌐 Google AI Studio Aç (Ücretsiz)"; setTextColor(Color.WHITE); setBackgroundColor(Color.parseColor("#2563EB"))
                    setOnClickListener {
                        runCatching {
                            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://aistudio.google.com/apikey")))
                        }.onFailure {
                            Toast.makeText(this@OnboardingActivity, "Tarayıcıdan aistudio.google.com/apikey adresine git.", Toast.LENGTH_LONG).show()
                        }
                    }
                }
                guideCard.addView(btnOpenStudio, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, (46 * d).toInt()).apply {
                    topMargin = (14 * d).toInt()
                })
                stepContainer.addView(guideCard)

                val keyCard = cardBox()
                keyCard.addView(TextView(this).apply {
                    text = "Anahtarı Buraya Yapıştır ve Test Et"
                    textSize = 15f
                    setTypeface(null, Typeface.BOLD)
                    setTextColor(Color.parseColor("#A8C7FA"))
                })

                val etKey = EditText(this).apply {
                    hint = "AIzaSy..."
                    setTextColor(Color.WHITE)
                    setHintTextColor(Color.GRAY)
                }
                keyCard.addView(etKey)

                val tvStatus = TextView(this).apply {
                    text = if (keyVerified) "✔ Kayıtlı ve doğrulanmış bir API anahtarın zaten var!" else "Durum: Anahtar bekleniyor"
                    textSize = 13f
                    setTextColor(if (keyVerified) Color.parseColor("#4ADE80") else Color.parseColor("#94A3B8"))
                    setPadding(0, (6 * d).toInt(), 0, (8 * d).toInt())
                }
                keyCard.addView(tvStatus)

                val rowBtns = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
                val btnPaste = Button(this).apply {
                    text = "📋 Yapıştır"; setTextColor(Color.WHITE); setBackgroundColor(Color.parseColor("#334155"))
                    setOnClickListener {
                        val cm = getSystemService(CLIPBOARD_SERVICE) as ClipboardManager
                        val clip = cm.primaryClip
                        val k = if (clip != null && clip.itemCount > 0) clip.getItemAt(0).coerceToText(this@OnboardingActivity).toString().trim() else ""
                        if (k.isEmpty()) {
                            tvStatus.text = "Panoda kopyalanmış metin bulunamadı."
                        } else {
                            etKey.setText(k)
                            tvStatus.text = "Yapıştırıldı (${k.length} karakter). Şimdi Doğrula'ya bas."
                        }
                    }
                }
                val btnVerify = Button(this).apply {
                    text = "✔ Doğrula ve Kaydet"; setTextColor(Color.WHITE); setBackgroundColor(Color.parseColor("#16A34A"))
                    setOnClickListener {
                        val k = etKey.text.toString().trim()
                        if (k.length < 20) {
                            tvStatus.text = "✖ Anahtar çok kısa görünüyor."
                            return@setOnClickListener
                        }
                        isEnabled = false
                        tvStatus.text = "⏳ Google sunucularında test ediliyor..."
                        Thread {
                            val r = runCatching { Gemini.testKey(k) }
                            runOnUiThread {
                                isEnabled = true
                                r.onSuccess {
                                    if (runCatching { KeyVault.save(this@OnboardingActivity, k) }.isSuccess) {
                                        keyVerified = true
                                        etKey.setText("")
                                        tvStatus.setTextColor(Color.parseColor("#4ADE80"))
                                        tvStatus.text = "✔ Anahtar doğrulandı ve şifreli kaydedildi!"
                                        btnNext.text = "Son Adıma Geç →"
                                    } else {
                                        tvStatus.text = "✖ Anahtar geçerli ama cihaza kaydedilemedi."
                                    }
                                }.onFailure {
                                    tvStatus.setTextColor(Color.parseColor("#F87171"))
                                    tvStatus.text = "✖ " + Gemini.friendly(it)
                                }
                            }
                        }.start()
                    }
                }
                rowBtns.addView(btnPaste, LinearLayout.LayoutParams(0, (44 * d).toInt(), 1f).apply { rightMargin = (6 * d).toInt() })
                rowBtns.addView(btnVerify, LinearLayout.LayoutParams(0, (44 * d).toInt(), 1.4f))
                keyCard.addView(rowBtns)

                stepContainer.addView(keyCard, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                    topMargin = (12 * d).toInt()
                })

                btnNext.setOnClickListener {
                    step = 3
                    renderStep()
                }
            }

            3 -> {
                tvTitle.text = "Her Şey Hazır, $userName! 🚀"
                tvSubtitle.text = "Kişisel profilin ve bulut yapılandırman tamamlandı."
                btnNext.text = "🎓 Derse Başla"; setTextColor(Color.WHITE); setBackgroundColor(Color.parseColor("#16A34A"))

                val summary = cardBox()
                summary.addView(TextView(this).apply {
                    text = "📋 Kurulum Özeti"
                    textSize = 17f
                    setTypeface(null, Typeface.BOLD)
                    setTextColor(Color.parseColor("#A8C7FA"))
                })
                summary.addView(TextView(this).apply {
                    val keyState = if (keyVerified) "✔ Aktif ve Şifreli" else "⚠️ Henüz eklenmedi (Ayarlar'dan ekleyebilirsin)"
                    text = "• Öğrenci: $userName\n" +
                        "• Seviye: ${ageText(userAge)}\n" +
                        "• Hedef: ${goals[selectedGoalIdx]}\n" +
                        "• API Anahtarı: $keyState\n" +
                        "• Canlı Bulut Senkronizasyonu: Aktif (APK indirmeden görünüm ve sistem yamaları otomatik alınır)"
                    textSize = 14f
                    setTextColor(Color.parseColor("#E3E3E3"))
                    setPadding(0, (10 * d).toInt(), 0, 0)
                })
                stepContainer.addView(summary)

                btnNext.setOnClickListener {
                    val goal = goals[selectedGoalIdx]
                    Store.setUserName(this, userName)
                    Store.setAge(this, userAge)
                    Store.setOnboardingDone(this, true)
                    val initProf = "Öğrenci adı: $userName. Yaş seviyesi: $userAge. Hedef: $goal."
                    if (Store.profile(this).isBlank()) {
                        Store.setProfile(this, initProf)
                    }
                    finish()
                }
            }
        }
    }

    private fun ageText(a: Int): String {
        val grp = when {
            a <= 7 -> "Okul Öncesi / İlkokul Başlangıç"
            a <= 14 -> "İlkokul / Ortaokul"
            a <= 18 -> "Lise"
            else -> "Üniversite / Yetişkin"
        }
        return "$a yaş ($grp)"
    }
}
