package com.tom.rv2ide.artificial.agent

import android.app.Activity
import android.app.Application
import android.content.Context
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.ImageView
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import com.tom.rv2ide.R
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
    refreshPanel()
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


  // ---- Takip menüsü (eski DarknesStudio uygulamasındaki robot paneli) ----
  private var panel: LinearLayout? = null
  private var panelLp: WindowManager.LayoutParams? = null
  private var drawer = false

  private fun dp(v: Int): Int {
    val c = appCtx ?: return v
    return (v * c.resources.displayMetrics.density).toInt()
  }

  private fun shape(color: Int, radius: Int, line: Int) =
      GradientDrawable().apply {
        setColor(color)
        cornerRadius = dp(radius).toFloat()
        setStroke(dp(1), line)
      }

  private fun label(t: String, size: Float, color: Int) =
      TextView(appCtx).apply {
        text = t
        textSize = size
        setTextColor(color)
      }

  private fun icon(res: Int, color: Int, size: Int) =
      ImageView(appCtx).apply {
        setImageResource(res)
        setColorFilter(color)
        layoutParams = LinearLayout.LayoutParams(dp(size), dp(size))
      }

  private fun button(res: Int, t: String, color: Int, action: () -> Unit) =
      LinearLayout(appCtx).apply {
        gravity = Gravity.CENTER
        background = shape(0xFF1B1F27.toInt(), 12, 0xFF242A34.toInt())
        isClickable = true
        contentDescription = t
        setOnClickListener { action() }
        addView(icon(res, color, 16))
        addView(label(t, 13f, color).apply { maxLines = 1; setPadding(dp(8), 0, 0, 0) })
      }

  private fun steps(accent: Int): View {
    val ok = 0xFF3DDC97.toInt()
    val muted = 0xFF8B94A6.toInt()
    val line = 0xFF242A34.toInt()
    val at = ClaudeOps.stage
    val box =
        LinearLayout(appCtx).apply {
          background = shape(0xFF0C0E12.toInt(), 14, line)
          setPadding(dp(4), dp(12), dp(4), dp(10))
        }
    listOf(
            R.drawable.ic_robot_code to "Kodlanıyor",
            R.drawable.ic_robot_gear to "Derleniyor",
            R.drawable.ic_robot_check to "Hazır")
        .forEachIndexed { i, step ->
          val done = at >= 0 && (i < at || at == 2)
          val current = i == at && at < 2
          val active = if (current && ClaudeOps.failed) 0xFFFF7369.toInt() else accent
          val color = if (done) ok else if (current) active else muted
          if (i > 0)
              box.addView(
                  View(appCtx).apply { setBackgroundColor(if (at >= i) ok else line) },
                  LinearLayout.LayoutParams(0, dp(2), 1f).apply { topMargin = dp(19) })
          val column =
              LinearLayout(appCtx).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER_HORIZONTAL
              }
          val circle =
              LinearLayout(appCtx).apply {
                gravity = Gravity.CENTER
                background =
                    shape(
                        if (done || current) (color and 0x00FFFFFF) or 0x26000000
                        else 0xFF1B1F27.toInt(),
                        20,
                        if (done || current) color else line)
                addView(icon(step.first, color, 19))
              }
          column.addView(circle, LinearLayout.LayoutParams(dp(40), dp(40)))
          column.addView(
              label(step.second, 11f, if (done || current) 0xFFEDF0F5.toInt() else muted).apply {
                gravity = Gravity.CENTER
                maxLines = 1
                setPadding(0, dp(6), 0, 0)
              },
              LinearLayout.LayoutParams(-1, -2))
          box.addView(column, LinearLayout.LayoutParams(dp(74), -2))
        }
    return box
  }

  private fun fill() {
    val c = appCtx ?: return
    val box = panel ?: return
    val text = 0xFFEDF0F5.toInt()
    val muted = 0xFF8B94A6.toInt()
    val red = 0xFFFF7A70.toInt()
    val ok = 0xFF3DDC97.toInt()
    val accent = 0xFF7AA2F7.toInt()
    val connected = ClaudeLink.status == "Bağlı"
    box.removeAllViews()
    box.background = shape(0xFA14171D.toInt(), 18, 0xFF242A34.toInt())
    box.setPadding(dp(14), dp(14), dp(14), dp(14))

    val header = LinearLayout(c).apply { gravity = Gravity.CENTER_VERTICAL }
    header.addView(label("●", 10f, if (connected) ok else muted).apply { setPadding(0, 0, dp(8), 0) })
    header.addView(
        label(if (connected) "Claude bağlı" else "Claude: " + ClaudeLink.status, 15f, text).apply {
          setTypeface(null, Typeface.BOLD)
          maxLines = 1
        },
        LinearLayout.LayoutParams(0, -2, 1f))
    val arrow =
        LinearLayout(c).apply {
          gravity = Gravity.CENTER
          background = shape(0xFF1B1F27.toInt(), 10, 0xFF242A34.toInt())
          isClickable = true
          contentDescription = "Menü"
          setOnClickListener { drawer = !drawer; refreshPanel() }
          addView(icon(if (drawer) R.drawable.ic_robot_up else R.drawable.ic_robot_down, accent, 20))
        }
    header.addView(arrow, LinearLayout.LayoutParams(dp(44), dp(36)))
    box.addView(header)
    box.addView(steps(accent), LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10) })

    val entries = ClaudeOps.log()
    val log = label(if (entries.isEmpty()) "Henüz işlem yok." else entries.joinToString("\n"), 12f, muted)
    box.addView(
        ScrollView(c).apply { addView(log) },
        LinearLayout.LayoutParams(-1, dp(68)).apply { topMargin = dp(10) })

    fun row(vararg buttons: View) {
      val r = LinearLayout(c)
      buttons.forEachIndexed { i, b ->
        r.addView(b, LinearLayout.LayoutParams(0, dp(44), 1f).apply { if (i > 0) leftMargin = dp(8) })
      }
      box.addView(r, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
    }
    if (drawer) {
      val on = ClaudeLink.enabled(c)
      row(
          button(R.drawable.ic_robot_link, if (on) "Bağlantıyı kes" else "Bağlan", if (on) red else accent) {
            ClaudeLink.save(c, ClaudeLink.url(c), !on, ClaudeLink.fullAuthority(c))
            refreshPanel()
          },
          button(R.drawable.ic_robot_tune, "Robot ayarı", text) {
            closePanel()
            overlay?.openSettings(null)
          })
      row(
          button(R.drawable.ic_robot_close, "Paneli kapat", muted) { closePanel() },
          button(R.drawable.ic_robot_gear, "IDE'yi aç", text) {
            closePanel()
            c.packageManager.getLaunchIntentForPackage(c.packageName)?.let {
              c.startActivity(it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }
          })
    }

    box.addView(
        View(c).apply { setBackgroundColor(0xFF242A34.toInt()) },
        LinearLayout.LayoutParams(-1, dp(1)).apply { topMargin = dp(12) })
    val status = ClaudeOps.text
    val color =
        if (status.contains("başarılı")) ok
        else if (ClaudeOps.failed) red
        else if (ClaudeOps.busy) accent else text
    box.addView(label(status, 13f, color), LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10) })
  }

  private fun openPanel() {
    val c = appCtx ?: return
    val wm = c.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    drawer = false
    val box = LinearLayout(c).apply { orientation = LinearLayout.VERTICAL }
    val at =
        WindowManager.LayoutParams(
                dp(310),
                ViewGroup.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                PixelFormat.TRANSLUCENT)
            .apply { gravity = Gravity.TOP or Gravity.START }
    panel = box
    panelLp = at
    fill()
    try { wm.addView(box, at) } catch (_: Throwable) { panel = null; panelLp = null; return }
    placePanel()
  }

  private fun closePanel() {
    val c = appCtx ?: return
    val b = panel ?: return
    try { (c.getSystemService(Context.WINDOW_SERVICE) as WindowManager).removeView(b) } catch (_: Throwable) {}
    panel = null
    panelLp = null
  }

  private fun placePanel() {
    val c = appCtx ?: return
    val box = panel ?: return
    val at = panelLp ?: return
    val r = overlayLp ?: return
    val screen = c.resources.displayMetrics
    box.measure(
        View.MeasureSpec.makeMeasureSpec(dp(310), View.MeasureSpec.EXACTLY),
        View.MeasureSpec.UNSPECIFIED)
    val h = box.measuredHeight
    at.x = (r.x + dp(46) - dp(155)).coerceIn(dp(8), maxOf(dp(8), screen.widthPixels - dp(318)))
    at.y = if (r.y + dp(92) + h < screen.heightPixels) r.y + dp(92) else maxOf(0, r.y - h)
    try { (c.getSystemService(Context.WINDOW_SERVICE) as WindowManager).updateViewLayout(box, at) } catch (_: Throwable) {}
  }

  /** Panel açıksa içeriğini yeniler (her iş değişince çağrılır). */
  fun refreshPanel() {
    handler.post {
      if (panel != null) {
        try { fill(); placePanel() } catch (_: Throwable) {}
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
            placePanel()
          }

          override fun onDragEnd() {
            prefs(c).edit().putInt("ox", lp.x).putInt("oy", lp.y).apply()
            dragStartX = lp.x
            dragStartY = lp.y
          }

          override fun onSettingsOpen() {
            closePanel()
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
    r.setOnClickListener { if (panel == null) openPanel() else closePanel() }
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
