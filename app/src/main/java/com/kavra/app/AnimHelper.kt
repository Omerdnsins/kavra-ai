package com.kavra.app

import android.animation.ObjectAnimator
import android.animation.ValueAnimator
import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.view.View
import android.view.animation.DecelerateInterpolator

object AnimHelper {
    fun slideFadeIn(v: View) {
        v.alpha = 0f
        v.translationY = 24f
        v.animate()
            .alpha(1f)
            .translationY(0f)
            .setDuration(240)
            .setInterpolator(DecelerateInterpolator())
            .start()
    }

    fun flipCard(v: View, onMid: () -> Unit) {
        v.animate()
            .rotationY(90f)
            .setDuration(140)
            .withEndAction {
                onMid()
                v.rotationY = -90f
                v.animate()
                    .rotationY(0f)
                    .setDuration(140)
                    .start()
            }
            .start()
    }

    fun startPulse(v: View): ObjectAnimator {
        val anim = ObjectAnimator.ofFloat(v, "alpha", 1f, 0.35f, 1f)
        anim.duration = 950
        anim.repeatCount = ValueAnimator.INFINITE
        anim.start()
        return anim
    }

    fun shake(v: View) {
        ObjectAnimator.ofFloat(v, "translationX", 0f, -20f, 20f, -15f, 15f, -8f, 8f, 0f).apply {
            duration = 450
            start()
        }
    }

    @Suppress("DEPRECATION")
    fun vibrate(c: Context, ms: Long = 220) {
        runCatching {
            val vib = c.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator ?: return
            if (Build.VERSION.SDK_INT >= 26) {
                vib.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                vib.vibrate(ms)
            }
        }
    }
}
