package com.tom.rv2ide.artificial.agent

import java.util.ArrayDeque

/** DarknesStudio: Claude'un yaptığı işlerin özeti (robotun takip menüsü bunu gösterir). */
object ClaudeOps {
  /** -1 işlem yok, 0 Kodlanıyor, 1 Derleniyor, 2 Hazır */
  @Volatile var stage = -1
  @Volatile var failed = false
  @Volatile var busy = false
  @Volatile var text = "Hazır"
  private val entries = ArrayDeque<String>()

  @Synchronized fun log(): List<String> = entries.toList()

  @Synchronized
  private fun add(line: String) {
    entries.addLast(line)
    while (entries.size > 12) entries.removeFirst()
  }

  private fun isBuild(t: String) =
      t == "gradle_build" || t == "apk_build" || t == "build_variant" || t == "github_actions_build"

  private fun isEdit(t: String) =
      t.startsWith("file_write") || t == "file_edit" || t == "file_copy" || t == "file_move" ||
          t == "file_delete" || t == "create_project" || t == "apk_edit"

  fun begin(tool: String) {
    busy = true
    failed = false
    when {
      isBuild(tool) -> { stage = 1; text = "Derleniyor…" }
      isEdit(tool) -> { stage = 0; text = "Kodlanıyor…" }
      tool == "install_apk" || tool == "launch_app" -> { text = "Kuruluyor…" }
      else -> { text = "Çalışıyor: $tool" }
    }
    add("▶ $tool")
    FloatingRobot.refreshPanel()
  }

  fun end(tool: String, ok: Boolean) {
    busy = false
    failed = !ok
    if (!ok) {
      text = "Hata: $tool"
      add("✖ $tool")
    } else {
      add("✔ $tool")
      if (isBuild(tool)) { stage = 2; text = "Derleme bitti, operasyon başarılı" }
      else if (tool == "install_apk") { stage = 2; text = "Kurulum tamam, operasyon başarılı" }
      else text = "Hazır"
    }
    FloatingRobot.refreshPanel()
  }
}
