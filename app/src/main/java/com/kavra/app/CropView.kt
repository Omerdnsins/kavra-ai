package com.kavra.app

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View

class CropView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {
    private var bmp: Bitmap? = null
    private val imgRect = RectF()
    private val cropRect = RectF()
    private var dragMode = 0 // 1: move, 2: resize bottom-right, 3: resize top-left
    private var lastX = 0f
    private var lastY = 0f

    private val dimPaint = Paint().apply { color = Color.parseColor("#88000000") }
    private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 6f
        color = Color.parseColor("#38BDF8")
    }
    private val handlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.parseColor("#FACC15")
    }

    fun setBitmap(b: Bitmap) {
        bmp = b
        requestLayout()
        invalidate()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        val b = bmp ?: return
        val scale = minOf(w.toFloat() / b.width, h.toFloat() / b.height)
        val dw = b.width * scale
        val dh = b.height * scale
        val left = (w - dw) / 2f
        val top = (h - dh) / 2f
        imgRect.set(left, top, left + dw, top + dh)
        cropRect.set(left + dw * 0.1f, top + dh * 0.15f, left + dw * 0.9f, top + dh * 0.85f)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val b = bmp ?: return
        if (imgRect.isEmpty) onSizeChanged(width, height, 0, 0)
        canvas.drawBitmap(b, null, imgRect, null)
        canvas.drawRect(imgRect.left, imgRect.top, imgRect.right, cropRect.top, dimPaint)
        canvas.drawRect(imgRect.left, cropRect.bottom, imgRect.right, imgRect.bottom, dimPaint)
        canvas.drawRect(imgRect.left, cropRect.top, cropRect.left, cropRect.bottom, dimPaint)
        canvas.drawRect(cropRect.right, cropRect.top, imgRect.right, cropRect.bottom, dimPaint)
        canvas.drawRect(cropRect, borderPaint)
        canvas.drawCircle(cropRect.left, cropRect.top, 22f, handlePaint)
        canvas.drawCircle(cropRect.right, cropRect.bottom, 22f, handlePaint)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        val x = event.x
        val y = event.y
        when (event.action) {
            MotionEvent.ACTION_DOWN -> {
                dragMode = when {
                    hypot(x - cropRect.right, y - cropRect.bottom) < 65f -> 2
                    hypot(x - cropRect.left, y - cropRect.top) < 65f -> 3
                    cropRect.contains(x, y) -> 1
                    else -> 0
                }
                lastX = x
                lastY = y
                return dragMode != 0
            }
            MotionEvent.ACTION_MOVE -> {
                val dx = x - lastX
                val dy = y - lastY
                lastX = x
                lastY = y
                when (dragMode) {
                    1 -> {
                        val nx = dx.coerceIn(imgRect.left - cropRect.left, imgRect.right - cropRect.right)
                        val ny = dy.coerceIn(imgRect.top - cropRect.top, imgRect.bottom - cropRect.bottom)
                        cropRect.offset(nx, ny)
                    }
                    2 -> {
                        cropRect.right = (cropRect.right + dx).coerceIn(cropRect.left + 80f, imgRect.right)
                        cropRect.bottom = (cropRect.bottom + dy).coerceIn(cropRect.top + 80f, imgRect.bottom)
                    }
                    3 -> {
                        cropRect.left = (cropRect.left + dx).coerceIn(imgRect.left, cropRect.right - 80f)
                        cropRect.top = (cropRect.top + dy).coerceIn(imgRect.top, cropRect.bottom - 80f)
                    }
                }
                invalidate()
                return true
            }
            MotionEvent.ACTION_UP -> dragMode = 0
        }
        return super.onTouchEvent(event)
    }

    private fun hypot(dx: Float, dy: Float): Float = kotlin.math.sqrt(dx * dx + dy * dy)

    fun getCroppedBitmap(): Bitmap? {
        val b = bmp ?: return null
        if (imgRect.width() <= 0f || imgRect.height() <= 0f) return b
        val sx = b.width / imgRect.width()
        val sy = b.height / imgRect.height()
        val l = ((cropRect.left - imgRect.left) * sx).toInt().coerceIn(0, b.width - 1)
        val t = ((cropRect.top - imgRect.top) * sy).toInt().coerceIn(0, b.height - 1)
        val cw = (cropRect.width() * sx).toInt().coerceIn(1, b.width - l)
        val ch = (cropRect.height() * sy).toInt().coerceIn(1, b.height - t)
        return Bitmap.createBitmap(b, l, t, cw, ch)
    }
}
