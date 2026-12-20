package com.tom.rv2ide.artificial.agent

import android.app.Activity
import android.app.Application
import android.content.Context
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.Toast
import android.graphics.PixelFormat
import android.net.Uri
import android.provider.Settings
import android.view.Gravity
import android.view.WindowManager
import android.content.Intent

/**
 * DarknesStudio: Claude bağlantısını gösteren yüzen robot.
 *
 * Overlay izni varsa TÜM sistemin (diğer uygulamaların) üstünde yüzer; izin yoksa yalnızca uygulama içinde görünür.
 * Sürüklenebilir; uzun basınca ayar menüsü açılır. Bağlıyken yeşil, bağlantı yokken kırmızı,
 * kapalıyken uykuda görünür. Durum [ClaudeLink.status] her 2 sn okunarak izlenir.
 */
object FloatingRobot : Application.ActivityLifecycleCallbacks {

  private const val PREFS = "floating_robot"
  private const val SIZE_DP = 92

  private val handler = Handler(Looper.getMainLooper())
  private var robot: RobotView? = null
  private var host: Activity? = null
  private var lastState = ""
  private var ticking = false
  private var appCtx: Context? = null
  private var overlay: RobotView? = null
  private var overlayLp: WindowManager.LayoutParams? = null
  private var dragStartX = 0
  private var dragStartY = 0

  private fun cur(): RobotView? = overlay ?: robot

  fun install(app: Application) {
    appCtx = app.applicationContext
    app.registerActivityLifecycleCallbacks(this)
    if (!ticking) {
      ticking = true
      handler.post(tick)
    }
  }

  private fun prefs(c: Context) = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

  private val tick =
      object : Runnable {
        override fun run() {
          try { update() } catch (_: Throwable) {}
          handler.postDelayed(this, 2000)
        }
      }

  private fun stateOf(status: String): String =
      when {
        status == "Bağlı" -> "on"
        status == "Kapalı" -> "off"
        else -> "err"
      }

  private fun update() {
    ensureOverlay()
    val r = cur() ?: return
    val state = stateOf(ClaudeLink.status)
    if (state == lastState) return
    lastState = state
    when (state) {
      "on" -> {
        r.setHue(140)
        r.express("happy")
        r.say("Claude bağlı")
      }
      "err" -> {
        r.setHue(0)
        r.express("sad")
        r.say("Claude bağlantısı yok")
      }
      else -> {
        r.setHue(250)
        r.stop()
        r.express("sleepy")
      }
    }
  }

  private fun canOverlay(c: Context) = Settings.canDrawOverlays(c)

  private fun sizePx(c: Context) = (SIZE_DP * c.resources.displayMetrics.density).toInt()

  /** İzin verildiyse robotu sistem penceresi olarak ekler; uygulama içi kopyayı kaldırır. */
  private fun ensureOverlay() {
    val c = appCtx ?: return
    if (overlay != null || !canOverlay(c)) return
    val wm = c.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    val dm = c.resources.displayMetrics
    val size = sizePx(c)
    val p = prefs(c)
    val lp =
        WindowManager.LayoutParams(
                size,
                size,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
                PixelFormat.TRANSLUCENT,
            )
            .apply {
              gravity = Gravity.TOP or Gravity.START
              softInputMode = WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
              x = p.getInt("ox", dm.widthPixels - size - (8 * dm.density).toInt())
                  .coerceIn(0, (dm.widthPixels - size).coerceAtLeast(0))
              y = p.getInt("oy", (dm.heightPixels * 0.55f).toInt())
                  .coerceIn(0, (dm.heightPixels - size).coerceAtLeast(0))
            }
    val r = RobotView(c)
    r.setHost(
        object : RobotView.Host {
          override fun onDragStart() {
            dragStartX = lp.x
            dragStartY = lp.y
          }

          override fun onDrag(dx: Float, dy: Float) {
            val d = c.resources.displayMetrics
            lp.x = (dragStartX + dx).toInt().coerceIn(0, (d.widthPixels - size).coerceAtLeast(0))
            lp.y = (dragStartY + dy).toInt().coerceIn(0, (d.heightPixels - size).coerceAtLeast(0))
            try { wm.updateViewLayout(r, lp) } catch (_: Throwable) {}
          }

          override fun onDragEnd() {
            prefs(c).edit().putInt("ox", lp.x).putInt("oy", lp.y).apply()
            dragStartX = lp.x
            dragStartY = lp.y
          }

          override fun onSettingsOpen() {
            lp.flags = lp.flags and WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE.inv()
            lp.width = WindowManager.LayoutParams.MATCH_PARENT
            lp.height = WindowManager.LayoutParams.MATCH_PARENT
            lp.x = 0
            lp.y = 0
            try { wm.updateViewLayout(r, lp) } catch (_: Throwable) {}
          }

          override fun onSettingsClose() {
            val d = c.resources.displayMetrics
            lp.flags = lp.flags or WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
            lp.width = size
            lp.height = size
            lp.x = prefs(c).getInt("ox", d.widthPixels - size).coerceIn(0, (d.widthPixels - size).coerceAtLeast(0))
            lp.y = prefs(c).getInt("oy", (d.heightPixels * 0.55f).toInt()).coerceIn(0, (d.heightPixels - size).coerceAtLeast(0))
            try { wm.updateViewLayout(r, lp) } catch (_: Throwable) {}
          }
        })
    try {
      wm.addView(r, lp)
    } catch (_: Throwable) {
      return
    }
    dragStartX = lp.x
    dragStartY = lp.y
    overlay = r
    overlayLp = lp
    lastState = ""
    detach()
  }

  private fun askOverlayOnce(a: Activity) {
    val p = prefs(a)
    if (canOverlay(a) || p.getBoolean("asked_overlay", false)) return
    p.edit().putBoolean("asked_overlay", true).apply()
    Toast.makeText(
            a,
            "Robot diğer uygulamaların üstünde yüzsün: açılan ekranda DarknesStudio için izni aç",
            Toast.LENGTH_LONG,
        )
        .show()
    try {
      a.startActivity(
          Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + a.packageName))
              .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (_: Throwable) {}
  }

  private fun attach(a: Activity) {
    ensureOverlay()
    if (overlay != null) return
    askOverlayOnce(a)
    detach()
    val content = a.findViewById<ViewGroup>(android.R.id.content) as? FrameLayout ?: return
    val size = sizePx(a)
    val r = RobotView(a)
    content.addView(r, FrameLayout.LayoutParams(size, size))
    robot = r
    host = a
    lastState = ""
    val p = prefs(a)
    content.post {
      val x = p.getFloat("x", Float.NaN)
      val y = p.getFloat("y", Float.NaN)
      val maxX = (content.width - size).toFloat().coerceAtLeast(0f)
      val maxY = (content.height - size).toFloat().coerceAtLeast(0f)
      r.x = if (x.isNaN()) maxX - 8 * a.resources.displayMetrics.density else x.coerceIn(0f, maxX)
      r.y = if (y.isNaN()) maxY * 0.6f else y.coerceIn(0f, maxY)
    }
    // Uygulama içi mod: uzun basışta ayarlar tam ekran açılır.
    r.setHost(
        object : RobotView.Host {
          var sx = 0f
          var sy = 0f
          var bx = 0f
          var by = 0f

          override fun onDragStart() {
            bx = r.x
            by = r.y
          }

          override fun onDrag(dx: Float, dy: Float) {
            r.x = (bx + dx).coerceIn(0f, (content.width - size).toFloat().coerceAtLeast(0f))
            r.y = (by + dy).coerceIn(0f, (content.height - size).toFloat().coerceAtLeast(0f))
          }

          override fun onDragEnd() {
            p.edit().putFloat("x", r.x).putFloat("y", r.y).apply()
          }

          override fun onSettingsOpen() {
            sx = r.x
            sy = r.y
            r.x = 0f
            r.y = 0f
            r.layoutParams = FrameLayout.LayoutParams(-1, -1)
          }

          override fun onSettingsClose() {
            r.layoutParams = FrameLayout.LayoutParams(size, size)
            r.x = sx
            r.y = sy
          }
        })
  }

  private fun detach() {
    val r = robot ?: return
    val a = host
    if (a != null) {
      prefs(a).edit().putFloat("x", r.x).putFloat("y", r.y).apply()
    }
    (r.parent as? ViewGroup)?.removeView(r)
    robot = null
    host = null
  }

  override fun onActivityResumed(a: Activity) = attach(a)

  override fun onActivityPaused(a: Activity) {
    if (host === a) detach()
  }

  override fun onActivityCreated(a: Activity, s: Bundle?) {}
  override fun onActivityStarted(a: Activity) {}
  override fun onActivityStopped(a: Activity) {}
  override fun onActivitySaveInstanceState(a: Activity, s: Bundle) {}
  override fun onActivityDestroyed(a: Activity) {}
}
