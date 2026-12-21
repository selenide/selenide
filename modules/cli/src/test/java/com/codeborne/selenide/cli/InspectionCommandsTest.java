package com.codeborne.selenide.cli;

import com.codeborne.selenide.SelenideDriver;
import com.codeborne.selenide.cli.CommandExecutor.Result;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.UnsupportedCommandException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.logging.LogEntry;
import org.openqa.selenium.logging.LogType;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.logging.Level;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.withSettings;

class InspectionCommandsTest {
  private final WebDriver webDriver = mock(withSettings().defaultAnswer(RETURNS_DEEP_STUBS));
  private final SelenideDriver driver = mock();
  private final InspectionCommands commands = new InspectionCommands(driver);

  InspectionCommandsTest() {
    when(driver.getWebDriver()).thenReturn(webDriver);
  }

  private Result run(String... args) {
    return commands.execute(Args.ofTokens(List.of(args)));
  }

  @Test
  void tabListShowsTabs() {
    when(webDriver.getWindowHandle()).thenReturn("h1");
    when(webDriver.getWindowHandles()).thenReturn(new LinkedHashSet<>(List.of("h1")));
    when(webDriver.getTitle()).thenReturn("Home");
    when(webDriver.getCurrentUrl()).thenReturn("https://a.test");

    Result result = run("tab", "list");

    assertThat(result.ok()).isTrue();
    assertThat(result.output()).contains("[0] handle=\"h1\" title=\"Home\" url=\"https://a.test\" (active)");
  }

  @Test
  void tabNewOpensUrl() {
    Result result = run("tab", "new", "https://b.test");

    assertThat(result.ok()).isTrue();
    assertThat(result.output()).isEqualTo("Opened new tab at https://b.test");
    verify(driver).open("https://b.test");
  }

  @Test
  void tabSelectSwitchesByIndex() {
    when(webDriver.getWindowHandles()).thenReturn(new LinkedHashSet<>(List.of("h1", "h2")));

    Result result = run("tab", "select", "1");

    assertThat(result.output()).isEqualTo("Switched to tab: h2");
  }

  @Test
  void tabSelectRejectsNonNumericIndex() {
    Result result = run("tab", "select", "x");

    assertThat(result.ok()).isFalse();
    assertThat(result.output()).contains("index");
  }

  @Test
  void tabSelectRejectsOutOfRangeIndex() {
    when(webDriver.getWindowHandles()).thenReturn(new LinkedHashSet<>(List.of("h1")));

    Result result = run("tab", "select", "99");

    assertThat(result.ok()).isFalse();
    assertThat(result.output()).contains("Tab index 99 out of range (0..0)");
  }

  @Test
  void tabCloseOfTheOnlyTabReportsIt() {
    when(webDriver.getWindowHandle()).thenReturn("h1");
    when(webDriver.getWindowHandles()).thenReturn(new LinkedHashSet<>(List.of("h1")));

    assertThat(run("tab", "close").output()).isEqualTo("Closed last tab; no remaining tabs");
  }

  @Test
  void tabWithoutSubcommandShowsUsage() {
    Result result = run("tab");

    assertThat(result.ok()).isFalse();
    assertThat(result.output()).isEqualTo("usage: tab list|new [url]|select <n>|close [n]");
  }

  @Test
  void tabWithUnknownSubcommandShowsUsage() {
    Result result = run("tab", "bogus");

    assertThat(result.ok()).isFalse();
    assertThat(result.output()).startsWith("usage: tab");
  }

  @Test
  void consoleShowsLogsFilteredByLevel() {
    when(webDriver.manage().logs().get(LogType.BROWSER).getAll())
      .thenReturn(List.of(new LogEntry(Level.INFO, 1, "hello"), new LogEntry(Level.SEVERE, 2, "boom")));

    assertThat(run("console").output()).isEqualTo("[INFO] hello\n[SEVERE] boom");
    assertThat(run("console", "SEVERE").output()).isEqualTo("[SEVERE] boom");
  }

  @Test
  void consoleRejectsUnknownLevel() {
    assertThat(run("console", "bogus").ok()).isFalse();
  }

  @Test
  void consoleReportsUnsupportedBrowserAsError() {
    when(webDriver.manage().logs()).thenThrow(new UnsupportedCommandException("log types not supported"));

    Result result = run("console");

    assertThat(result.ok()).isFalse();
    assertThat(result.output()).contains("not supported");
  }
}
