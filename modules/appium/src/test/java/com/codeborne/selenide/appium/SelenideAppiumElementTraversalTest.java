package com.codeborne.selenide.appium;

import com.codeborne.selenide.Selenide;
import com.codeborne.selenide.WebDriverRunner;
import io.appium.java_client.android.AndroidDriver;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.remote.DesiredCapabilities;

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
}
