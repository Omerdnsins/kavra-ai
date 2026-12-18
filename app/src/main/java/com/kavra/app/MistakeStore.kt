package com.kavra.app

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

data class MistakeItem(
    val id: String,
    val topic: String,
    val question: String,
    val correctAnswer: String,
    val date: String,
    val solvedCount: Int
)

object MistakeStore {
    private fun p(c: Context) = KeyVault.securePrefs(c, "mistakes_sec")

    fun add(c: Context, topic: String, question: String, correctAnswer: String) {
        if (Store.decoyActive) return
        val arr = JSONArray(p(c).getString("items", "[]"))
        val dateStr = SimpleDateFormat("dd MMM", Locale("tr")).format(Date())
        val obj = JSONObject()
            .put("id", UUID.randomUUID().toString())
            .put("topic", topic.ifBlank { "Genel Tekrar" })
            .put("q", question.take(250))
            .put("a", correctAnswer.take(150))
            .put("date", dateStr)
            .put("solved", 0)
        val newArr = JSONArray().put(obj)
        for (i in 0 until minOf(arr.length(), 49)) {
            newArr.put(arr.getJSONObject(i))
        }
        p(c).edit().putString("items", newArr.toString()).apply()
    }

    fun getAll(c: Context): List<MistakeItem> {
        if (Store.decoyActive) return emptyList()
        val out = ArrayList<MistakeItem>()
        try {
            val arr = JSONArray(p(c).getString("items", "[]"))
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                out.add(
                    MistakeItem(
                        o.getString("id"),
                        o.optString("topic", "Genel"),
                        o.getString("q"),
                        o.optString("a", ""),
                        o.optString("date", ""),
                        o.optInt("solved", 0)
                    )
                )
            }
        } catch (_: Exception) {}
        return out
    }

    fun markSolved(c: Context, id: String) {
        if (Store.decoyActive) return
        val arr = JSONArray(p(c).getString("items", "[]"))
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            if (o.optString("id") == id) {
                o.put("solved", o.optInt("solved", 0) + 1)
            }
        }
        p(c).edit().putString("items", arr.toString()).apply()
    }

    fun delete(c: Context, id: String) {
        val arr = JSONArray(p(c).getString("items", "[]"))
        val next = JSONArray()
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            if (o.optString("id") != id) next.put(o)
        }
        p(c).edit().putString("items", next.toString()).apply()
    }

    fun wipe(c: Context) {
        p(c).edit().clear().apply()
    }
}
