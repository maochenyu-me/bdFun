package com.aritxonly.bdfun.navigation

import android.app.ActivityOptions
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Rect
import android.os.Build
import android.util.Log
import com.itgsa.animation.sharedview.ViewAnimationConfig
import com.itgsa.animation.sharedview.ViewAnimationExtras
import com.itgsa.animation.sharedview.ViewAnimationListener
import com.itgsa.animation.sharedview.ViewAnimationManager

internal object VivoSharedViewTransition {
    private const val TAG = "TeakOneTake"

    val isVivoDevice: Boolean
        get() = isVivoBrand(Build.BRAND) || isVivoBrand(Build.MANUFACTURER)

    private val listener = object : ViewAnimationListener {
        override fun onAnimationStart(animMode: Int) { Log.i(TAG, "shared-view start mode=$animMode") }
        override fun onAnimationEnd(animMode: Int) { Log.i(TAG, "shared-view end mode=$animMode") }
        override fun onAnimationCancel(animMode: Int) { Log.i(TAG, "shared-view cancel mode=$animMode") }
    }

    fun prepare(
        routeIntent: Intent,
        thumbnail: Bitmap,
        screenBounds: Rect,
        windowBounds: Rect,
        radiusPx: Float,
        backgroundColor: Int,
    ): Pair<Intent, ActivityOptions>? {
        return try {
            val protocol = ViewAnimationManager.isViewAnimationSupported()
            if (protocol <= 0) {
                Log.i(TAG, "shared-view unsupported protocol=$protocol")
                return null
            }
            val extras = ViewAnimationManager.getViewAnimationExtras().orEmpty()
            val bounds = if (usesWindowBounds(extras[ViewAnimationExtras.EXTRA_BOUNDS])) windowBounds else screenBounds
            val config = ViewAnimationConfig()
            if (backgroundColor != 0 && ViewAnimationExtras.EXTRA_COLOR in extras) config.setColor(backgroundColor)
            // 系统保存本次启动的落点，默认返回即回到原卡片；画中画和全屏沿用页面的退出逻辑。
            val options = ViewAnimationManager.makeViewAnimationOptions(thumbnail, bounds, radiusPx, config.toBundle(), listener)
            Log.i(TAG, "shared-view options=${options != null} protocol=$protocol bounds=$bounds radius=$radiusPx")
            options?.let { ViewAnimationManager.prepareViewAnimationIntent(routeIntent) to it }
        } catch (error: RuntimeException) {
            Log.w(TAG, "系统未能创建共享视图转场", error)
            null
        } catch (error: LinkageError) {
            Log.w(TAG, "系统共享视图协议不可用", error)
            null
        }
    }

    internal fun isVivoBrand(value: String): Boolean =
        value.equals("vivo", ignoreCase = true) || value.equals("iQOO", ignoreCase = true)

    internal fun usesWindowBounds(metadata: String?): Boolean {
        val token = metadata?.split('|', limit = 3)?.getOrNull(1)?.trim()
        return when {
            token.equals("WINDOW", ignoreCase = true) -> true
            token.equals("SCREEN", ignoreCase = true) -> false
            else -> metadata?.contains("WINDOW", ignoreCase = true) == true
        }
    }
}
