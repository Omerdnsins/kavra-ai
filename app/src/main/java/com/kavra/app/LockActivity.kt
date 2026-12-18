package com.kavra.app

import android.app.Activity
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.view.WindowManager
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView

class LockActivity : Activity() {
    companion object {
        var unlockedThisSession = false
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Store.screenShield(this)) {
            window.setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE)
        }
        val d = resources.displayMetrics.density
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setBackgroundColor(Color.parseColor("#0F172A"))
            val p = (28 * d).toInt()
            setPadding(p, p, p, p)
        }
        val title = TextView(this).apply {
            text = "🔐 Kavra Kilitli"
            textSize = 26f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
        }
        val sub = TextView(this).apply {
            text = "Devam etmek için PIN kodunu gir"
            textSize = 15f
            setTextColor(Color.parseColor("#94A3B8"))
            gravity = Gravity.CENTER
            setPadding(0, (8 * d).toInt(), 0, (20 * d).toInt())
        }
        val input = EditText(this).apply {
            hint = "••••"
            textSize = 24f
            gravity = Gravity.CENTER
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD
            setTextColor(Color.WHITE)
            setHintTextColor(Color.GRAY)
        }
        val status = TextView(this).apply {
            text = ""
            textSize = 14f
            setTextColor(Color.parseColor("#F87171"))
            gravity = Gravity.CENTER
            setPadding(0, (8 * d).toInt(), 0, (12 * d).toInt())
        }
        val btn = Button(this, null, 0, R.style.BtnPrimary).apply {
            text = "Kilidi Aç"
            setOnClickListener {
                val entered = input.text.toString().trim()
                val h = VaultCrypto.hashPin(entered)
                val realH = Store.pinHash(this@LockActivity)
                val decoyH = Store.decoyHash(this@LockActivity)
                when {
                    h == realH -> {
                        Store.decoyActive = false
                        unlockedThisSession = true
                        finish()
                    }
                    decoyH.isNotEmpty() && h == decoyH -> {
                        Store.decoyActive = true
                        unlockedThisSession = true
                        finish()
                    }
                    else -> {
                        status.text = "Hatalı PIN!"
                        AnimHelper.shake(input)
                        AnimHelper.vibrate(this@LockActivity, 180)
                    }
                }
            }
        }
        root.addView(title)
        root.addView(sub)
        root.addView(input)
        root.addView(status)
        root.addView(btn)
        setContentView(root)
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        moveTaskToBack(true)
    }
}
