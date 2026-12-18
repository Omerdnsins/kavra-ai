package com.kavra.app

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView

class MindMapView(context: Context, spec: String) : LinearLayout(context) {
    init {
        orientation = VERTICAL
        val d = resources.displayMetrics.density
        val pad = (12 * d).toInt()
        setPadding(pad, pad, pad, pad)
        background = GradientDrawable().apply {
            setColor(Color.parseColor("#EEF2FF"))
            cornerRadius = 16 * d
            setStroke((1.5f * d).toInt(), Color.parseColor("#6366F1"))
        }

        val parts = spec.split("|").map { it.trim() }.filter { it.isNotEmpty() }
        val rootTitle = parts.firstOrNull() ?: "Kavram Haritası"

        val rootTv = TextView(context).apply {
            text = "🧠 $rootTitle"
            textSize = 16f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setPadding((12 * d).toInt(), (8 * d).toInt(), (12 * d).toInt(), (8 * d).toInt())
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#1E3A8A"))
                cornerRadius = 12 * d
            }
        }
        addView(rootTv, LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))

        for (i in 1 until parts.size) {
            val branch = parts[i].split(":", limit = 2)
            val node = TextView(context).apply {
                text = if (branch.size == 2) "↳ ${branch[0].trim()}: ${branch[1].trim()}" else "↳ ${parts[i]}"
                textSize = 14f
                setTextColor(Color.parseColor("#1E293B"))
                setPadding((10 * d).toInt(), (7 * d).toInt(), (10 * d).toInt(), (7 * d).toInt())
                background = GradientDrawable().apply {
                    setColor(Color.WHITE)
                    cornerRadius = 10 * d
                    setStroke(1, Color.parseColor("#CBD5E1"))
                }
            }
            val lp = LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            lp.topMargin = (6 * d).toInt()
            lp.leftMargin = (14 * d).toInt()
            addView(node, lp)
        }
    }
}
