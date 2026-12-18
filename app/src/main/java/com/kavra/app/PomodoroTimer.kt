package com.kavra.app

import android.app.AlertDialog
import android.content.Context
import android.os.CountDownTimer
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

object PomodoroTimer {
    private var timer: CountDownTimer? = null
    private var running = false
    private var remainingMs = 25 * 60 * 1000L

    fun show(c: Context, onXpGain: () -> Unit) {
        val d = c.resources.displayMetrics.density
        val box = LinearLayout(c).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            val p = (20 * d).toInt()
            setPadding(p, p, p, p)
        }
        val tv = TextView(c).apply {
            text = format(remainingMs)
            textSize = 42f
            gravity = Gravity.CENTER
            setTextColor(0xFF1E3A8A.toInt())
        }
        val sub = TextView(c).apply {
            text = if (running) "Odaklanma sürüyor... Hedef: +30 XP" else "25 dakikalık kesintisiz çalışma seansı"
            textSize = 14f
            gravity = Gravity.CENTER
            setTextColor(0xFF475569.toInt())
        }
        box.addView(tv)
        box.addView(sub)

        val dlg = AlertDialog.Builder(c)
            .setTitle("⏱️ Kavra Odak Sayacı")
            .setView(box)
            .setPositiveButton(if (running) "Durdur" else "Başlat") { _, _ ->
                if (running) {
                    timer?.cancel()
                    running = false
                    Toast.makeText(c, "Sayaç duraklatıldı.", Toast.LENGTH_SHORT).show()
                } else {
                    running = true
                    timer?.cancel()
                    timer = object : CountDownTimer(remainingMs, 1000L) {
                        override fun onTick(ms: Long) { remainingMs = ms }
                        override fun onFinish() {
                            running = false
                            remainingMs = 25 * 60 * 1000L
                            Store.addXp(c, 30)
                            AnimHelper.vibrate(c, 400)
                            onXpGain()
                            Toast.makeText(c, "🎉 25 dk odaklanma tamamlandı! +30 XP kazandın!", Toast.LENGTH_LONG).show()
                        }
                    }.start()
                    Toast.makeText(c, "25 dk odak sayacı başladı!", Toast.LENGTH_SHORT).show()
                }
            }
            .setNeutralButton("Sıfırla") { _, _ ->
                timer?.cancel()
                running = false
                remainingMs = 25 * 60 * 1000L
            }
            .setNegativeButton("Kapat", null)
            .show()

        if (running) {
            timer?.cancel()
            timer = object : CountDownTimer(remainingMs, 1000L) {
                override fun onTick(ms: Long) {
                    remainingMs = ms
                    if (dlg.isShowing) tv.text = format(ms)
                }
                override fun onFinish() {
                    running = false
                    remainingMs = 25 * 60 * 1000L
                    Store.addXp(c, 30)
                    AnimHelper.vibrate(c, 400)
                    onXpGain()
                    if (dlg.isShowing) dlg.dismiss()
                    Toast.makeText(c, "🎉 Odaklanma bitti! +30 XP!", Toast.LENGTH_LONG).show()
                }
            }.start()
        }
    }

    private fun format(ms: Long): String {
        val sec = ms / 1000
        return "%02d:%02d".format(sec / 60, sec % 60)
    }
}
