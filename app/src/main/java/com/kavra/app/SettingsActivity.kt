package com.kavra.app

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast

class SettingsActivity : Activity() {
    private lateinit var tvKey: TextView
    private lateinit var tvAge: TextView
    private lateinit var tvProfile: TextView
    private lateinit var seek: SeekBar
    private lateinit var btnKeyDelete: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)
        tvKey = findViewById(R.id.tvKey)
        tvAge = findViewById(R.id.tvAge)
        tvProfile = findViewById(R.id.tvProfile)
        seek = findViewById(R.id.seekAge)
        btnKeyDelete = findViewById(R.id.btnKeyDelete)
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
        findViewById<Button>(R.id.btnChatClear).setOnClickListener {
            Store.clearChat(this)
            Toast.makeText(this, "Sohbet temizlendi", Toast.LENGTH_SHORT).show()
        }
        findViewById<Button>(R.id.btnWipe).setOnClickListener {
            confirm("Anahtar, profil, seviye ve sohbet dahil her şey silinecek. Emin misin?") {
                runCatching { KeyVault.clear(this) }
                Store.wipe(this); Decks.wipe(this); Decks.wipe(this)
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
            "✔ Anahtar kayıtlı. Şifreli saklanıyor, güvenlik için bir daha gösterilmez."
        else
            "✖ Henüz anahtar yok. Aşağıdaki düğme adım adım gösterir."
        btnKeyDelete.isEnabled = has
        val a = Store.age(this)
        seek.progress = (a - 3).coerceIn(0, 57)
        tvAge.text = ageLabel(a)
        val p = Store.profile(this)
        tvProfile.text = if (p.isBlank()) "Henüz profil yok. Ayna Testi ile oluşturabilirsin." else p
    }
}
