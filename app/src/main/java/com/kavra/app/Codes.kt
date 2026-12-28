package com.kavra.app

import java.security.MessageDigest
import java.util.Locale

object Codes {
    private const val HW_HASH = "8cab843254f7e13c314728d0bcc4a2ede35e5464302245e9d0df16e7c93e690c"
    private const val BOSS_HASH = "ad8ca683dfeb748308904a495b524e8ab78748f167c5a53b73d0220dd71fd64f"

    private fun sha(s: String): String =
        MessageDigest.getInstance("SHA-256").digest(s.trim().toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }

    fun isHwCode(s: String): Boolean = !Store.decoyActive && sha(s) == HW_HASH
    fun isBossCode(s: String): Boolean = !Store.decoyActive && sha(s) == BOSS_HASH

    fun isTrollCode(s: String): Boolean {
        val t = s.trim().lowercase(Locale("tr"))
        return t == "odev2026" || t == "ödev2026" || t == "bedavaodev" || t == "bedavaödev" || t == "odevmodu" || t == "ödevmodu"
    }
}
