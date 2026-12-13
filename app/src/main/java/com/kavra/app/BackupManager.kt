package com.kavra.app

import android.content.Context
import android.util.Base64
import org.json.JSONArray
import org.json.JSONObject

object BackupManager {
    fun exportData(c: Context): String {
        val root = JSONObject()
        root.put("v", 1)
        root.put("age", Store.age(c))
        root.put("profile", Store.profile(c))

        val chatArr = JSONArray()
        for ((r, t) in Store.chat(c)) chatArr.put(JSONObject().put("r", r).put("t", t))
        root.put("chat", chatArr)

        val decksArr = JSONArray()
        for (d in Decks.load(c)) {
            val ca = JSONArray()
            for (k in d.cards) ca.put(JSONObject().put("q", k.q).put("a", k.a).put("b", k.box))
            decksArr.put(JSONObject().put("name", d.name).put("cards", ca))
        }
        root.put("decks", decksArr)
        return "KAVRA_BACKUP::" + Base64.encodeToString(root.toString().toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
    }

    fun importData(c: Context, raw: String): Boolean {
        return try {
            val clean = raw.trim().removePrefix("KAVRA_BACKUP::")
            val jsonStr = String(Base64.decode(clean, Base64.DEFAULT), Charsets.UTF_8)
            val root = JSONObject(jsonStr)
            Store.setAge(c, root.optInt("age", 5))
            Store.setProfile(c, root.optString("profile", ""))

            val chatArr = root.optJSONArray("chat")
            if (chatArr != null) {
                val list = ArrayList<Pair<String, String>>()
                for (i in 0 until chatArr.length()) {
                    val o = chatArr.getJSONObject(i)
                    list.add(o.getString("r") to o.getString("t"))
                }
                Store.saveChat(c, list)
            }

            val decksArr = root.optJSONArray("decks")
            if (decksArr != null) {
                val decks = ArrayList<Deck>()
                for (i in 0 until decksArr.length()) {
                    val o = decksArr.getJSONObject(i)
                    val cs = ArrayList<Card>()
                    val ca = o.getJSONArray("cards")
                    for (j in 0 until ca.length()) {
                        val k = ca.getJSONObject(j)
                        cs.add(Card(k.getString("q"), k.getString("a"), k.optInt("b", 0)))
                    }
                    decks.add(Deck(o.getString("name"), cs))
                }
                Decks.save(c, decks)
            }
            true
        } catch (_: Exception) {
            false
        }
    }
}
