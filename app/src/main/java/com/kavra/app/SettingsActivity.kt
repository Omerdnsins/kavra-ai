package com.kavra.app

import android.app.Activity
import android.app.AlertDialog
import android.content.ClipData
import android.content.Intent
import android.os.Bundle
import android.text.InputType
import android.view.WindowManager
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import java.io.File

class SettingsActivity : Activity() {
    private val REQ_IMPORT = 41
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
        val remind = getSharedPreferences("remind", 0)
        findViewById<android.widget.Switch>(R.id.swRemind).apply {
            isChecked = remind.getBoolean("on", false)
            setOnCheckedChangeListener { _, on ->
                remind.edit().putBoolean("on", on).apply()
                Reminder.set(this@SettingsActivity, on)
                if (on && android.os.Build.VERSION.SDK_INT >= 33) requestPermissions(arrayOf("android.permission.POST_NOTIFICATIONS"), 78)
            }
        }
        val odev = getSharedPreferences("odev", 0)
        findViewById<android.widget.Switch>(R.id.swOdev).apply {
            isChecked = odev.getBoolean("on", false)
            setOnCheckedChangeListener { _, on -> odev.edit().putBoolean("on", on).apply() }
        }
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
            val pwBox = EditText(this).apply {
                hint = "Yedek şifresi belirle (isteğe bağlı, önerilir)"
                inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
            }
            AlertDialog.Builder(this)
                .setTitle("🔐 Şifreli Yedek Oluştur")
                .setMessage("Yedek dosyasını AES-256 ile kilitlemek için bir şifre belirle:")
                .setView(pwBox)
                .setPositiveButton("Gönder") { _, _ ->
                    shareBackup(pwBox.text.toString())
                }
                .setNegativeButton("Vazgeç", null)
                .show()
        }
        findViewById<Button>(R.id.btnImport).setOnClickListener {
            val pick = Intent(Intent.ACTION_OPEN_DOCUMENT)
                .addCategory(Intent.CATEGORY_OPENABLE)
                .setType("*/*")
            startActivityForResult(pick, REQ_IMPORT)
        }
        btnShield.setOnClickListener {
            val next = !Store.screenShield(this)
            Store.setScreenShield(this, next)
            refresh()
            Toast.makeText(this, if (next) "Ekran Kalkanı açıldı" else "Ekran Kalkanı kapatıldı", Toast.LENGTH_SHORT).show()
        }
        btnShield.setOnLongClickListener {
            showPinDialog()
            true
        }
        findViewById<Button>(R.id.btnChatClear).setOnClickListener {
            Store.clearChat(this)
            Toast.makeText(this, "Sohbet temizlendi", Toast.LENGTH_SHORT).show()
        }
        findViewById<Button>(R.id.btnWipe).setOnClickListener {
            confirm("Anahtar, profil, hata defteri, seviye ve sohbet dahil her şey silinecek. Emin misin?") {
                runCatching { KeyVault.clear(this) }
                Store.wipe(this); Decks.wipe(this); MistakeStore.wipe(this)
                refresh()
                Toast.makeText(this, "Tüm veriler silindi", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun shareBackup(password: String) {
        File(cacheDir, BackupProvider.NAME).writeText(BackupManager.exportData(this, password))
        val send = Intent(Intent.ACTION_SEND)
            .setType("text/plain")
            .putExtra(Intent.EXTRA_STREAM, BackupProvider.URI)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        send.clipData = ClipData.newRawUri("Kavra Yedek", BackupProvider.URI)
        startActivity(Intent.createChooser(send, "Bluetooth veya Quick Share seç"))
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        val uri = data?.data ?: return
        if (requestCode != REQ_IMPORT || resultCode != RESULT_OK) return
        val raw = runCatching {
            contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
        }.getOrNull()
        if (raw == null) {
            Toast.makeText(this, "✖ Dosya okunamadı.", Toast.LENGTH_SHORT).show()
            return
        }
        val pwBox = EditText(this).apply {
            hint = "Yedek şifresi (şifreliyse gir)"
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
        }
        AlertDialog.Builder(this)
            .setTitle("Yedekten Geri Yükle")
            .setView(pwBox)
            .setPositiveButton("Yükle") { _, _ ->
                val ok = BackupManager.importData(this, raw, pwBox.text.toString())
                if (ok) refresh()
                val msg = if (ok) "✔ Tüm veriler başarıyla yüklendi!" else "✖ Hatalı dosya veya yanlış şifre."
                Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Vazgeç", null)
            .show()
    }

    private fun showPinDialog() {
        val layout = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(40, 20, 40, 10) }
        val pin1 = EditText(this).apply {
            hint = "Ana Giriş PIN'i (boş bırakırsan kilit kapanır)"
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD
        }
        val pin2 = EditText(this).apply {
            hint = "Sahte / Panik PIN (misafir modu - isteğe bağlı)"
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD
        }
        layout.addView(pin1)
        layout.addView(pin2)
        AlertDialog.Builder(this)
            .setTitle("🔐 Uygulama PIN & Panik Kilidi")
            .setMessage("Ana PIN tüm verilerini açar. Panik PIN girilirse boş sahte hesap açılır.")
            .setView(layout)
            .setPositiveButton("Kaydet") { _, _ ->
                val p1 = pin1.text.toString().trim()
                val p2 = pin2.text.toString().trim()
                Store.setPinHash(this, if (p1.isEmpty()) "" else VaultCrypto.hashPin(p1))
                Store.setDecoyHash(this, if (p2.isEmpty()) "" else VaultCrypto.hashPin(p2))
                LockActivity.unlockedThisSession = true
                Toast.makeText(this, if (p1.isEmpty()) "PIN kilidi kapatıldı" else "✔ PIN ve güvenlik kilidi kaydedildi!", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("İptal", null)
            .show()
    }

    override fun onResume() {
        super.onResume()
        refresh()
    }

    private fun ageLabel(a: Int): String = "$a yaş seviyesi · ${Store.rank(this)} (${Store.xp(this)} XP · 🔥${Store.streak(this)} gün)"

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
        val pinState = if (Store.pinHash(this).isNotEmpty()) "PIN Açık" else "PIN Kapalı (Basılı Tut: PIN Ayarla)"
        btnShield.text = (if (Store.screenShield(this)) "Ekran Kalkanı: Açık 🔒 · " else "Ekran Kalkanı: Kapalı · ") + pinState
        val a = Store.age(this)
        seek.progress = (a - 3).coerceIn(0, 57)
        tvAge.text = ageLabel(a)
        val p = Store.profile(this)
        tvProfile.text = if (p.isBlank()) "Henüz profil yok. Ayna Testi ile oluşturabilirsin." else p
    }
}
