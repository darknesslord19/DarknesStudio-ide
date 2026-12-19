package com.tom.rv2ide.artificial.agent

import com.tom.rv2ide.ai.tool.ToolExecutionAuditPort
import com.tom.rv2ide.app.BaseApplication
import java.io.File
import java.io.FileOutputStream

/**
 * DarknesStudio: Claude bağlantısıyla uzaktan çalışan her aracın kalıcı denetim kaydı.
 *
 * Her olay `filesDir/ai/claude-link-audit.jsonl` dosyasına bir satır olarak eklenir ve diske
 * eşitlenir (fsync). Gizli bilgiler [ToolExecutionAuditPort.Event] içinde zaten maskelenir.
 * Yazılamazsa istisna fırlatılır; araç çalıştırma denetim kaydı olmadan ilerlemez.
 */
object ClaudeLinkAudit : ToolExecutionAuditPort {
  private val lock = Any()

  override fun appendDurable(event: ToolExecutionAuditPort.Event) {
    val dir = File(BaseApplication.getBaseInstance().filesDir, "ai").apply { mkdirs() }
    val line = event.toJson().toString() + "\n"
    synchronized(lock) {
      FileOutputStream(File(dir, "claude-link-audit.jsonl"), true).use { out ->
        out.write(line.toByteArray(Charsets.UTF_8))
        out.flush()
        out.fd.sync()
      }
    }
  }
}
