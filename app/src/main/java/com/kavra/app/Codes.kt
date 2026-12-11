package com.kavra.app

import java.security.MessageDigest
import java.util.Locale

object Codes {
    private val HASHES = setOf("065f33dd38a133daa8f44e0a6c311385d58f1062c735187963184e4f92aa463f", "aabba1b03d78fac9382106f4b04794676805544a0f8398a0f89d8e020344e19f")

    private fun norm(s: String): String {
        val l = s.trim().lowercase(Locale("tr"))
        val sb = StringBuilder()
        for (ch in l) {
            sb.append(
                when (ch) {
                    'ö' -> 'o'
                    'ü' -> 'u'
                    'ı' -> 'i'
                    'ş' -> 's'
                    'ç' -> 'c'
                    'ğ' -> 'g'
                    else -> ch
                }
            )
        }
        return sb.toString()
    }

    private fun sha(s: String): String =
        MessageDigest.getInstance("SHA-256").digest(s.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }

    fun isCode(s: String): Boolean = s.isNotBlank() && sha(norm(s)) in HASHES
}
