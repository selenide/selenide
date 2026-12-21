package com.codeborne.selenide.ai;

import org.junit.jupiter.api.Test;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.logging.LogEntry;
import org.openqa.selenium.logging.LogType;

import java.util.List;
import java.util.logging.Level;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.withSettings;

class ConsoleLogsTest {
  private final WebDriver driver = mock(withSettings().defaultAnswer(RETURNS_DEEP_STUBS));

  private void logs(LogEntry... entries) {
    when(driver.manage().logs().get(LogType.BROWSER).getAll()).thenReturn(List.of(entries));
  }

  @Test
  void filtersByMinimumLevel() {
    logs(new LogEntry(Level.INFO, 1, "hello"), new LogEntry(Level.SEVERE, 2, "boom"));

    assertThat(ConsoleLogs.read(driver, "SEVERE")).isEqualTo("[SEVERE] boom");
  }

  @Test
  void returnsAllEntriesByDefault() {
    logs(new LogEntry(Level.INFO, 1, "hello"), new LogEntry(Level.SEVERE, 2, "boom"));

    assertThat(ConsoleLogs.read(driver, null)).isEqualTo("[INFO] hello\n[SEVERE] boom");
  }

  @Test
  void reportsWhenThereAreNoLogs() {
    logs();

    assertThat(ConsoleLogs.read(driver, "ALL")).isEqualTo("No console logs");
  }

  @Test
  void rejectsUnknownLevel() {
    assertThatThrownBy(() -> ConsoleLogs.read(driver, "bogus")).isInstanceOf(IllegalArgumentException.class);
  }
}
