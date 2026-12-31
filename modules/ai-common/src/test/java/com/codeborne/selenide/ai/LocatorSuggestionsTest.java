package com.codeborne.selenide.ai;

import com.codeborne.selenide.AssertionMode;
import com.codeborne.selenide.SelenideConfig;
import com.codeborne.selenide.SelenideDriver;
import com.codeborne.selenide.SelenideElement;
import com.codeborne.selenide.ex.ElementNotFound;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.openqa.selenium.By;
import org.openqa.selenium.InvalidSelectorException;
import org.openqa.selenium.NoSuchElementException;
import org.openqa.selenium.StaleElementReferenceException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.WrapsDriver;

import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import static com.codeborne.selenide.Selectors.byAttribute;
import static com.codeborne.selenide.Selectors.byText;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.withSettings;

class LocatorSuggestionsTest {
  private final SelenideElement element = mock();
  private final WebDriver webDriver = mock();
  private final WebElement requested = mock(withSettings().extraInterfaces(WrapsDriver.class));
  private final WebElement other = mock();

  @BeforeEach
  void setUp() {
    when(element.getWrappedDriver()).thenReturn(webDriver);
    when(((WrapsDriver) requested).getWrappedDriver()).thenReturn(webDriver);
    when(element.getWrappedElement()).thenReturn(requested);
  }

  @Test
  void ranksTestIdFirstAndListsAllStrategies() {
    when(element.getTagName()).thenReturn("input");
    when(element.getAttribute("id")).thenReturn("email");
    when(element.getAttribute("data-testid")).thenReturn("mail");
    pageHas(byAttribute("data-testid", "mail"), requested);
    pageHas(By.cssSelector("#email"), requested);

    String result = LocatorSuggestions.suggest(element);

    assertThat(result)
      .startsWith("Recommended: $(byAttribute(\"data-testid\", \"mail\"))")
      .contains("Ranked locators:")
      .contains("1. [stable] $(byAttribute(\"data-testid\", \"mail\")) (strategy: test-id)")
      .contains("2. [stable] $(\"#email\") (strategy: id)");
  }

  @Test
  void fallsBackToTagWhenElementHasNoDistinguishingAttributes() {
    when(element.getTagName()).thenReturn("section");
    pageHas(By.cssSelector("section"), requested);

    assertThat(LocatorSuggestions.suggest(element)).contains("1. [fragile] $(\"section\") (strategy: tag)");
  }

  @Test
  void recommendsNextLocatorWhenTestIdIsNotUnique() {
    when(element.getTagName()).thenReturn("button");
    when(element.getAttribute("id")).thenReturn("edit-bob");
    when(element.getAttribute("data-testid")).thenReturn("edit");
    pageHas(byAttribute("data-testid", "edit"), other, requested);
    pageHas(By.cssSelector("#edit-bob"), requested);

    assertThat(LocatorSuggestions.suggest(element)).isEqualTo("""
      Recommended: $("#edit-bob")

      Ranked locators:
      1. [stable] $("#edit-bob") (strategy: id)
      2. [ambiguous: matches 2 elements] $(byAttribute("data-testid", "edit")) (strategy: test-id)
      """);
  }

  @Test
  void recommendsNothingWhenNoLocatorFindsExactlyThisElement() {
    when(element.getTagName()).thenReturn("button");
    when(element.getAttribute("name")).thenReturn("edit");
    when(element.getAttribute("class")).thenReturn("btn");
    when(element.getText()).thenReturn("Edit");
    pageHas(By.cssSelector("button[name='edit']"), requested, other);
    pageHas(By.cssSelector("button.btn"));
    pageHas(byText("Edit"), other);

    assertThat(LocatorSuggestions.suggest(element)).isEqualTo("""
      Recommended: none (no locator below finds exactly this element)

      Ranked locators:
      1. [ambiguous: matches 2 elements] $("button[name='edit']") (strategy: name)
      2. [matches no elements] $("button.btn") (strategy: css)
      3. [matches another element] $(byText("Edit")) (strategy: text)
      """);
  }

  @Test
  void invalidSelectorIsNotRecommended() {
    when(element.getTagName()).thenReturn("my:tag");
    when(element.getText()).thenReturn("Hello");
    when(element.getAttribute("class")).thenReturn("btn");
    when(webDriver.findElements(By.cssSelector("my:tag.btn"))).thenThrow(new InvalidSelectorException("invalid selector"));
    pageHas(byText("Hello"), requested);

    assertThat(LocatorSuggestions.suggest(element))
      .startsWith("Recommended: $(byText(\"Hello\"))")
      .contains("2. [matches no elements] $(\"my:tag.btn\") (strategy: css)");
  }

  @Test
  void marksLocatorThatFindsPartInsideRequestedElement() {
    when(element.getTagName()).thenReturn("button");
    when(element.getText()).thenReturn("Save");
    pageHas(byText("Save"), other);
    when(requested.findElements(byText("Save"))).thenReturn(List.of(other));

    assertThat(LocatorSuggestions.suggest(element)).isEqualTo("""
      Recommended: none (no locator below finds exactly this element)

      Ranked locators:
      1. [matches a part inside this element] $(byText("Save")) (strategy: text)
      """);
  }

  @Test
  void repeatsCheckIfPageWasRedrawnInTheMiddle() {
    WebElement redrawn = mock();
    when(element.getTagName()).thenReturn("button");
    when(element.getAttribute("id")).thenReturn("save");
    when(element.getWrappedElement()).thenReturn(requested, redrawn);
    when(requested.findElements(By.cssSelector("#save"))).thenThrow(new StaleElementReferenceException("redrawn"));
    pageHas(By.cssSelector("#save"), redrawn);

    assertThat(LocatorSuggestions.suggest(element))
      .startsWith("Recommended: $(\"#save\")")
      .contains("1. [stable] $(\"#save\") (strategy: id)");
  }

  @ParameterizedTest
  @EnumSource(AssertionMode.class)
  void waitsForElementThatDisappearsBeforeEveryLookup(AssertionMode assertionMode) {
    By selector = By.cssSelector("#save");
    AtomicInteger lookups = new AtomicInteger();
    when(webDriver.findElement(selector)).thenAnswer(invocation -> {
      if (lookups.incrementAndGet() % 2 != 0) throw new NoSuchElementException("page is being redrawn");
      return requested;
    });
    when(requested.getTagName()).thenReturn("button");
    when(requested.getAttribute("id")).thenReturn("save");
    when(requested.getText()).thenReturn("Save");
    pageHas(selector, requested);

    assertThat(LocatorSuggestions.suggest(realElement(selector, assertionMode, 10_000))).startsWith("Recommended: $(\"#save\")");
  }

  @ParameterizedTest
  @EnumSource(AssertionMode.class)
  void failsIfElementDoesNotComeBack(AssertionMode assertionMode) {
    By selector = By.cssSelector("#save");
    AtomicBoolean removed = new AtomicBoolean();
    when(webDriver.findElement(selector)).thenAnswer(invocation -> {
      if (removed.get()) throw new NoSuchElementException("no such element");
      return requested;
    });
    when(requested.getTagName()).thenReturn("button");
    when(requested.getAttribute("id")).thenReturn("save");
    when(requested.getText()).thenAnswer(invocation -> {
      removed.set(true); // the last thing that is read before the locators are checked
      return "Save";
    });

    assertThatThrownBy(() -> LocatorSuggestions.suggest(realElement(selector, assertionMode, 200)))
      .isInstanceOf(ElementNotFound.class)
      .hasMessageStartingWith("Element not found {#save}");
  }

  @Test
  void recommendsTagWhenNoOtherLocatorIsExact() {
    when(element.getTagName()).thenReturn("a");
    when(element.getText()).thenReturn("Sign in");
    pageHas(byText("Sign in"), other);
    when(requested.findElements(byText("Sign in"))).thenReturn(List.of(other));
    pageHas(By.cssSelector("a"), requested);

    assertThat(LocatorSuggestions.suggest(element)).isEqualTo("""
      Recommended: $("a")

      Ranked locators:
      1. [fragile] $("a") (strategy: tag)
      2. [matches a part inside this element] $(byText("Sign in")) (strategy: text)
      """);
  }

  private SelenideElement realElement(By selector, AssertionMode assertionMode, long timeoutMs) {
    SelenideConfig config = new SelenideConfig().assertionMode(assertionMode)
      .timeout(timeoutMs).pollingInterval(1).screenshots(false).savePageSource(false);
    return new SelenideDriver(config, webDriver, null).$(selector);
  }

  private void pageHas(By locator, WebElement... elements) {
    when(webDriver.findElements(locator)).thenReturn(List.of(elements));
  }
}
