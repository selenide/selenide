package com.codeborne.selenide.cli;

import com.browserup.bup.BrowserUpProxy;
import com.codeborne.selenide.SelenideDriver;
import com.codeborne.selenide.proxy.SelenideProxyServer;
import de.sstoehr.harreader.model.Har;
import de.sstoehr.harreader.model.HarLog;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;

import java.util.List;

import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class SelenideExecutorCaptureTest {
  private final SelenideDriver driver = mock();
  private final SelenideProxyServer proxyServer = mock();
  private final BrowserUpProxy proxy = mock();

  SelenideExecutorCaptureTest() {
    when(driver.getProxy()).thenReturn(proxyServer);
    when(proxyServer.getProxy()).thenReturn(proxy);
    Har har = new Har();
    HarLog log = new HarLog();
    log.setEntries(List.of());
    har.setLog(log);
    when(proxy.getHar()).thenReturn(har);
  }

  @Test
  void constructorDoesNotLaunchTheBrowser() {
    SelenideExecutor executor = new SelenideExecutor(driver, true);
    try {
      verifyNoInteractions(driver);
    }
    finally {
      executor.shutdown();
    }
  }

  @Test
  void startsHeaderCapturingHarBeforeTheFirstCommand() {
    SelenideExecutor executor = new SelenideExecutor(driver, true);
    try {
      executor.execute(List.of("network"));
      executor.execute(List.of("network"));

      InOrder inOrder = inOrder(driver, proxy);
      inOrder.verify(driver).getAndCheckWebDriver();
      inOrder.verify(proxy).newHar("selenide");
      verify(proxy).newHar("selenide");
    }
    finally {
      executor.shutdown();
    }
  }

  @Test
  void closeDoesNotLaunchTheBrowser() {
    SelenideExecutor executor = new SelenideExecutor(driver, true);
    try {
      executor.execute(List.of("close"));

      verify(driver, never()).getAndCheckWebDriver();
    }
    finally {
      executor.shutdown();
    }
  }
}
