
package com.kavra.app



import android.content.Context

import org.json.JSONArray

import java.util.Locale



class Q(val q: String, val o: List<String>, val c: Int, val e: String)



object Quizzes {

    fun parse(raw: String): List<Q> {

        val s = raw.indexOf('[')

        val e = raw.lastIndexOf(']')

        if (s < 0 || e <= s) return emptyList()

        val out = ArrayList<Q>()

        try {

            val arr = JSONArray(raw.substring(s, e + 1))

            for (i in 0 until arr.length()) {

                val ob = arr.getJSONObject(i)

                val q = ob.optString("q").trim()

                val oa = ob.optJSONArray("o") ?: continue

                val opts = ArrayList<String>()

                for (j in 0 until oa.length()) opts.add(oa.optString(j).trim())

                val c = ob.optInt("c", -1)

                if (q.isEmpty() || opts.size < 2 || c !in opts.indices || opts.any { it.isEmpty() }) continue

                val order = opts.indices.shuffled()

                out.add(Q(q, order.map { opts[it] }, order.indexOf(c), ob.optString("e").trim()))

            }

        } catch (ex: Exception) {

        }

        return out.take(5)

    }

}



object Measure {

    private val topicRe = Regex(

        "^(.+?)\\s+(konusunda|konusundan|hakkında|üzerine|ile ilgili)\\b",

        RegexOption.IGNORE_CASE

    )



    /** "beni ölç", "kesirler konusunda beni test et", "bana soru sor" gibi istekleri yakalar. */

    fun isMeasure(msg: String): Boolean {

        val w = msg.lowercase(Locale("tr")).split(Regex("[^\\p{L}]+")).filter { it.isNotEmpty() }

        if (w.isEmpty() || w.size > 14) return false

        val beni = w.contains("beni")

        val olc = w.any { it.startsWith("ölç") && !it.startsWith("ölçü") && !it.startsWith("ölçek") }

        val tst = w.any { it.startsWith("test") || it.startsWith("sınav") || it.startsWith("quiz") }

        val ask = w.any { it.startsWith("soru") } &&

            w.any { it == "sor" || it.startsWith("sorsana") || it.startsWith("sorar") }

        if (beni && (olc || tst)) return true

        if (w.size <= 4 && (olc || ask || (tst && w.any { it.startsWith("yap") }))) return true

        return false

    }



    /** "Kesirler konusunda beni ölç" -> "Kesirler". Konu yoksa boş döner. */

    fun topic(msg: String): String {

        val m = topicRe.find(msg.trim())

        var t = m?.groupValues?.get(1)?.trim() ?: ""

        if (t.lowercase(Locale("tr")).startsWith("beni ")) t = t.substring(5).trim()

        val tl = t.lowercase(Locale("tr"))

        if (tl == "bu" || tl == "şu" || tl == "beni") t = ""

        return t.take(60)

    }



    fun system(age: Int): String =

        "Sen bir ölçme-değerlendirme koçusun. Türkçe yaz. Öğrencinin anlatım seviyesi: $age yaş; " +

        "soru dili ve zorluğu bu seviyeye uygun olsun (yaş küçükse terim kullanma). " +

        "Verilen konu ve konuşma üzerinden öğrencinin o konuyu ne kadar anladığını ölçen 5 çoktan seçmeli soru üret. " +

        "Sadece geçerli bir JSON dizisi döndür, başka hiçbir şey yazma, markdown kullanma. " +

        "Biçim: [{\"q\":\"soru\",\"o\":[\"seçenek 1\",\"seçenek 2\",\"seçenek 3\",\"seçenek 4\"],\"c\":0,\"e\":\"kısa açıklama\"}]. " +

        "c, doğru seçeneğin 0-3 arası sırasıdır. Her soruda 4 seçenek olsun, yanlış seçenekler akla yatkın olsun. " +

        "Sorular birbirinden farklı alt başlıkları ölçsün ve kolaydan zora doğru gitsin. " +

        "Hazır soruları kopyalama, sayıları ve hikâyeyi kendin özgün üret. " +

        "Açıklama en fazla 2 cümle olsun; hesaplama sorularında açıklamaya bilimsel hesap makinesi tuş sırasını da yaz."

}



object Results {

    /** Ölçme sonucunu öğrenci profiline ekler (son 3 ölçme tutulur). */

    fun record(c: Context, topic: String, score: Int, total: Int, weak: List<String>) {

        val lines = Store.profile(c).lines().filter { it.isNotBlank() }

        val base = lines.filter { !it.startsWith("Ölçme:") }

        val old = lines.filter { it.startsWith("Ölçme:") }.takeLast(2)

        val line = "Ölçme: $topic — $score/$total" +

            if (weak.isNotEmpty()) "; zorlandığı noktalar: " + weak.joinToString(", ") else ""

        Store.setProfile(c, (base + old + line).joinToString("\n"))

    }



    fun setPending(c: Context, s: String) {

        c.getSharedPreferences("quiz", Context.MODE_PRIVATE).edit().putString("pending", s).apply()

    }



    fun takePending(c: Context): String? {

        val p = c.getSharedPreferences("quiz", Context.MODE_PRIVATE)

        val s = p.getString("pending", null)

        if (s != null) p.edit().remove("pending").apply()

        return s

    }

}

