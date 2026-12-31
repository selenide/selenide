package com.codeborne.selenide.ai;

import com.codeborne.selenide.SelenideElement;
import com.codeborne.selenide.ai.LocatorGenerator.RankedLocator;
import org.openqa.selenium.By;
import org.openqa.selenium.InvalidSelectorException;
import org.openqa.selenium.StaleElementReferenceException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static com.codeborne.selenide.Condition.exist;
import static java.util.Comparator.comparing;

/**
 * Ranked Selenide locator suggestions for an element, shared by Selenide CLI and Selenide MCP.
 * Every locator is tried on the current page: only a locator that finds exactly the given element can be recommended.
 */
public final class LocatorSuggestions {
  private static final LocatorGenerator LOCATOR_GENERATOR = new LocatorGenerator();
  private static final int MAX_ATTEMPTS = 3;
  private static final String NO_RECOMMENDATION = "none (no locator below finds exactly this element)";

  private LocatorSuggestions() {
  }

  public static String suggest(SelenideElement element) {
    List<RankedLocator> locators = LOCATOR_GENERATOR.rank(extractElementInfo(element));
    List<Suggestion> suggestions = locators.stream()
      .map(locator -> check(locator, element))
      .sorted(comparing(Suggestion::exact).reversed())
      .toList();
    return formatSuggestions(suggestions);
  }

  /**
   * The page may be redrawn between finding the given element and trying the locator.
   * Then the two results cannot be compared, and the check is repeated.
   */
  private static Suggestion check(RankedLocator locator, SelenideElement element) {
    WebElement target = waitForElement(element);
    Suggestion suggestion = check(locator, findElements(element.getWrappedDriver(), locator.by()), target);

    for (int attempt = 1; attempt < MAX_ATTEMPTS && !suggestion.exact(); attempt++) {
      WebElement current = waitForElement(element);
      if (current.equals(target)) {
        break;
      }
      target = current;
      suggestion = check(locator, findElements(element.getWrappedDriver(), locator.by()), target);
    }
    return suggestion;
  }

  /**
   * {@link SelenideElement#toWebElement()} does not wait, but the element may be missing for a moment during a redraw.
   */
  private static WebElement waitForElement(SelenideElement element) {
    element.should(exist);
    return element.toWebElement();
  }

  private static Suggestion check(RankedLocator locator, List<WebElement> found, WebElement target) {
    if (found.isEmpty()) {
      return new Suggestion(locator, false, "matches no elements");
    }
    if (found.size() > 1) {
      return new Suggestion(locator, false, "ambiguous: matches " + found.size() + " elements");
    }
    if (found.get(0).equals(target)) {
      return new Suggestion(locator, true, locator.confidence());
    }
    return new Suggestion(locator, false,
      isInside(target, locator.by(), found.get(0)) ? "matches a part inside this element" : "matches another element");
  }

  private static boolean isInside(WebElement target, By by, WebElement found) {
    try {
      return target.findElements(by).contains(found);
    }
    catch (StaleElementReferenceException ignore) {
      return false;
    }
  }

  private static List<WebElement> findElements(WebDriver webDriver, By by) {
    try {
      return webDriver.findElements(by);
    }
    catch (InvalidSelectorException ignore) {
      return List.of();
    }
  }

  private static Map<String, Object> extractElementInfo(SelenideElement el) {
    String classAttr = el.getAttribute("class");
    List<String> classes = (classAttr != null && !classAttr.isBlank())
      ? Arrays.asList(classAttr.trim().split("\\s+"))
      : List.of();

    Map<String, Object> info = new HashMap<>();
    info.put("tag", el.getTagName());
    putIfNotBlank(info, "id", el.getAttribute("id"));
    putIfNotBlank(info, "name", el.getAttribute("name"));
    String testId = el.getAttribute("data-test-id");
    String testIdAttr = "data-test-id";
    if (testId == null || testId.isBlank()) {
      testId = el.getAttribute("data-testid");
      testIdAttr = "data-testid";
    }
    if (testId != null && !testId.isBlank()) {
      info.put("testId", testId);
      info.put("testIdAttr", testIdAttr);
    }
    putIfNotBlank(info, "text", el.getText());
    if (!classes.isEmpty()) info.put("classes", classes);
    return info;
  }

  private static void putIfNotBlank(Map<String, Object> map,
                             String key, String value) {
    if (value != null && !value.isBlank()) {
      map.put(key, value);
    }
  }

  private static String formatSuggestions(List<Suggestion> suggestions) {
    Suggestion best = suggestions.get(0);

    StringBuilder sb = new StringBuilder();
    sb.append("Recommended: ").append(best.exact() ? best.locator().code() : NO_RECOMMENDATION).append("\n\n");
    sb.append("Ranked locators:\n");
    for (int i = 0; i < suggestions.size(); i++) {
      Suggestion suggestion = suggestions.get(i);
      sb.append(i + 1).append(". [").append(suggestion.label()).append("] ")
        .append(suggestion.locator().code())
        .append(" (strategy: ").append(suggestion.locator().strategy()).append(")\n");
    }
    return sb.toString();
  }

  private record Suggestion(RankedLocator locator, boolean exact, String label) { }
}
