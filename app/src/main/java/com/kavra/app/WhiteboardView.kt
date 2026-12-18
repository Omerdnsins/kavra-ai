package com.kavra.app

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.view.View

class WhiteboardView(context: Context, private val spec: String) : View(context) {
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 6f
        color = Color.parseColor("#1E3A8A")
    }
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.parseColor("#DBEAFE")
    }
    private val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.parseColor("#2563EB")
    }
    private val lineRedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 7f
        color = Color.parseColor("#DC2626")
    }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#0F172A")
        textSize = 32f
        textAlign = Paint.Align.CENTER
    }

    init {
        val d = resources.displayMetrics.density
        minimumHeight = (200 * d).toInt()
        minimumWidth = (280 * d).toInt()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val d = resources.displayMetrics.density
        val w = MeasureSpec.getSize(widthMeasureSpec).coerceAtLeast((280 * d).toInt())
        val h = (210 * d).toInt()
        setMeasuredDimension(w, h)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        canvas.drawColor(Color.WHITE)
        val w = width.toFloat()
        val h = height.toFloat()
        val parts = spec.split("|", limit = 2)
        val type = parts[0].trim().lowercase()
        val params = HashMap<String, String>()
        if (parts.size > 1) {
            for (kv in parts[1].split(",")) {
                val p = kv.split("=", limit = 2)
                if (p.size == 2) params[p[0].trim()] = p[1].trim()
            }
        }

        when (type) {
            "triangle" -> {
                val path = Path().apply {
                    moveTo(w * 0.5f, h * 0.18f)
                    lineTo(w * 0.22f, h * 0.78f)
                    lineTo(w * 0.78f, h * 0.78f)
                    close()
                }
                canvas.drawPath(path, fillPaint)
                canvas.drawPath(path, strokePaint)
                canvas.drawText(params["A"] ?: "A", w * 0.5f, h * 0.14f, textPaint)
                canvas.drawText(params["B"] ?: "B", w * 0.16f, h * 0.83f, textPaint)
                canvas.drawText(params["C"] ?: "C", w * 0.84f, h * 0.83f, textPaint)
                canvas.drawText(params["c"] ?: "", w * 0.5f, h * 0.93f, textPaint)
            }
            "fraction" -> {
                val num = params["num"]?.toIntOrNull()?.coerceIn(0, 12) ?: 1
                val den = params["den"]?.toIntOrNull()?.coerceIn(1, 12) ?: 4
                val r = minOf(w, h) * 0.33f
                val oval = RectF(w * 0.5f - r, h * 0.45f - r, w * 0.5f + r, h * 0.45f + r)
                val step = 360f / den
                for (i in 0 until den) {
                    canvas.drawArc(oval, -90f + i * step, step, true, if (i < num) accentPaint else fillPaint)
                    canvas.drawArc(oval, -90f + i * step, step, true, strokePaint)
                }
                canvas.drawText(params["label"] ?: "$num / $den", w * 0.5f, h * 0.93f, textPaint)
            }
            "circle" -> {
                val r = minOf(w, h) * 0.32f
                val cx = w * 0.5f
                val cy = h * 0.46f
                canvas.drawCircle(cx, cy, r, fillPaint)
                canvas.drawCircle(cx, cy, r, strokePaint)
                canvas.drawLine(cx, cy, cx + r, cy, lineRedPaint)
                canvas.drawCircle(cx, cy, 8f, accentPaint)
                canvas.drawText("r = ${params["r"] ?: "?"}", cx + r * 0.5f, cy - 12f, textPaint)
                canvas.drawText(params["label"] ?: "Daire / Çember", cx, h * 0.93f, textPaint)
            }
            "numberline" -> {
                val y = h * 0.48f
                canvas.drawLine(w * 0.1f, y, w * 0.9f, y, strokePaint)
                val minV = params["min"] ?: "-5"
                val maxV = params["max"] ?: "5"
                val mark = params["mark"] ?: "0"
                canvas.drawLine(w * 0.15f, y - 16f, w * 0.15f, y + 16f, strokePaint)
                canvas.drawLine(w * 0.5f, y - 20f, w * 0.5f, y + 20f, lineRedPaint)
                canvas.drawLine(w * 0.85f, y - 16f, w * 0.85f, y + 16f, strokePaint)
                canvas.drawText(minV, w * 0.15f, y + 48f, textPaint)
                canvas.drawText(mark, w * 0.5f, y - 30f, textPaint)
                canvas.drawText(maxV, w * 0.85f, y + 48f, textPaint)
                canvas.drawText(params["label"] ?: "Sayı Doğrusu", w * 0.5f, h * 0.92f, textPaint)
            }
            "graph" -> {
                val cx = w * 0.5f
                val cy = h * 0.48f
                canvas.drawLine(w * 0.15f, cy, w * 0.85f, cy, strokePaint)
                canvas.drawLine(cx, h * 0.12f, cx, h * 0.84f, strokePaint)
                canvas.drawLine(w * 0.25f, h * 0.75f, w * 0.75f, h * 0.20f, lineRedPaint)
                canvas.drawText("x", w * 0.88f, cy + 10f, textPaint)
                canvas.drawText("y", cx + 20f, h * 0.15f, textPaint)
                canvas.drawText(params["label"] ?: "Koordinat Grafiği", cx, h * 0.94f, textPaint)
            }
            "rect" -> {
                val rect = RectF(w * 0.22f, h * 0.22f, w * 0.78f, h * 0.72f)
                canvas.drawRect(rect, fillPaint)
                canvas.drawRect(rect, strokePaint)
                canvas.drawText("Genişlik: ${params["w"] ?: "a"}", w * 0.5f, h * 0.17f, textPaint)
                canvas.drawText("Yükseklik: ${params["h"] ?: "b"}", w * 0.5f, h * 0.88f, textPaint)
            }
            "force" -> {
                val box = RectF(w * 0.40f, h * 0.32f, w * 0.60f, h * 0.64f)
                canvas.drawRect(box, fillPaint)
                canvas.drawRect(box, strokePaint)
                canvas.drawLine(w * 0.12f, h * 0.48f, w * 0.40f, h * 0.48f, strokePaint)
                canvas.drawLine(w * 0.60f, h * 0.48f, w * 0.88f, h * 0.48f, strokePaint)
                canvas.drawText("← ${params["left"] ?: "F1"}", w * 0.25f, h * 0.38f, textPaint)
                canvas.drawText("${params["right"] ?: "F2"} →", w * 0.75f, h * 0.38f, textPaint)
                canvas.drawText(params["label"] ?: "Kuvvet Diyagramı", w * 0.5f, h * 0.88f, textPaint)
            }
            else -> {
                canvas.drawText(spec.take(35), w * 0.5f, h * 0.5f, textPaint)
            }
        }
    }
}
