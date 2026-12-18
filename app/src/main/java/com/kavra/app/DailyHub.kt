package com.kavra.app

import android.app.AlertDialog
import android.app.DatePickerDialog
import android.content.Context
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object DailyHub {
    private fun p(c: Context) = KeyVault.securePrefs(c, "daily_hub_sec")
    private fun today(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    fun show(c: Context, onUpdate: () -> Unit) {
        val xp = Store.xp(c)
        val streak = Store.streak(c)
        val mistakes = MistakeStore.getAll(c).size
        val decks = Decks.load(c).size

        val targetName = p(c).getString("exam_name", "Hedef Sınav Belirlenmedi") ?: ""
        val targetMs = p(c).getLong("exam_ms", 0L)
        val countdownStr = if (targetMs > System.currentTimeMillis()) {
            val days = ((targetMs - System.currentTimeMillis()) / (1000L * 60 * 60 * 24)) + 1
            "⏳ $targetName: Kalan $days Gün!"
        } else {
            "⏳ Sınav Geri Sayımı: Henüz tarih seçilmedi"
        }

        val badges = ArrayList<String>()
        if (xp >= 50) badges.add("🌱 İlk Adım (50+ XP)")
        if (xp >= 300) badges.add("🔥 Azimli Öğrenci (300+ XP)")
        if (xp >= 800) badges.add("👑 Kavra Üstadı (800+ XP)")
        if (streak >= 3) badges.add("⚡ 3 Günlük Seri")
        if (decks >= 1) badges.add("🃏 Kart Koleksiyoneri")
        if (mistakes >= 1) badges.add("🔍 Hata Avcısı")
        val badgeText = if (badges.isEmpty()) "Henüz rozet yok (50 XP'de ilk rozet açılır!)" else badges.joinToString("\n")

        val claimed = p(c).getString("claimed_day", "") == today()
        val questStatus = if (claimed) "✔ Bugünün +40 XP ödülü alındı!" else "🎁 Günlük Giriş & Çalışma Ödülü Hazır (+40 XP)"

        val msg = "$countdownStr\n\n" +
            "🎯 GÜNLÜK DURUM:\n$questStatus\n\n" +
            "🏆 KAZANILAN ROZETLER:\n$badgeText"

        AlertDialog.Builder(c)
            .setTitle("🏆 Görevler, Rozetler & Geri Sayım")
            .setMessage(msg)
            .setPositiveButton(if (claimed) "Tamam" else "🎁 +40 XP Ödülü Al") { _, _ ->
                if (!claimed) {
                    p(c).edit().putString("claimed_day", today()).apply()
                    Store.addXp(c, 40)
                    onUpdate()
                    Toast.makeText(c, "🎉 +40 Bonus XP hesabına eklendi!", Toast.LENGTH_SHORT).show()
                }
            }
            .setNeutralButton("📅 Sınav Tarihi Seç") { _, _ ->
                pickExamDate(c, onUpdate)
            }
            .setNegativeButton("Kapat", null)
            .show()
    }

    private fun pickExamDate(c: Context, onUpdate: () -> Unit) {
        val et = EditText(c).apply { hint = "Sınav Adı (örn: YKS, LGS, Matematik Yazılısı)" }
        AlertDialog.Builder(c)
            .setTitle("Hedef Sınav Adı")
            .setView(et)
            .setPositiveButton("Tarih Seç") { _, _ ->
                val name = et.text.toString().trim().ifEmpty { "Hedef Sınav" }
                val cal = Calendar.getInstance()
                DatePickerDialog(c, { _, y, m, d ->
                    val target = Calendar.getInstance().apply { set(y, m, d, 9, 0, 0) }
                    p(c).edit().putString("exam_name", name).putLong("exam_ms", target.timeInMillis).apply()
                    Toast.makeText(c, "✔ $name geri sayımı kaydedildi!", Toast.LENGTH_SHORT).show()
                    show(c, onUpdate)
                }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show()
            }
            .setNegativeButton("İptal", null)
            .show()
    }
}
