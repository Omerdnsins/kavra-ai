package com.kavra.app

import android.app.AlertDialog
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.TextView

object TrollOverlay {
    fun trigger(c: Context, speak: (String) -> Unit) {
        AnimHelper.vibrate(c, 500)
        val d = c.resources.displayMetrics.density
        val box = LinearLayout(c).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setBackgroundColor(Color.parseColor("#DC2626"))
            val p = (24 * d).toInt()
            setPadding(p, p, p, p)
        }
        val emoji = TextView(c).apply {
            text = "😂🚨🤣"
            textSize = 48f
            gravity = Gravity.CENTER
        }
        val title = TextView(c).apply {
            text = "TROLLENDİN!"
            textSize = 34f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.YELLOW)
            gravity = Gravity.CENTER
            setPadding(0, (12 * d).toInt(), 0, (12 * d).toInt())
        }
        val msg = TextView(c).apply {
            text = "Ödev modu şifresi sandın değil mi?\nKopya yok, ödevini kendin çözmen lazım kanka! 😎"
            textSize = 17f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
        }
        box.addView(emoji)
        box.addView(title)
        box.addView(msg)

        AnimHelper.shake(title)
        speak("Tebrikler, başarıyla trollendin! Ödevini kendin çözmen lazım!")

        AlertDialog.Builder(c)
            .setView(box)
            .setCancelable(false)
            .setPositiveButton("Tamam Derse Dönüyorum 😅", null)
            .show()
    }
}
