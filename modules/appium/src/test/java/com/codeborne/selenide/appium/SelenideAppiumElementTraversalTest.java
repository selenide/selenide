package com.codeborne.selenide.appium;

import com.codeborne.selenide.Selenide;
import com.codeborne.selenide.WebDriverRunner;
import com.codeborne.selenide.impl.ElementFinder;
import com.codeborne.selenide.impl.LazyWebElementSnapshot;
import io.appium.java_client.android.AndroidDriver;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.By;
import org.openqa.selenium.StaleElementReferenceException;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.remote.DesiredCapabilities;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class SelenideAppiumElementTraversalTest {
  private final AndroidDriver driver = mock();
  private final WebElement webElement = mock();

  @BeforeEach
  void setUp() {
    when(driver.getCapabilities()).thenReturn(new DesiredCapabilities());
    when(driver.findElement(By.id("item"))).thenReturn(webElement);
    WebDriverRunner.setWebDriver(driver);
  }

  @AfterEach
  void tearDown() {
    Selenide.closeWebDriver();
  }

  @Test
  void parent_returnsAppiumElement() {
    SelenideAppiumElement parent = SelenideAppium.$(By.id("item")).parent();
    assertThat(parent).isInstanceOf(SelenideAppiumElement.class);
  }

  @Test
  void sibling_returnsAppiumElement() {
    SelenideAppiumElement sibling = SelenideAppium.$(By.id("item")).sibling(1);
    assertThat(sibling).isInstanceOf(SelenideAppiumElement.class);
  }

  @Test
  void preceding_returnsAppiumElement() {
    SelenideAppiumElement preceding = SelenideAppium.$(By.id("item")).preceding(1);
    assertThat(preceding).isInstanceOf(SelenideAppiumElement.class);
  }

  @Test
  void lastChild_returnsAppiumElement() {
    SelenideAppiumElement lastChild = SelenideAppium.$(By.id("item")).lastChild();
    assertThat(lastChild).isInstanceOf(SelenideAppiumElement.class);
  }

  @Test
  void cached_returnsAppiumElement() {
    SelenideAppiumElement cached = SelenideAppium.$(By.id("item")).cached();
    assertThat(cached).isInstanceOf(SelenideAppiumElement.class);
  }

  @Test
  void traversalWorksOnElementsOfCollection() {
    SelenideAppiumElement first = SelenideAppium.$$(By.id("item")).first();
    assertThat(first.parent()).isInstanceOf(SelenideAppiumElement.class);
  }

  @Test
  void traversalFromCachedPageObjectField_resolvesAgainstCurrentElement() {
    WebElement oldElement = mock();
    WebElement newElement = mock();
    WebElement newParent = mock();
    when(driver.findElement(By.id("cached"))).thenReturn(oldElement, newElement);
    when(newElement.findElement(By.xpath(".."))).thenReturn(newParent);
    when(oldElement.findElement(By.xpath(".."))).thenThrow(new StaleElementReferenceException("stale"));

    SelenideAppiumElement cachedField = LazyWebElementSnapshot.wrap(SelenideAppiumElement.class,
      new ElementFinder(WebDriverRunner.driver(), null, By.id("cached"), 0, null));
    cachedField.getWrappedElement();

    assertThat(cachedField.parent().getWrappedElement()).isSameAs(newParent);
  }

  @Test
  void collectionFromCachedPageObjectField_resolvesAgainstCurrentElement() {
    WebElement oldElement = mock();
    WebElement newElement = mock();
    WebElement child = mock();
    when(driver.findElement(By.id("cached"))).thenReturn(oldElement, newElement);
    when(newElement.findElements(By.className("child"))).thenReturn(List.of(child));
    when(oldElement.findElements(By.className("child"))).thenThrow(new StaleElementReferenceException("stale"));

    SelenideAppiumElement cachedField = LazyWebElementSnapshot.wrap(SelenideAppiumElement.class,
      new ElementFinder(WebDriverRunner.driver(), null, By.id("cached"), 0, null));
    cachedField.getWrappedElement();

    assertThat(cachedField.$$(By.className("child")).asFixedIterable()).hasSize(1);
  }
}
