package com.kavra.app

import android.app.AlertDialog
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.view.Gravity
import android.widget.Button
import android.widget.GridLayout
import android.widget.LinearLayout
import android.widget.TextView
import kotlin.math.pow
import kotlin.math.sqrt

object CalcDialog {
    fun show(c: Context, onSendResult: (String) -> Unit) {
        val d = c.resources.displayMetrics.density
        val root = LinearLayout(c).apply {
            orientation = LinearLayout.VERTICAL
            val p = (14 * d).toInt()
            setPadding(p, p, p, p)
        }

        val display = TextView(c).apply {
            text = ""
            hint = "İşlem gir..."
            textSize = 22f
            setTypeface(null, Typeface.BOLD)
            gravity = Gravity.END
            setTextColor(Color.parseColor("#0F172A"))
            setBackgroundColor(Color.parseColor("#E2E8F0"))
            val p = (12 * d).toInt()
            setPadding(p, p, p, p)
        }
        root.addView(display)

        val grid = GridLayout(c).apply {
            columnCount = 4
            rowCount = 5
        }
        val keys = listOf(
            "(", ")", "^", "√",
            "7", "8", "9", "/",
            "4", "5", "6", "*",
            "1", "2", "3", "-",
            "C", "0", ".", "+"
        )
        for (k in keys) {
            val btn = Button(c).apply {
                text = k
                textSize = 17f
                setOnClickListener {
                    when (k) {
                        "C" -> display.text = ""
                        "√" -> {
                            val v = display.text.toString().toDoubleOrNull()
                            if (v != null && v >= 0) display.text = sqrt(v).toString().removeSuffix(".0")
                        }
                        else -> display.append(k)
                    }
                }
            }
            val lp = GridLayout.LayoutParams().apply {
                width = 0
                height = (48 * d).toInt()
                columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f)
            }
            grid.addView(btn, lp)
        }
        root.addView(grid)

        val formulas = TextView(c).apply {
            text = "📐 Hızlı Formüller:\n• Üçgen Alanı = (Taban × Yükseklik) / 2\n• Daire Alanı = π × r²  |  Çevre = 2 × π × r\n• Hız = Yol / Zaman  |  Pisagor: a² + b² = c²"
            textSize = 12f
            setTextColor(Color.parseColor("#475569"))
            setPadding(0, (10 * d).toInt(), 0, 0)
        }
        root.addView(formulas)

        AlertDialog.Builder(c)
            .setTitle("🧮 Kavra Bilimsel Hesap Makinesi")
            .setView(root)
            .setPositiveButton("Hesapla & Sohbete Yaz") { _, _ ->
                val expr = display.text.toString().trim()
                val res = evalSimple(expr)
                if (res != null) onSendResult("Hesap makinesinde $expr işlemini yaptım, sonucu $res buldum. Doğru mu?")
            }
            .setNegativeButton("Kapat", null)
            .show()
    }

    private fun evalSimple(s: String): String? {
        return try {
            val clean = s.replace(" ", "")
            if (clean.isEmpty()) return null
            val v = parseExpr(clean, IntArray(1))
            v.toString().removeSuffix(".0")
        } catch (_: Exception) { null }
    }

    private fun parseExpr(s: String, pos: IntArray): Double {
        var x = parseTerm(s, pos)
        while (pos[0] < s.length) {
            val op = s[pos[0]]
            if (op == '+' || op == '-') {
                pos[0]++
                val y = parseTerm(s, pos)
                x = if (op == '+') x + y else x - y
            } else break
        }
        return x
    }

    private fun parseTerm(s: String, pos: IntArray): Double {
        var x = parseFactor(s, pos)
        while (pos[0] < s.length) {
            val op = s[pos[0]]
            if (op == '*' || op == '/' || op == '^') {
                pos[0]++
                val y = parseFactor(s, pos)
                x = when (op) {
                    '*' -> x * y
                    '/' -> x / y
                    else -> x.pow(y)
                }
            } else break
        }
        return x
    }

    private fun parseFactor(s: String, pos: IntArray): Double {
        if (pos[0] < s.length && s[pos[0]] == '(') {
            pos[0]++
            val x = parseExpr(s, pos)
            if (pos[0] < s.length && s[pos[0]] == ')') pos[0]++
            return x
        }
        val start = pos[0]
        while (pos[0] < s.length && (s[pos[0]].isDigit() || s[pos[0]] == '.')) pos[0]++
        return s.substring(start, pos[0]).toDouble()
    }
}
