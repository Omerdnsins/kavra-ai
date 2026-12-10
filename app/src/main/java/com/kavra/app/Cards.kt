package com.kavra.app

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

class Card(val q: String, val a: String, var box: Int = 0)
class Deck(val name: String, val cards: MutableList<Card>)

object Decks {
    private fun p(c: Context) = c.getSharedPreferences("cards", Context.MODE_PRIVATE)

    fun load(c: Context): MutableList<Deck> {
        val out = ArrayList<Deck>()
        try {
            val arr = JSONArray(p(c).getString("decks", "[]"))
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val cs = ArrayList<Card>()
                val ca = o.getJSONArray("cards")
                for (j in 0 until ca.length()) {
                    val k = ca.getJSONObject(j)
                    cs.add(Card(k.getString("q"), k.getString("a"), k.optInt("b", 0)))
                }
                out.add(Deck(o.getString("name"), cs))
            }
        } catch (e: Exception) {
        }
        return out
    }

    fun save(c: Context, decks: List<Deck>) {
        val arr = JSONArray()
        for (d in decks) {
            val ca = JSONArray()
            for (k in d.cards) ca.put(JSONObject().put("q", k.q).put("a", k.a).put("b", k.box))
            arr.put(JSONObject().put("name", d.name).put("cards", ca))
        }
        p(c).edit().putString("decks", arr.toString()).apply()
    }

    fun wipe(c: Context) {
        p(c).edit().clear().apply()
    }

    /** Gemini cevabından kartları ayıklar. */
    fun parse(raw: String): List<Card> {
        val s = raw.indexOf('[')
        val e = raw.lastIndexOf(']')
        if (s < 0 || e <= s) return emptyList()
        val out = ArrayList<Card>()
        try {
            val arr = JSONArray(raw.substring(s, e + 1))
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val q = o.optString("q").trim()
                val a = o.optString("a").trim()
                if (q.isNotEmpty() && a.isNotEmpty()) out.add(Card(q, a))
            }
        } catch (ex: Exception) {
        }
        return out
    }
}
