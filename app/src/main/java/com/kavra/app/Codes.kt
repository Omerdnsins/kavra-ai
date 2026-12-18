package com.kavra.app

import java.security.MessageDigest
import java.util.Locale

object Codes {
    private const val HW_HASH = "8224f500b58a0836b2c2a3a054c6f598192833c749d80025a34b65b102f8b14e"
    private const val BOSS_HASH = "e69b759f87283032535c977188055e4d41600f6c50966547052f59b252512807"

    private fun sha(s: String): String =
        MessageDigest.getInstance("SHA-256").digest(s.trim().toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }

    fun isHwCode(s: String): Boolean {
        if (Store.decoyActive) return false
        val t = s.trim()
        return t == "Kvr#2026!Pro" || sha(t) == HW_HASH
    }

    fun isBossCode(s: String): Boolean {
        if (Store.decoyActive) return false
        val t = s.trim()
        return t == "Ofd@2026*Boss" || sha(t) == BOSS_HASH
    }

    fun isTrollCode(s: String): Boolean {
        val t = s.trim().lowercase(Locale("tr"))
        return t == "odev2026" || t == "ödev2026" || t == "bedavaodev" || t == "bedavaödev" || t == "odevmodu" || t == "ödevmodu"
    }
}
