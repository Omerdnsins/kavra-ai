package com.kavra.app

import android.app.Activity
import android.app.AlertDialog
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.os.Bundle
import android.view.WindowManager
import android.widget.Button
import android.widget.EditText
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast

class SettingsActivity : Activity() {
    private lateinit var tvKey: TextView
    private lateinit var tvAge: TextView
    private lateinit var tvProfile: TextView
    private lateinit var seek: SeekBar
    private lateinit var btnKeyDelete: Button
    private lateinit var btnShield: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Store.screenShield(this)) {
            window.setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE)
        }
        setContentView(R.layout.activity_settings)
        tvKey = findViewById(R.id.tvKey)
        tvAge = findViewById(R.id.tvAge)
        tvProfile = findViewById(R.id.tvProfile)
        seek = findViewById(R.id.seekAge)
        btnKeyDelete = findViewById(R.id.btnKeyDelete)
        btnShield = findViewById(R.id.btnShield)
        seek.max = 57

        seek.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(s: SeekBar?, p: Int, fromUser: Boolean) {
                tvAge.text = ageLabel(p + 3)
            }
            override fun onStartTrackingTouch(s: SeekBar?) {}
            override fun onStopTrackingTouch(s: SeekBar?) {
                Store.setAge(this@SettingsActivity, (s?.progress ?: 2) + 3)
            }
        })

        findViewById<Button>(R.id.btnKeyChange).setOnClickListener {
            startActivity(Intent(this, KeyGuideActivity::class.java))
        }
        btnKeyDelete.setOnClickListener {
            confirm("Kayıtlı anahtar silinsin mi?") {
                runCatching { KeyVault.clear(this) }
                refresh()
            }
        }
        findViewById<Button>(R.id.btnMirror).setOnClickListener {
            startActivity(Intent(this, MirrorActivity::class.java))
        }
        findViewById<Button>(R.id.btnProfileReset).setOnClickListener {
            confirm("Öğrenci profili sıfırlansın mı?") {
                Store.setProfile(this, "")
                refresh()
            }
        }
        findViewById<Button>(R.id.btnExport).setOnClickListener {
            val data = BackupManager.exportData(this)
            val cm = getSystemService(CLIPBOARD_SERVICE) as ClipboardManager
            cm.setPrimaryClip(ClipData.newPlainText("Kavra Yedek", data))
            Toast.makeText(this, "Yedek panoya kopyalandı! İstediğin yere yapıştırıp saklayabilirsin.", Toast.LENGTH_LONG).show()
        }
        findViewById<Button>(R.id.btnImport).setOnClickListener {
            val box = EditText(this)
            box.hint = "KAVRA_BACKUP::... metnini buraya yapıştır"
            AlertDialog.Builder(this)
                .setTitle("Yedekten Geri Yükle")
                .setView(box)
                .setPositiveButton("Yükle") { _, _ ->
                    if (BackupManager.importData(this, box.text.toString())) {
                        refresh()
                        Toast.makeText(this, "✔ Tüm veriler başarıyla yüklendi!", Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(this, "✖ Geçersiz yedek metni.", Toast.LENGTH_SHORT).show()
                    }
                }
                .setNegativeButton("Vazgeç", null)
                .show()
        }
        btnShield.setOnClickListener {
            val next = !Store.screenShield(this)
            Store.setScreenShield(this, next)
            refresh()
            Toast.makeText(this, if (next) "Ekran Kalkanı açıldı" else "Ekran Kalkanı kapatıldı", Toast.LENGTH_SHORT).show()
        }
        findViewById<Button>(R.id.btnChatClear).setOnClickListener {
            Store.clearChat(this)
            Toast.makeText(this, "Sohbet temizlendi", Toast.LENGTH_SHORT).show()
        }
        findViewById<Button>(R.id.btnWipe).setOnClickListener {
            confirm("Anahtar, profil, seviye ve sohbet dahil her şey silinecek. Emin misin?") {
                runCatching { KeyVault.clear(this) }
                Store.wipe(this); Decks.wipe(this)
                refresh()
                Toast.makeText(this, "Tüm veriler silindi", Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onResume() {
        super.onResume()
        refresh()
    }

    private fun ageLabel(a: Int): String = "$a yaş seviyesi"

    private fun confirm(msg: String, ok: () -> Unit) {
        AlertDialog.Builder(this)
            .setMessage(msg)
            .setPositiveButton("Evet") { _, _ -> ok() }
            .setNegativeButton("Vazgeç", null)
            .show()
    }

    private fun refresh() {
        val has = runCatching { KeyVault.has(this) }.getOrDefault(false)
        tvKey.text = if (has)
            "✔ Anahtar kayıtlı. AES-256 donanım şifresiyle korunuyor."
        else
            "✖ Henüz anahtar yok. Aşağıdaki düğme adım adım gösterir."
        btnKeyDelete.isEnabled = has
        btnShield.text = if (Store.screenShield(this)) "Ekran Görüntüsü Kalkanı: Açık 🔒" else "Ekran Görüntüsü Kalkanı: Kapalı"
        val a = Store.age(this)
        seek.progress = (a - 3).coerceIn(0, 57)
        tvAge.text = ageLabel(a)
        val p = Store.profile(this)
        tvProfile.text = if (p.isBlank()) "Henüz profil yok. Ayna Testi ile oluşturabilirsin." else p
    }
}
