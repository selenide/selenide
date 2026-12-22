package com.codeborne.selenide.ai;

import com.codeborne.selenide.SelenideDriver;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.NoSuchSessionException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WindowType;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.withSettings;

class TabsTest {
  private final WebDriver driver = mock(withSettings().defaultAnswer(RETURNS_DEEP_STUBS));

  @Test
  void listsAllTabsAndMarksTheActiveOne() {
    when(driver.getWindowHandle()).thenReturn("h1");
    when(driver.getWindowHandles()).thenReturn(new LinkedHashSet<>(List.of("h1", "h2")));
    when(driver.getTitle()).thenReturn("Page One", "Page Two");
    when(driver.getCurrentUrl()).thenReturn("https://a.test", "https://b.test");

    assertThat(Tabs.list(driver))
      .contains("[0] handle=\"h1\" title=\"Page One\" url=\"https://a.test\" (active)")
      .contains("[1] handle=\"h2\" title=\"Page Two\" url=\"https://b.test\"")
      .doesNotContain("url=\"https://b.test\" (active)");
  }

  @Test
  void opensNewTabWithoutNavigating() {
    SelenideDriver selenide = mock();
    when(selenide.getWebDriver()).thenReturn(driver);

    assertThat(Tabs.open(selenide, null)).isEqualTo("Opened new tab");

    verify(driver.switchTo()).newWindow(WindowType.TAB);
    verify(selenide, never()).open("https://example.test");
  }

  @Test
  void opensNewTabAndNavigates() {
    SelenideDriver selenide = mock();
    when(selenide.getWebDriver()).thenReturn(driver);

    assertThat(Tabs.open(selenide, "https://example.test")).isEqualTo("Opened new tab at https://example.test");

    verify(selenide).open("https://example.test");
  }

  @Test
  void selectsByIndex() {
    when(driver.getWindowHandles()).thenReturn(new LinkedHashSet<>(List.of("h1", "h2")));

    assertThat(Tabs.select(driver, 1, null)).isEqualTo("Switched to tab: h2");

    verify(driver.switchTo()).window("h2");
  }

  @Test
  void rejectsOutOfRangeIndex() {
    when(driver.getWindowHandles()).thenReturn(new LinkedHashSet<>(List.of("h1", "h2")));

    assertThatThrownBy(() -> Tabs.select(driver, 5, null))
      .isInstanceOf(IllegalArgumentException.class)
      .hasMessageContaining("Tab index 5 out of range (0..1)");
  }

  @Test
  void rejectsNeitherIndexNorHandle() {
    assertThatThrownBy(() -> Tabs.select(driver, null, null))
      .isInstanceOf(IllegalArgumentException.class)
      .hasMessageContaining("Provide either 'index' or 'handle'");
  }

  @Test
  void rejectsBothIndexAndHandle() {
    assertThatThrownBy(() -> Tabs.select(driver, 0, "h1"))
      .isInstanceOf(IllegalArgumentException.class)
      .hasMessageContaining("Provide only one of 'index' or 'handle'");
  }

  @Test
  void closingTheOnlyTabDoesNotProbeHandlesAfterClose() {
    when(driver.getWindowHandle()).thenReturn("h1");
    when(driver.getWindowHandles()).thenReturn(Set.of("h1")).thenThrow(new NoSuchSessionException("ended"));

    assertThat(Tabs.close(driver, null, null)).isEqualTo("Closed last tab; no remaining tabs");

    verify(driver, times(1)).getWindowHandles();
    verify(driver).close();
  }

  @Test
  void closingTheActiveTabSwitchesToARemainingOne() {
    when(driver.getWindowHandle()).thenReturn("h1");
    when(driver.getWindowHandles()).thenReturn(new LinkedHashSet<>(List.of("h1", "h2"))).thenReturn(Set.of("h2"));

    assertThat(Tabs.close(driver, null, null)).isEqualTo("Closed tab: h1");

    verify(driver.switchTo()).window("h2");
  }
}
