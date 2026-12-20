package com.tom.rv2ide.artificial.agent

import android.content.Context
import java.net.HttpURLConnection
import java.net.URL
import org.json.JSONObject

/**
 * DarknesStudio: Claude bağlantısı.
 *
 * Uygulama, `relay/server.py` sunucusuna bağlanır (adres: https://.../mcp/<gizli>). Sunucu Claude'dan
 * gelen araç çağrılarını sıraya koyar, bu sınıf onları çeker, IDE'nin kendi araçlarıyla
 * ([AgentOrchestrator.executeRemoteTool]) çalıştırır ve sonucu geri gönderir.
 *
 * Ana anahtar kapalıysa hiçbir ağ isteği yapılmaz. "Tam yetki" kapalıyken onay gerektiren araçlar reddedilir.
 */
object ClaudeLink {

  private const val PREFS = "claude_link"
  private const val WORKSPACE = "/storage/emulated/0/AndroidIDEProjects"

  @Volatile
  var status: String = "Kapalı"
    private set

  @Volatile private var base = ""
  @Volatile private var fullAuthority = false
  private var thread: Thread? = null
  private var keepHeld = false

  private fun prefs(c: Context) =
      c.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

  fun url(c: Context): String = prefs(c).getString("url", "") ?: ""

  fun enabled(c: Context): Boolean = prefs(c).getBoolean("enabled", false)

  fun fullAuthority(c: Context): Boolean = prefs(c).getBoolean("full", false)

  fun save(c: Context, url: String, enabled: Boolean, full: Boolean) {
    prefs(c).edit().putString("url", url.trim()).putBoolean("enabled", enabled)
        .putBoolean("full", full).apply()
    refresh(c)
  }

  /** Ayarlar değişince ve uygulama açılınca çağrılır. */
  @Synchronized
  fun refresh(context: Context) {
    val c = context.applicationContext
    val p = prefs(c)
    val u = p.getString("url", "") ?: ""
    fullAuthority = p.getBoolean("full", false)
    base =
        if (p.getBoolean("enabled", false) && u.startsWith("https://") && u.contains("/mcp/"))
            u.replace("/mcp/", "/app/")
        else ""
    if (base.isEmpty()) {
      status = "Kapalı"
      if (keepHeld) {
        keepHeld = false
        AgentKeepAlive.release()
      }
      return
    }
    // Bağlantı açıkken ön plan hizmeti + wakelock: ekran kapanınca / arka plana gidince koparak uyumasın.
    if (!keepHeld) {
      keepHeld = true
      AgentKeepAlive.acquire()
    }
    if (thread?.isAlive == true) return
    thread =
        Thread({ loop() }, "claude-link").apply {
          isDaemon = true
          start()
        }
  }

  private fun send(url: String, body: String): Int {
    val c = URL(url).openConnection() as HttpURLConnection
    try {
      c.connectTimeout = 60000
      c.readTimeout = 40000
      c.doOutput = true
      c.requestMethod = "POST"
      c.setRequestProperty("Content-Type", "application/json")
      c.outputStream.use { it.write(body.toByteArray()) }
      return c.responseCode
    } finally {
      c.disconnect()
    }
  }

  private fun loop() {
    val orchestrator = AssistantOrchestratorProvider.get()
    var registered = ""
    var wait = 3000L
    while (base.isNotEmpty()) {
      val current = base
      try {
        if (registered != current) {
          val tools = JSONObject().put("tools", orchestrator.describeRemoteTools()).toString()
          check(send("$current/tools", tools) == 204) { "kayıt" }
          registered = current
        }
        val get = URL("$current/poll").openConnection() as HttpURLConnection
        get.connectTimeout = 60000
        get.readTimeout = 40000
        val code = get.responseCode
        check(code == 200 || code == 204) { "HTTP $code" }
        if (current != base) {
          get.disconnect()
          continue
        }
        wait = 3000L
        status = "Bağlı"
        if (code == 204) {
          get.disconnect()
          continue
        }
        val job = JSONObject(get.inputStream.bufferedReader().readText())
        get.disconnect()
        val reply = JSONObject().put("id", job.getString("id"))
        try {
          check(current == base) { "Bağlantı kapatıldı" }
          ClaudeOps.begin(job.getString("tool"))
          val result =
              orchestrator.executeRemoteTool(
                  job.getString("tool"),
                  job.optJSONObject("args") ?: JSONObject(),
                  fullAuthority,
                  WORKSPACE)
          reply.put("text", result.content ?: "").put("ok", !result.isError)
          ClaudeOps.end(job.getString("tool"), !result.isError)
        } catch (e: Exception) {
          ClaudeOps.end(job.optString("tool", "?"), false)
          reply.put("text", e.message ?: e.javaClass.simpleName).put("ok", false)
        }
        send("$current/result", reply.toString())
      } catch (e: Exception) {
        if (current != base) continue
        status = "Bağlanamadı: ${e.message ?: e.javaClass.simpleName}".replace(current, "sunucu")
        registered = ""
        try {
          Thread.sleep(wait)
        } catch (_: InterruptedException) {
          return
        }
        wait = (wait * 2).coerceAtMost(15000L)
      }
    }
    status = "Kapalı"
  }
}
