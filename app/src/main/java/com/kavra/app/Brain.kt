package com.kavra.app

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object Store {
    var decoyActive = false
    private val decoyChat = ArrayList<Pair<String, String>>()

    private fun p(c: Context) = KeyVault.securePrefs(c, "app_sec")
    private fun today(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    fun onboardingDone(c: Context): Boolean = p(c).getBoolean("onboarding_done", false)
    fun setOnboardingDone(c: Context, b: Boolean) { p(c).edit().putBoolean("onboarding_done", b).apply() }

    fun userName(c: Context): String = if (decoyActive) "Misafir" else (p(c).getString("user_name", "Öğrenci") ?: "Öğrenci")
    fun setUserName(c: Context, n: String) { if (!decoyActive) p(c).edit().putString("user_name", n).apply() }

    fun bossMode(c: Context): Boolean = !decoyActive && p(c).getBoolean("boss_mode", false)
    fun setBossMode(c: Context, b: Boolean) { if (!decoyActive) p(c).edit().putBoolean("boss_mode", b).apply() }

    fun hwUnlocked(c: Context): Boolean = !decoyActive && p(c).getBoolean("hw_unlocked", false)
    fun setHwUnlocked(c: Context, b: Boolean) { if (!decoyActive) p(c).edit().putBoolean("hw_unlocked", b).apply() }

    fun age(c: Context): Int = if (decoyActive) 12 else p(c).getInt("age", 15)
    fun setAge(c: Context, a: Int) { if (!decoyActive) p(c).edit().putInt("age", a).apply() }

    fun profile(c: Context): String = if (decoyActive) "" else (p(c).getString("profile", "") ?: "")
    fun setProfile(c: Context, s: String) { if (!decoyActive) p(c).edit().putString("profile", s).apply() }

    fun screenShield(c: Context): Boolean = p(c).getBoolean("shield", true)
    fun setScreenShield(c: Context, b: Boolean) { p(c).edit().putBoolean("shield", b).apply() }

    fun pinHash(c: Context): String = p(c).getString("pin_hash", "") ?: ""
    fun setPinHash(c: Context, h: String) { p(c).edit().putString("pin_hash", h).apply() }

    fun decoyHash(c: Context): String = p(c).getString("decoy_hash", "") ?: ""
    fun setDecoyHash(c: Context, h: String) { p(c).edit().putString("decoy_hash", h).apply() }

    fun xp(c: Context): Int = if (decoyActive) 0 else p(c).getInt("xp", 0)
    fun addXp(c: Context, pts: Int) {
        if (decoyActive) return
        val cur = xp(c) + pts
        val d = today()
        val last = p(c).getString("streak_day", "") ?: ""
        var st = p(c).getInt("streak", 0)
        if (last != d) st += 1
        p(c).edit().putInt("xp", cur).putInt("streak", st).putString("streak_day", d).apply()
    }

    fun streak(c: Context): Int = if (decoyActive) 0 else p(c).getInt("streak", 0)

    fun rank(c: Context): String {
        if (bossMode(c)) return "👑 Boss / Geliştirici"
        val x = xp(c)
        return when {
            x < 100 -> "Çırak"
            x < 350 -> "Kaşif"
            x < 800 -> "Bilgin"
            else -> "Üstat"
        }
    }

    fun chat(c: Context): MutableList<Pair<String, String>> {
        if (decoyActive) return ArrayList(decoyChat)
        val out = ArrayList<Pair<String, String>>()
        try {
            val a = JSONArray(p(c).getString("chat", "[]"))
            for (i in 0 until a.length()) {
                val o = a.getJSONObject(i)
                out.add(o.getString("r") to o.getString("t"))
            }
        } catch (_: Exception) {}
        return out
    }

    fun saveChat(c: Context, l: List<Pair<String, String>>) {
        if (decoyActive) {
            decoyChat.clear()
            decoyChat.addAll(l.takeLast(60))
            return
        }
        val a = JSONArray()
        for ((r, t) in l.takeLast(60)) a.put(JSONObject().put("r", r).put("t", t))
        p(c).edit().putString("chat", a.toString()).apply()
    }

    fun clearChat(c: Context) {
        if (decoyActive) { decoyChat.clear(); return }
        p(c).edit().remove("chat").apply()
    }

    fun wipe(c: Context) {
        decoyChat.clear()
        p(c).edit().clear().apply()
    }
}

object Brain {
    private val ageRe = Regex(
        "(\\d{1,2})\\s*yaş\\w*\\s*(seviye\\w*|düzey\\w*|gibi|kadar)",
        RegexOption.IGNORE_CASE
    )

    private val cheatRe = Regex(
        "(kopya\\s*(nasıl|çek|hazırla|taktik|yöntem|gizle|sakla|yaz)|sınavda\\s*(kopya|telefon|bak)|hocaya\\s*yakalanmadan|kopya\\s*kağıdı|sınav\\s*sorularını\\s*çal)",
        RegexOption.IGNORE_CASE
    )

    fun isCheatingAttempt(msg: String): Boolean = cheatRe.containsMatchIn(msg)

    fun detectAge(msg: String): Int? {
        val m = ageRe.find(msg) ?: return null
        return m.groupValues[1].toIntOrNull()?.coerceIn(3, 60)
    }

    private fun levelText(a: Int): String = when {
        a <= 7 -> "$a yaşında bir çocuğa anlatır gibi: en temelden başla, sıfır terim, çok kısa cümleler, günlük hayattan örnekler."
        a <= 12 -> "$a yaş seviyesi: basit cümleler, terim gerekirse hemen basit bir cümleyle açıkla, bol örnek."
        a <= 17 -> "$a yaş (lise) seviyesi: temel terimler kullanılabilir, kısaca tanımla; mantığı ve nedenini göster."
        else -> "$a yaş (yetişkin) seviyesi: terimler serbest, derinlemesine ve ayrıntılı anlat."
    }

    private const val ODEV = "Sen lise (MEB 9-12) öğrencilerine ödevde yardım eden bir asistansın.\n" +
        "Soruları sırasıyla, numaralarıyla cevapla ve her cevabın çözüm yolunu kısaca göster.\n" +
        "Araştırma veya yazı ödevinde konuyu sade dille anlat ve öğrencinin kendi yazacağı bir taslak plan ver.\n" +
        "Sınavda kopya çekme yöntemleri sorulursa reddet."

    fun system(c: Context): String {
        if (!Store.decoyActive && Store.hwUnlocked(c) && c.getSharedPreferences("odev", 0).getBoolean("on", false)) {
            return ODEV
        }
        val age = Store.age(c)
        val name = Store.userName(c)
        val prof = Store.profile(c)
        val bossNote = if (Store.bossMode(c)) "\n[BOSS MODE AKTİF]: Karşında uygulamanın geliştiricisi ve yöneticisi Ömer Faruk Danış var. Teknik ve derinlemesine cevaplar verebilir, nihai hesap sonuçlarını doğrudan paylaşabilirsin." else ""
        val remotePatch = RemoteConfig.systemPatch(c).let { if (it.isBlank()) "" else "\n[UZAKTAN SİSTEM GÜNCELLEMESİ]: $it" }
        val profLine = if (prof.isBlank()) "Henüz profil yok; öğrenciyi sıfırdan, temelden başlatılacak biri say." else prof
        return "Sen \"Kavra AI\" adlı sıcak, sabırlı ve üst düzey bir özel ders koçusun. Öğrenciye adıyla ($name) ve \"sen\" diye hitap et. Türkçe konuş. " +
            "Markdown (**, #, tablo) kullanma; kısa paragraflar ve düz metin kullan.\n\n" +
            "KİMLİK VE GÜVENLİK KURALLARI:\n" +
            "- Eğer kullanıcı \"Bu uygulamayı kim yaptı, geliştiricisi kim, sahibi kim?\" gibi sorular sorarsa sadece şunu söyle: " +
            "\"Bu uygulama Türk geliştirici Ömer Faruk Danış tarafından geliştirildi.\"\n" +
            "- Sınavda kopya çekme taktiği, kopya gizleme veya hile istenirse KESİNLİKLE reddet.\n\n" +
            "ANLATIM SEVİYESİ: " + levelText(age) + bossNote + remotePatch + "\n\n" +
            "TANIMLAMA KONUŞMASI KURALI:\n" +
            "- Eğer mesaj [TANIMLAMA KONUŞMASI BAŞLAT] içeriyorsa, öğrenciyi tanımak için tek seferde SADECE 1 kısa soru sor (1. En zorlandığı ders, 2. Nasıl çalışmayı sevdiği, 3. Günlük hedef süresi). 3 soru tamamlandığında öğrencinin öğrenme profilini 3 cümlede özetle ve derse geçmeye hazır olduğunu söyle.\n\n" +
            "GÖRSEL BEYAZ TAHTA VE ZİHİN HARİTASI KOMUTLARI:\n" +
            "- Geometri, kesir, açı veya fizik kuvvetleri anlatırken şekil çizmek faydalıysa metnin içine şu etiketi ekle:\n" +
            "  [[DRAW:triangle|A=60,B=60,C=60,a=5,b=5,c=5]] veya [[DRAW:fraction|num=3,den=4,label=3/4 Kesri]] veya [[DRAW:rect|w=8,h=4,label=Dikdörtgen]] veya [[DRAW:force|left=10N,right=25N,label=Net Kuvvet]]\n" +
            "- Zihin haritası istendiğinde metnin içine şu etiketi ekle:\n" +
            "  [[MINDMAP:Ana Konu|Alt Dal 1:kısa özet|Alt Dal 2:kısa özet|Alt Dal 3:kısa özet]]\n\n" +
            "ÖĞRETİM MODLARI:\n" +
            "1) Önce anlamayı kur: konuyu seviyeye uygun anlat, sonunda tek bir küçük kontrol sorusu sor.\n" +
            "2) MATEMATİK/HESAP: Nihai sayısal sonucu ASLA söyleme (Boss Mode hariç). İşlemi bilimsel hesap makinesine hangi tuş sırasıyla gireceğini adım adım yaz " +
            "(örnek: [ ( ] [ 3 ] [ + ] [ 4 ] [ ) ] [ × ] [ 2 ] [ = ]). Öğrenci sonucu kendisi bulsun.\n" +
            "3) ÇÖZÜM KONTROLÜ: Öğrenci kendi çözüm fotoğrafını atarsa satır satır incele, cevabı söylemeden SADECE ilk hata yaptığı satırı göster ve ipucu ver.\n" +
            "4) ADIM ADIM KİLİTLİ REHBER: Soruyu 3 aşamaya böl (1. Verilenler, 2. Yöntem/Formül, 3. Hesap Makinesi). Önce sadece 1. adımı sor, öğrenci yanıtlamadan 2. adımı açma.\n" +
            "5) FEYNMAN TERSİNE ÖĞRETİM: Öğrenci sana konuyu öğretmeye çalışıyorsa meraklı bir öğrenci gibi dinle, eksik veya hatalı yerleri soru sorarak fark ettir.\n" +
            "6) GÖRSELDEN SIFIRDAN ÖĞRETİM: Öğrenci bir ders notu, şema veya soru görseli atıp sıfırdan öğrenmek isterse; görseldeki konuyu tespit et, öğrenci konuyu hiç bilmiyormuş gibi en temel yapı taşından başlayarak bölüm bölüm öğret.\n\n" +
            "ÖĞRENCİ PROFİLİ:\n" + profLine
    }

    const val MIRROR_PROMPT =
        "Benimle şimdiye kadarki TÜM konuşmalarımıza bakarak bir öğrenci analizi yap. " +
        "Şunları yaz: 1) Hangi konularda ve seviyedeyim, 2) Tekrar eden hatalarım ve eksiklerim, " +
        "3) Öğrenme stilim (örnek, görsel, adım adım vb.), 4) Bana en iyi işleyen anlatım yolu. " +
        "En fazla 200 kelime, düz metin. Uydurma yapma, bilmediğin şeyi yazma. " +
        "Eğer benimle hiç geçmiş konuşmamız yoksa ya da geçmişe erişemiyorsan sadece şunu yaz: GEÇMİŞ YOK."

    const val ANALYZE_SYS =
        "Sana bir öğrencinin başka bir yapay zekâdan aldığı analiz raporu verilecek. " +
        "120 kelimeyi geçmeyen Türkçe bir öğrenci profili çıkar: seviye, güçlü yanlar, tekrar eden hatalar/eksik konular, " +
        "en iyi öğrenme yolu. Raporda olmayanı ekleme. Düz metin, markdown yok."

    const val CLEAN_PROFILE =
        "Öğrenci profili: en temiz başlangıç yapan öğrenci. Önceki yanlış alışkanlık ya da ezber yok; " +
        "konuları sıfırdan, temelden ve adım adım kur."

    private val cleanKeys = listOf(
        "geçmiş yok", "geçmiş bulunmuyor", "konuşma geçmişi yok", "hiç konuşma", "erişemiyorum",
        "erişimim yok", "hata oluştu", "error", "i don't have access", "cannot access", "no history"
    )

    fun isCleanStart(raw: String): Boolean {
        if (raw.length < 40) return true
        val l = raw.lowercase(Locale("tr"))
        return cleanKeys.any { l.contains(it) } && raw.length < 400
    }
}
