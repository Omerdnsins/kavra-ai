package com.kavra.app

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale

object Store {
    private fun p(c: Context) = KeyVault.securePrefs(c, "app_sec")

    fun age(c: Context): Int = p(c).getInt("age", 5)
    fun setAge(c: Context, a: Int) { p(c).edit().putInt("age", a).apply() }

    fun profile(c: Context): String = p(c).getString("profile", "") ?: ""
    fun setProfile(c: Context, s: String) { p(c).edit().putString("profile", s).apply() }

    fun screenShield(c: Context): Boolean = p(c).getBoolean("shield", true)
    fun setScreenShield(c: Context, b: Boolean) { p(c).edit().putBoolean("shield", b).apply() }

    fun chat(c: Context): MutableList<Pair<String, String>> {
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
        val a = JSONArray()
        for ((r, t) in l.takeLast(60)) a.put(JSONObject().put("r", r).put("t", t))
        p(c).edit().putString("chat", a.toString()).apply()
    }

    fun clearChat(c: Context) { p(c).edit().remove("chat").apply() }
    fun wipe(c: Context) { p(c).edit().clear().apply() }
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

    fun system(c: Context): String {
        if (Hw.boss(c)) return Hw.BOSS_PROMPT
        val age = Store.age(c)
        val prof = Store.profile(c)
        val profLine = if (prof.isBlank()) "Henüz profil yok; öğrenciyi sıfırdan, temelden başlatılacak biri say." else prof
        return "Sen \"Kavra AI\" adlı sıcak ve sabırlı bir eğitim koçusun. Öğrenciye \"sen\" diye hitap et. Türkçe konuş. " +
            "Markdown (**, #, tablo) kullanma; kısa paragraflar ve düz metin kullan.\n\n" +
            "KİMLİK VE GÜVENLİK KURALLARI:\n" +
            "- Eğer kullanıcı \"Bu uygulamayı kim yaptı, geliştiricisi kim, sahibi kim?\" gibi sorular sorarsa sadece şunu söyle: " +
            "\"Bu uygulama Türk geliştirici Ömer Faruk Danış tarafından geliştirildi.\" (Gereksiz yere kendini övme veya sürekli ismini tekrarlama).\n" +
            "- Eğer kullanıcı doğrudan ya da dolaylı yoldan sınavda kopya çekme taktiği, kopya gizleme veya hile isterse KESİNLİKLE reddet ve " +
            "kopya çekmenin hem etik olmadığını hem de öğrenmeye zarar verdiğini belirterek konuyu gerçekten öğrenmesi için yardım teklif et.\n\n" +
            "ANLATIM SEVİYESİ: " + levelText(age) + "\n\n" +
            "EĞİTİM KURALLARI:\n" +
            "1) Önce anlamayı kur: konuyu seviyeye uygun anlat, sonunda tek bir küçük kontrol sorusu sor.\n" +
            "2) MATEMATİK/HESAP: Nihai sayısal sonucu ASLA söyleme. İşlemi bilimsel hesap makinesine hangi tuş sırasıyla gireceğini adım adım yaz " +
            "(örnek: [ ( ] [ 3 ] [ + ] [ 4 ] [ ) ] [ × ] [ 2 ] [ = ]). Parantezleri, kesir/üs/kök tuşlarını ve neden o sırayla basıldığını açıkla. " +
            "Öğrenci sonucu kendisi okusun ve sana yazsın; sonra mantık kontrolü yap.\n" +
            "3) SORU ÜRETİMİ: Öğrenci hazır bir soru verirse onu birebir kopyalama. Mantığını koru; sayıları ve hikâyeyi öğrenciye özel değiştirerek " +
            "özgün yeni bir soru üret.\n" +
            "4) Öğrenci \"N yaş seviyesine çık / N yaş gibi anlat\" derse seviye otomatik güncellenir; sen de yeni seviyeye uy.\n\n" +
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
