package com.codeborne.selenide.ai;

import com.browserup.bup.BrowserUpProxy;
import com.browserup.bup.proxy.CaptureType;
import com.codeborne.selenide.SelenideDriver;
import com.codeborne.selenide.proxy.SelenideProxyServer;
import de.sstoehr.harreader.model.Har;
import de.sstoehr.harreader.model.HarEntry;
import de.sstoehr.harreader.model.HarLog;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;

import java.util.List;

import static com.codeborne.selenide.ai.HarEntryTestFactory.entry;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class NetworkLogTest {
  private final List<HarEntry> entries = List.of(entry("https://a.test/1", 200), entry("https://b.test/2", 404));

  @Test
  void listsEntriesWithoutIndexByDefault() {
    assertThat(NetworkLog.list(entries, null, false))
      .isEqualTo("GET https://a.test/1 -> 200 - 0ms\nGET https://b.test/2 -> 404 - 0ms");
  }

  @Test
  void prefixesOriginalIndexWhenFilteringWithIndex() {
    assertThat(NetworkLog.list(entries, "b.test", true)).isEqualTo("[1] GET https://b.test/2 -> 404 - 0ms");
  }

  @Test
  void reportsNoMatches() {
    assertThat(NetworkLog.list(entries, "zzz", true)).isEqualTo("No matching network requests");
  }

  @Test
  void detailsShowStatusAndHeaders() {
    assertThat(NetworkLog.detail(entries.get(1))).contains("GET https://b.test/2").contains("Status: 404");
  }

  @Test
  void detailByIndexRejectsOutOfRange() {
    assertThatThrownBy(() -> NetworkLog.detail(entries, 5))
      .isInstanceOf(IllegalArgumentException.class)
      .hasMessage("No network request #5 (0..1)");
  }

  @Test
  void detailByIndexRejectsEmptyLog() {
    assertThatThrownBy(() -> NetworkLog.detail(List.of(), 0))
      .isInstanceOf(IllegalArgumentException.class)
      .hasMessage("No network requests captured yet");
  }

  @Test
  void latestMatchingReturnsNewestEntry() {
    assertThat(NetworkLog.latestMatching(List.of(entry("https://a.test/x", 200), entry("https://a.test/x", 500)), "/x")
      .getResponse().getStatus()).isEqualTo(500);
  }

  @Test
  void entriesStartsHarWhenMissing() {
    BrowserUpProxy proxy = mock();

    assertThat(NetworkLog.entries(proxy)).isEmpty();

    verify(proxy).newHar("selenide");
    verify(proxy).enableHarCaptureTypes(CaptureType.REQUEST_HEADERS, CaptureType.RESPONSE_HEADERS);
  }

  @Test
  void startCaptureRecordsHeadersInAFreshHar() {
    BrowserUpProxy proxy = mock();

    NetworkLog.startCapture(proxy);

    InOrder inOrder = inOrder(proxy);
    inOrder.verify(proxy).enableHarCaptureTypes(CaptureType.REQUEST_HEADERS, CaptureType.RESPONSE_HEADERS);
    inOrder.verify(proxy).newHar("selenide");
  }

  @Test
  void entriesReadsExistingHar() {
    BrowserUpProxy proxy = mock();
    Har har = new Har();
    HarLog log = new HarLog();
    log.setEntries(entries);
    har.setLog(log);
    when(proxy.getHar()).thenReturn(har);

    assertThat(NetworkLog.entries(proxy)).hasSize(2);
  }

  @Test
  void requireProxyExplainsHowToEnableIt() {
    SelenideDriver driver = mock();
    when(driver.getProxy()).thenThrow(new IllegalStateException("Proxy server is not enabled."));

    assertThatThrownBy(() -> NetworkLog.requireProxy(driver, "enable it please"))
      .isInstanceOf(IllegalStateException.class)
      .hasMessage("enable it please");
  }

  @Test
  void requireProxyReturnsProxy() {
    SelenideDriver driver = mock();
    SelenideProxyServer proxy = mock();
    when(driver.getProxy()).thenReturn(proxy);

    assertThat(NetworkLog.requireProxy(driver, "x")).isSameAs(proxy);
  }
}
