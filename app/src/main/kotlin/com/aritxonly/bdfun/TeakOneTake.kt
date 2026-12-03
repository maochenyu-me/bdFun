package com.aritxonly.bdfun

import android.app.Activity
import android.app.ActivityOptions
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Rect
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.PixelCopy
import android.view.View
import com.aritxonly.bdfun.core.navigation.Route
import com.aritxonly.bdfun.data.VideoItem
import com.aritxonly.bdfun.feature.video.application.VideoBrowsingState
import com.aritxonly.bdfun.navigation.VivoSharedViewTransition
import com.aritxonly.bdfun.navigation.createRouteIntent
import java.lang.reflect.Method

/**
 * 让"卡片 → 视频页"走系统自带的窗口放大动画（就是桌面点图标打开 App 的那套）。
 *
 * 我们只提供三样东西：起点矩形、卡片截图、圆角；放大过程由系统合成器完成，
 * 所以文字不会糊、不会拉伸，背景压暗也是系统做的。
 */
object TeakOneTake {

    private const val TAG = "TeakOneTake"

    /** 带缩略图的启动动画 */
    private const val ANIM_SCALED_THUMB = 103

    @Volatile
    private var method: Method? = null

    @Volatile
    private var resolved = false

    /** release 仅保留转场路径诊断，避免把窗口策略问题误判为路由问题。 */
    private fun trace(message: String) {
        Log.i(TAG, message)
        com.aritxonly.bdfun.data.LogCollector.record(TAG, message)
    }

    /** 起点使用卡片在屏幕坐标系中的矩形及圆角；没有起点时交给普通跳转。 */
    @JvmStatic
    fun openVideo(
        context: Context,
        video: VideoItem,
        anchor: Rect?,
        radiusPx: Float,
        foregroundColor: Int = 0,
        fallback: () -> Unit,
    ) {
        openWith(context, anchor, radiusPx, foregroundColor, fallback) { activity ->
            createRouteIntent(activity, Route.Video(video.bvid, video.aid, video, fromVideoPage = activity is VideoActivity))
        }
    }

    internal fun openBrowsingVideo(
        activity: VideoActivity,
        anchor: Rect?,
        radiusPx: Float,
        snapshot: VideoBrowsingState,
        useWindowThumbnail: Boolean = false,
        foregroundColor: Int = 0,
        drawFallback: Boolean = false,
        fallback: () -> Unit,
    ) {
        if (!useWindowThumbnail && resolveMethod() == null) {
            BrowsingCardTransition.start(activity, anchor, radiusPx, fallback)
            return
        }
        openWith(activity, anchor, radiusPx, foregroundColor, fallback,
            addExitHandoff = false, onLaunched = activity::finishBrowsingReplacement,
            nativeReturnIntent = if (useWindowThumbnail && snapshot.current?.returnAnchor != null) {
                { intent -> Intent(intent).apply {
                    OneTakeExit.clearExtras(this)
                    VideoBrowsingHandoff.attach(this, snapshot, activity)
                } }
            } else null,
            onUnsupported = if (drawFallback && snapshot.current?.returnAnchor != null) {
                { prepared, card ->
                    OneTakeExit.putExtras(prepared, activity, card.screenBounds)
                    BrowsingCardTransition.startCaptured(activity, card, radiusPx) {
                        val options = ActivityOptions.makeCustomAnimation(activity, 0, 0)
                        launch(activity, prepared, options, card.screenBounds, fallback, onLaunched = {})
                    }
                }
            } else null,
        ) { source ->
            Intent(source, VideoActivity::class.java).apply {
                source.intent?.extras?.let { putExtras(it) }
                VideoBrowsingHandoff.attach(this, snapshot)
            }
        }
    }

    /** 动态详情也用同一套系统放大动画；起点是整张动态卡片。 */
    @JvmStatic
    fun openFeed(
        context: Context,
        dynamic: com.aritxonly.bdfun.data.FeedItem,
        anchor: Rect?,
        radiusPx: Float,
        foregroundColor: Int = 0,
        fallback: () -> Unit,
    ) {
        openWith(context, anchor, radiusPx, foregroundColor, fallback) { activity ->
            createRouteIntent(activity, Route.Feed(dynamic.id, dynamic))
        }
    }

    private fun openWith(
        context: Context,
        anchor: Rect?,
        radiusPx: Float,
        foregroundColor: Int,
        fallback: () -> Unit,
        addExitHandoff: Boolean = true,
        onLaunched: () -> Unit = {},
        nativeReturnIntent: ((Intent) -> Intent)? = null,
        onUnsupported: ((Intent, CapturedCard) -> Unit)? = null,
        intentFor: (Activity) -> Intent,
    ) {
        val activity = findActivity(context)
        if (activity == null) {
            fail("拿不到 Activity（${context.javaClass.simpleName}）", fallback)
            return
        }
        val decor = activity.window?.decorView
        if (decor == null || decor.width <= 0 || decor.height <= 0) {
            fail("拿不到窗口", fallback)
            return
        }
        if (anchor == null || anchor.width() <= 0 || anchor.height() <= 0) {
            fail("卡片位置还没算出来", fallback)
            return
        }
        // Compose 卡片没有独立的原生 View，用同一次 PixelCopy 的像素和坐标描述它。
        captureByPixelCopy(activity, decor, anchor) { card ->
            if (card == null) {
                fail("截图失败", fallback)
                return@captureByPixelCopy
            }
            val intent = intentFor(activity)
            val method = resolveMethod()
            val prepared = nativeReturnIntent?.invoke(intent) ?: intent
            val openPublic = {
                if (onUnsupported != null) {
                    onUnsupported(prepared, card)
                } else {
                    startPublic(activity, intent, decor, card, withExitHandoff = addExitHandoff,
                        fallback = fallback, onLaunched = onLaunched)
                }
            }
            val afterNativeLaunch = if (nativeReturnIntent != null) ({}) else onLaunched
            val vivo = VivoSharedViewTransition.isVivoDevice
            fun openSharedView(): Boolean {
                val (sharedIntent, options) = VivoSharedViewTransition.prepare(
                    prepared, card.bitmap, card.screenBounds, card.windowBounds, radiusPx, foregroundColor,
                ) ?: return false
                trace(if (vivo) "path=vivo-shared-view" else "path=alliance-shared-view")
                launch(activity, intent, options, card.screenBounds, openPublic, sharedIntent, onLaunched = afterNativeLaunch)
                return true
            }
            if (vivo && openSharedView()) return@captureByPixelCopy
            val xiaomi = method?.let { privateOptions(it, decor, card.screenBounds, radiusPx, foregroundColor, card.bitmap) }
            if (xiaomi != null) {
                launch(activity, intent, xiaomi, card.screenBounds, openPublic, prepared, onLaunched = afterNativeLaunch)
            } else if (vivo || !openSharedView()) {
                openPublic()
            }
        }
    }

    private fun launch(
        activity: Activity, intent: Intent, options: ActivityOptions, anchor: Rect, fallback: () -> Unit,
        preparedIntent: Intent = intent, exitHandoff: Boolean = false, onLaunched: () -> Unit,
    ) {
        try {
            val bundle = options.toBundle()
            trace(
                "launch mode=route-intent source=${activity.javaClass.simpleName} " +
                    "target=${intent.component?.className?.substringAfterLast('.')} " +
                    "animType=${bundle.getInt("android:activity.animType", -1)} flags=${intent.flags} anchor=$anchor exitHandoff=$exitHandoff " +
                    "orientation=${activity.resources.configuration.orientation} " +
                    "smallestWidth=${activity.resources.configuration.smallestScreenWidthDp} " +
                    "requestedOrientation=${activity.requestedOrientation} " +
                    "window=${activity.windowManager.currentWindowMetrics.bounds}")
            activity.startActivity(preparedIntent, bundle)
            onLaunched()
        } catch (error: ActivityNotFoundException) {
            fail("系统无法解析转场路由：${error.message}", fallback)
        } catch (error: IllegalArgumentException) {
            fail("系统拒绝转场参数：${error.message}", fallback)
        }
    }

    /** 公开缩略图动画的起点相对启动 View；没有厂商圆角处理时，沿用设备圆角裁剪。 */
    private fun startPublic(
        activity: Activity, intent: Intent, decor: View, card: CapturedCard, withExitHandoff: Boolean,
        fallback: () -> Unit, onLaunched: () -> Unit,
    ) {
        val anchor = card.screenBounds
        val options = try {
            val location = IntArray(2)
            decor.getLocationOnScreen(location)
            val thumbnail = if (withExitHandoff) {
                card.bitmap.withDisplayCorners(com.aritxonly.bdfun.ui.viewCornerRadiusPx(decor), decor.width)
            } else card.bitmap
            ActivityOptions.makeThumbnailScaleUpAnimation(
                decor, thumbnail, anchor.left - location[0], anchor.top - location[1],
            )
        } catch (error: Exception) {
            Log.w(TAG, "公开缩略图过渡创建失败", error)
            fail("系统没给出动画选项", fallback)
            return
        }
        // 公开缩略图转场由源页接手退场；厂商原生返回不携带通用退场标记。
        if (withExitHandoff) OneTakeExit.putExtras(intent, activity, anchor)
        trace("path=public-thumbnail")
        launch(activity, intent, options, anchor, fallback, exitHandoff = withExitHandoff, onLaunched = onLaunched)
    }

    private fun privateOptions(
        m: Method,
        decor: View,
        anchor: Rect,
        radiusPx: Float,
        foregroundColor: Int,
        thumb: Bitmap,
    ): ActivityOptions? {
        try {
            val handler = Handler(Looper.getMainLooper())
            val opts = m.invoke(
                null,
                decor,                          // 只用来取包名
                thumb,                          // 起飞用的截图
                anchor.left, anchor.top,        // 屏幕坐标
                radiusPx.toInt(),               // 圆角
                foregroundColor,                // 对应官方配置的 bgColor
                1.0f,                           // 按下缩放：1.0 = 不做缩放
                handler,
                null, null, null, null,         // 进出动画回调
                ANIM_SCALED_THUMB,
            ) as? ActivityOptions
            if (opts == null) {
                return null
            }
            trace(
                "path=private requestedType=$ANIM_SCALED_THUMB " +
                    "returnedType=${opts.toBundle().getInt("android:activity.animType", -1)}")
            return opts
        } catch (t: Throwable) {
            Log.w(TAG, "创建小米转场失败", t)
            return null
        }
    }

    internal data class CapturedCard(val bitmap: Bitmap, val screenBounds: Rect, val windowBounds: Rect)

    internal fun captureByPixelCopy(
        activity: Activity,
        decor: View,
        anchor: Rect,
        onDone: (CapturedCard?) -> Unit,
    ) {
        val location = IntArray(2)
        decor.getLocationOnScreen(location)
        val visible = Rect(location[0], location[1], location[0] + decor.width, location[1] + decor.height)
        if (!visible.intersect(anchor)) {
            onDone(null)
            return
        }
        val src = Rect(visible).apply { offset(-location[0], -location[1]) }
        decor.getLocationInWindow(location)
        src.offset(location[0], location[1])
        val bitmap = try {
            Bitmap.createBitmap(src.width(), src.height(), Bitmap.Config.ARGB_8888)
        } catch (t: Throwable) {
            onDone(null)
            return
        }
        try {
            PixelCopy.request(
                activity.window,
                Rect(src),
                bitmap,
                { result ->
                    if (result == PixelCopy.SUCCESS) {
                        onDone(CapturedCard(bitmap, visible, src))
                    } else {
                        Log.w(TAG, "PixelCopy 失败 result=$result")
                        onDone(null)
                    }
                },
                Handler(Looper.getMainLooper()),
            )
        } catch (t: Throwable) {
            Log.w(TAG, "PixelCopy 抛错", t)
            onDone(null)
        }
    }

    /**
     * 把截图裁成和设备屏幕一致的圆角。
     *
     * 系统放大动画会把这张位图按比例铺到全屏，所以这里按「全屏时圆角 = 设备圆角」
     * 反算截图上的半径（设备半径 × 截图宽 / 屏宽），放大过程中圆角会跟着一起长，
     * 落地时正好贴住屏幕圆角，而不是四角直角。
     */
    private fun Bitmap.withDisplayCorners(deviceRadiusPx: Int, screenWidthPx: Int): Bitmap {
        if (deviceRadiusPx <= 0 || screenWidthPx <= 0 || width <= 0 || height <= 0) return this
        val radius = deviceRadiusPx.toFloat() * width / screenWidthPx
        if (radius < 0.5f) return this
        return try {
            val out = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(out)
            val path = android.graphics.Path()
            path.addRoundRect(
                android.graphics.RectF(0f, 0f, width.toFloat(), height.toFloat()),
                radius, radius, android.graphics.Path.Direction.CW,
            )
            canvas.clipPath(path)
            canvas.drawBitmap(this, 0f, 0f, null)
            out
        } catch (t: Throwable) {
            Log.w(TAG, "圆角裁剪失败", t)
            this
        }
    }

    /** 任何一个环节不满足就退回普通跳转（只在日志里留一行原因）。 */
    private fun fail(reason: String, fallback: () -> Unit) {
        trace( "path=plain reason=$reason")
        Log.w(TAG, "退回普通跳转：$reason")
        fallback()
    }

    /** Compose 里拿到的 Context 常常被包装过，要一层层剥到底。 */
    internal fun findActivity(context: Context): Activity? {
        var c: Context? = context
        while (c != null) {
            if (c is Activity) return c
            c = (c as? ContextWrapper)?.baseContext
        }
        return null
    }

    /** 反射拿隐藏接口：先直取，失败再用元反射绕一层。 */
    private fun resolveMethod(): Method? {
        method?.let { return it }
        if (resolved) return method
        synchronized(this) {
            if (resolved) return method
            val params = arrayOf<Class<*>>(
                View::class.java, Bitmap::class.java,
                Int::class.javaPrimitiveType!!, Int::class.javaPrimitiveType!!,
                Int::class.javaPrimitiveType!!, Int::class.javaPrimitiveType!!,
                Float::class.javaPrimitiveType!!, Handler::class.java,
                Runnable::class.java, Runnable::class.java,
                Runnable::class.java, Runnable::class.java,
                Int::class.javaPrimitiveType!!,
            )
            var found: Method? = try {
                ActivityOptions::class.java
                    .getDeclaredMethod("makeScaleUpDown", *params)
                    .apply { isAccessible = true }
            } catch (t: Throwable) {
                null
            }
            if (found == null) {
                found = try {
                    val forName = Class::class.java.getDeclaredMethod("forName", String::class.java)
                    val classArray: Class<*> = emptyArray<Class<*>>().javaClass
                    val getDeclared = Class::class.java.getDeclaredMethod(
                        "getDeclaredMethod", String::class.java, classArray,
                    )
                    @Suppress("UNCHECKED_CAST")
                    val cls = forName.invoke(null, "android.app.ActivityOptions") as Class<*>
                    (getDeclared.invoke(cls, "makeScaleUpDown", *params) as Method)
                        .apply { isAccessible = true }
                } catch (t: Throwable) {
                    Log.w(TAG, "找不到 makeScaleUpDown", t)
                    null
                }
            }
            method = found
            resolved = true
            return found
        }
    }
}
