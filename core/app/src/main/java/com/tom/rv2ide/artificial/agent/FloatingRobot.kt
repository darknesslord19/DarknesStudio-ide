package com.tom.rv2ide.artificial.agent

import android.app.Activity
import android.app.Application
import android.content.Context
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.ViewGroup
import android.widget.FrameLayout

/**
 * DarknesStudio: Claude bağlantısını gösteren yüzen robot.
 *
 * Her etkin ekranın üstüne eklenir, sürüklenebilir. Bağlıyken yeşil, bağlantı yokken kırmızı,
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

  fun install(app: Application) {
    app.registerActivityLifecycleCallbacks(this)
  }

  private fun prefs(c: Context) = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

  private val tick =
      object : Runnable {
        override fun run() {
          update()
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
    val r = robot ?: return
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

  private fun attach(a: Activity) {
    detach()
    val content = a.findViewById<ViewGroup>(android.R.id.content) as? FrameLayout ?: return
    val size = (SIZE_DP * a.resources.displayMetrics.density).toInt()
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
    if (!ticking) {
      ticking = true
      handler.post(tick)
    }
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
