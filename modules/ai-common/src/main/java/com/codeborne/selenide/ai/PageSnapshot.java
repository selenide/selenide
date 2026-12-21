package com.codeborne.selenide.ai;

import com.codeborne.selenide.SelenideDriver;
import org.jspecify.annotations.Nullable;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.stream.Collectors;

/**
 * Compact text snapshot of the page DOM, shared by Selenide CLI and Selenide MCP.
 */
public class PageSnapshot {
  private static final String SNAPSHOT_JS = loadSnapshotJs();

  public String build(SelenideDriver driver, @Nullable String selector,
                      String mode, boolean visibleOnly, @Nullable Integer maxDepth) {
    String js = SNAPSHOT_JS + "\nreturn snapshot(arguments[0], arguments[1], arguments[2], arguments[3]);";
    return driver.executeJavaScript(js, selector, mode, visibleOnly, maxDepth);
  }

  private static String loadSnapshotJs() {
    var is = PageSnapshot.class.getResourceAsStream("snapshot.js");
    if (is == null) throw new IllegalStateException("snapshot.js not found");
    try (is; var reader = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
      return reader.lines().collect(Collectors.joining("\n"));
    }
    catch (Exception e) {
      throw new IllegalStateException("Failed to load snapshot.js", e);
    }
  }
}
