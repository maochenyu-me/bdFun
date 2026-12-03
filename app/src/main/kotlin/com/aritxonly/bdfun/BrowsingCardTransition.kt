package com.aritxonly.bdfun

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.app.Activity
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.view.View
import android.view.ViewGroup
import android.view.animation.PathInterpolator

internal object BrowsingCardTransition {
    fun start(activity: Activity, anchor: Rect?, radius: Float, complete: () -> Unit) {
        val decor = activity.window.decorView as? ViewGroup
        if (decor == null || anchor == null || anchor.width() <= 0 || anchor.height() <= 0 || ValueAnimator.getDurationScale() == 0f) {
            complete()
            return
        }
        TeakOneTake.captureByPixelCopy(activity, decor, anchor) { card ->
            if (card == null) complete() else startCaptured(activity, card, radius, complete)
        }
    }

    fun startCaptured(activity: Activity, card: TeakOneTake.CapturedCard, radius: Float, complete: () -> Unit) {
        val decor = activity.window.decorView as? ViewGroup
        if (activity.isFinishing || decor?.isAttachedToWindow != true || ValueAnimator.getDurationScale() == 0f) {
            card.bitmap.recycle()
            if (!activity.isFinishing) complete()
            return
        }
        val bitmap = card.bitmap
        val location = IntArray(2)
        decor.getLocationOnScreen(location)
        val from = RectF(card.screenBounds).apply { offset(-location[0].toFloat(), -location[1].toFloat()) }
        val overlay = object : View(activity) {
            var progress = 0f
            val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            val path = Path()
            val rect = RectF()
            val imageRect = RectF()
            override fun onDraw(canvas: Canvas) {
                val p = progress
                rect.set(from.left * (1-p), from.top * (1-p), from.right + (decor.width-from.right)*p, from.bottom + (decor.height-from.bottom)*p)
                path.reset()
                path.addRoundRect(rect, radius*(1-p), radius*(1-p), Path.Direction.CW)
                val scale = maxOf(rect.width() / bitmap.width, rect.height() / bitmap.height)
                val width = bitmap.width * scale
                val height = bitmap.height * scale
                imageRect.set(rect.centerX() - width / 2, rect.centerY() - height / 2,
                    rect.centerX() + width / 2, rect.centerY() + height / 2)
                canvas.save()
                canvas.clipPath(path)
                canvas.drawBitmap(bitmap, null, imageRect, paint)
                canvas.restore()
            }
        }
        overlay.isClickable = true
        decor.addView(overlay, ViewGroup.LayoutParams(-1, -1))
        var switched = false
        var released = false
        val animator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 336L
            interpolator = null
            val motion = PathInterpolator(0.3f, 0f, 0.1f, 1f)
            addUpdateListener {
                val t = it.animatedFraction
                overlay.progress = motion.getInterpolation((t / 0.75f).coerceAtMost(1f))
                if (t >= 0.65f && !switched) {
                    switched = true
                    complete()
                }
                overlay.alpha = (1f - (t - 0.75f) / 0.25f).coerceIn(0f, 1f)
                overlay.invalidate()
            }
            addListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) {
                    if (released) return
                    released = true
                    if (!switched && !activity.isFinishing) complete()
                    (overlay.parent as? ViewGroup)?.removeView(overlay)
                    bitmap.recycle()
                }
            })
        }
        overlay.addOnAttachStateChangeListener(object : View.OnAttachStateChangeListener {
            override fun onViewAttachedToWindow(v: View) = Unit
            override fun onViewDetachedFromWindow(v: View) { animator.cancel() }
        })
        animator.start()
    }
}
