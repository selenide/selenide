package com.codeborne.selenide.cli;

import com.browserup.bup.BrowserUpProxy;
import com.codeborne.selenide.SelenideDriver;
import com.codeborne.selenide.SelenideElement;
import com.codeborne.selenide.Selectors;
import com.codeborne.selenide.cli.CommandExecutor.Result;
import com.codeborne.selenide.proxy.SelenideProxyServer;
import de.sstoehr.harreader.model.Har;
import de.sstoehr.harreader.model.HarEntry;
import de.sstoehr.harreader.model.HarLog;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.By;
import org.openqa.selenium.UnsupportedCommandException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.logging.LogEntry;
import org.openqa.selenium.logging.LogType;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.logging.Level;

import static com.codeborne.selenide.cli.HarEntryTestFactory.entry;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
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

  @Test
  void snapshotUsesDefaults() {
    when(driver.executeJavaScript(anyString(), any(), any(), any(), any())).thenReturn("<snapshot>");

    assertThat(run("snapshot").output()).isEqualTo("<snapshot>");

    verify(driver).executeJavaScript(contains("snapshot("), isNull(), eq("assert"), eq(true), isNull());
  }

  @Test
  void snapshotPassesSelectorAndOptions() {
    when(driver.executeJavaScript(anyString(), any(), any(), any(), any())).thenReturn("<snapshot>");

    run("snapshot", "--mode=full", "--depth=3", "--all", "#main");

    verify(driver).executeJavaScript(contains("snapshot("), eq("#main"), eq("full"), eq(false), eq(3));
  }

  @Test
  void snapshotRejectsUnknownMode() {
    Result result = run("snapshot", "--mode=bogus");

    assertThat(result.ok()).isFalse();
    assertThat(result.output()).contains("action", "assert", "full");
  }

  @Test
  void snapshotRejectsInvalidDepth() {
    assertThat(run("snapshot", "--depth=x").ok()).isFalse();
  }

  @Test
  void locatorSuggestsLocatorsForElement() {
    SelenideElement element = mock();
    when(element.getTagName()).thenReturn("input");
    when(element.getAttribute("id")).thenReturn("email");
    when(element.getWrappedDriver()).thenReturn(webDriver);
    when(element.getWrappedElement()).thenReturn(element);
    when(webDriver.findElements(By.cssSelector("#email"))).thenReturn(List.of(element));
    when(driver.$(By.cssSelector("#email"))).thenReturn(element);

    Result result = run("locator", "#email");

    assertThat(result.ok()).isTrue();
    assertThat(result.output()).startsWith("Recommended: $(\"#email\")");
  }

  @Test
  void locatorAcceptsUnquotedMultiWordSelector() {
    SelenideElement element = mock();
    when(element.getTagName()).thenReturn("a");
    when(element.getWrappedDriver()).thenReturn(webDriver);
    when(element.getWrappedElement()).thenReturn(element);
    when(driver.$(Selectors.byText("Sign In"))).thenReturn(element);

    assertThat(run("locator", "text=Sign", "In").ok()).isTrue();
  }

  @Test
  void locatorWithoutSelectorIsAnError() {
    assertThat(run("locator").ok()).isFalse();
  }

  @Test
  void locatorReportsMissingElementAsFirstLineOnly() {
    SelenideElement element = mock();
    when(element.getTagName()).thenThrow(new IllegalStateException("Element not found {#nope}\nScreenshot: file:/x"));
    when(driver.$(By.cssSelector("#nope"))).thenReturn(element);

    Result result = run("locator", "#nope");

    assertThat(result.ok()).isFalse();
    assertThat(result.output()).isEqualTo("Element not found {#nope}");
  }

  @Test
  void networkListsRequestsWithIndex() {
    withHar(entry("https://a.test/1", 200), entry("https://b.test/api", 404));

    assertThat(run("network").output())
      .contains("[0] GET https://a.test/1 -> 200")
      .contains("[1] GET https://b.test/api -> 404");
    assertThat(run("network", "api").output()).isEqualTo("[1] GET https://b.test/api -> 404 - 0ms");
  }

  @Test
  void networkShowsDetailsByIndex() {
    withHar(entry("https://a.test/1", 200), entry("https://b.test/api", 404));

    assertThat(run("network", "1").output()).contains("GET https://b.test/api").contains("Status: 404");
  }

  @Test
  void networkRejectsOutOfRangeIndex() {
    withHar(entry("https://a.test/1", 200));

    Result result = run("network", "99");

    assertThat(result.ok()).isFalse();
    assertThat(result.output()).isEqualTo("No network request #99 (0..0)");
  }

  @Test
  void networkExplainsHowToEnableTheProxy() {
    when(driver.getProxy()).thenThrow(new IllegalStateException("Proxy server is not enabled."));

    Result result = run("network");

    assertThat(result.ok()).isFalse();
    assertThat(result.output()).contains("--proxy-enabled").contains("selenide close");
  }

  private void withHar(HarEntry... entries) {
    SelenideProxyServer proxy = mock();
    BrowserUpProxy browserUpProxy = mock();
    when(driver.getProxy()).thenReturn(proxy);
    when(proxy.getProxy()).thenReturn(browserUpProxy);
    Har har = new Har();
    HarLog log = new HarLog();
    log.setEntries(List.of(entries));
    har.setLog(log);
    when(browserUpProxy.getHar()).thenReturn(har);
  }

  @Test
  void locatorSurvivesSelenideAssertionErrors() {
    SelenideElement element = mock();
    when(element.getTagName()).thenThrow(new AssertionError("Element not found {#nope}\nScreenshot: file:/x"));
    when(driver.$(By.cssSelector("#nope"))).thenReturn(element);

    Result result = run("locator", "#nope");

    assertThat(result.ok()).isFalse();
    assertThat(result.output()).isEqualTo("Element not found {#nope}");
  }
}
