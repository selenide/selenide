package com.codeborne.selenide.ai;

import com.codeborne.selenide.SelenideDriver;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class PageSnapshotTest {
  private final SelenideDriver driver = mock();

  @Test
  void runsBundledSnapshotScriptWithGivenOptions() {
    when(driver.executeJavaScript(contains("function snapshot"), eq("#main"), eq("full"), eq(false), eq(3)))
      .thenReturn("<snapshot>");

    String result = new PageSnapshot().build(driver, "#main", "full", false, 3);

    assertThat(result).isEqualTo("<snapshot>");
    verify(driver).executeJavaScript(contains("return snapshot(arguments[0]"), eq("#main"), eq("full"), eq(false), eq(3));
  }
}
