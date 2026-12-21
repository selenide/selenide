package com.codeborne.selenide.ai;

import org.jspecify.annotations.Nullable;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.logging.LogEntry;
import org.openqa.selenium.logging.LogType;

import java.util.List;
import java.util.logging.Level;

/**
 * Browser console log entries (Chromium-based browsers only), shared by Selenide CLI and Selenide MCP.
 */
public final class ConsoleLogs {
  private ConsoleLogs() {
  }

  /**
   * @param level minimum level to return: ALL (default), SEVERE, WARNING or INFO
   */
  public static String read(WebDriver driver, @Nullable String level) {
    Level minLevel = level == null || "ALL".equals(level) ? Level.ALL : Level.parse(level);
    List<LogEntry> entries = driver.manage().logs().get(LogType.BROWSER).getAll().stream()
      .filter(e -> e.getLevel().intValue() >= minLevel.intValue())
      .toList();
    if (entries.isEmpty()) {
      return "No console logs";
    }
    StringBuilder sb = new StringBuilder();
    for (LogEntry entry : entries) {
      sb.append("[").append(entry.getLevel().getName()).append("] ").append(entry.getMessage()).append("\n");
    }
    return sb.toString().stripTrailing();
  }
}
