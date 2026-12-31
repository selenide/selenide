package com.codeborne.selenide.ai;

import org.openqa.selenium.By;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

import static com.codeborne.selenide.Selectors.byAttribute;
import static com.codeborne.selenide.Selectors.byText;

public class LocatorGenerator {
  private static final String STABLE = "stable";
  private static final Pattern CSS_IDENTIFIER = Pattern.compile("(--|-?[A-Za-z_\\u0080-\\uFFFF])[A-Za-z0-9_\\u0080-\\uFFFF-]*");

  public record RankedLocator(By by, String code, String strategy, String confidence) { }

  public List<RankedLocator> rank(Map<String, Object> element) {
    List<RankedLocator> locators = new ArrayList<>();
    String tag = (String) element.get("tag");

    String testId = (String) element.get("testId");
    if (testId != null) {
      String attr = (String) element.getOrDefault("testIdAttr", "data-test-id");
      locators.add(new RankedLocator(
        byAttribute(attr, testId),
        "$(byAttribute(\"" + attr + "\", \"" + escape(testId) + "\"))",
        "test-id", STABLE));
    }
    String id = (String) element.get("id");
    if (id != null) {
      String css = isCssIdentifier(id) ? "#" + id : "[id='" + cssString(id) + "']";
      locators.add(cssLocator(css, "id", STABLE));
    }
    String name = (String) element.get("name");
    if (name != null) {
      locators.add(cssLocator(tag + "[name='" + cssString(name) + "']", "name", STABLE));
    }
    @SuppressWarnings("unchecked")
    List<String> classes = ((List<String>) element.getOrDefault("classes", List.of())).stream()
      .filter(LocatorGenerator::isCssIdentifier).toList();
    if (!classes.isEmpty()) {
      locators.add(cssLocator(tag + "." + String.join(".", classes), "css", "medium"));
    }
    String text = (String) element.get("text");
    if (text != null && !text.isEmpty() && text.length() < 50) {
      locators.add(new RankedLocator(
        byText(text),
        "$(byText(\"" + escape(text) + "\"))",
        "text", "fragile if i18n"));
    }
    if (locators.isEmpty()) {
      locators.add(byTag(element));
    }
    return locators;
  }

  RankedLocator byTag(Map<String, Object> element) {
    return cssLocator((String) element.get("tag"), "tag", "fragile");
  }

  private static RankedLocator cssLocator(String css, String strategy, String confidence) {
    return new RankedLocator(By.cssSelector(css), "$(\"" + escape(css) + "\")", strategy, confidence);
  }

  private static boolean isCssIdentifier(String value) {
    return CSS_IDENTIFIER.matcher(value).matches();
  }

  /** Escapes a value for use inside a single-quoted CSS string. */
  private static String cssString(String value) {
    return value.replace("\\", "\\\\").replace("'", "\\'").replace("\n", "\\A ").replace("\r", "\\D ")
      .replace("\f", "\\C ");
  }

  private static String escape(String value) {
    return value.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n").replace("\r", "\\r").replace("\f", "\\f");
  }
}
