package com.codeborne.selenide.ai;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

public class LocatorGenerator {
  private static final String STABLE = "stable";
  private static final Pattern CSS_IDENTIFIER = Pattern.compile("(--|-?[A-Za-z_\\u0080-\\uFFFF])[A-Za-z0-9_\\u0080-\\uFFFF-]*");

  public record RankedLocator(String code, String strategy, String confidence) { }

  public List<RankedLocator> rank(Map<String, Object> element) {
    List<RankedLocator> locators = new ArrayList<>();
    String tag = (String) element.get("tag");

    String testId = (String) element.get("testId");
    if (testId != null) {
      String attr = (String) element.getOrDefault("testIdAttr", "data-test-id");
      locators.add(new RankedLocator(
        "$(byAttribute(\"" + attr + "\", \"" + escape(testId) + "\"))",
        "test-id", STABLE));
    }
    String id = (String) element.get("id");
    if (id != null) {
      String css = isCssIdentifier(id) ? "#" + id : "[id='" + cssString(id) + "']";
      locators.add(new RankedLocator("$(\"" + escape(css) + "\")", "id", STABLE));
    }
    String name = (String) element.get("name");
    if (name != null) {
      locators.add(new RankedLocator(
        "$(\"" + tag + escape("[name='" + cssString(name) + "']") + "\")",
        "name", STABLE));
    }
    @SuppressWarnings("unchecked")
    List<String> classes = ((List<String>) element.getOrDefault("classes", List.of())).stream()
      .filter(LocatorGenerator::isCssIdentifier).toList();
    if (!classes.isEmpty()) {
      locators.add(new RankedLocator(
        "$(\"" + tag + "." + String.join(".", classes) + "\")",
        "css", "medium"));
    }
    String text = (String) element.get("text");
    if (text != null && !text.isEmpty() && text.length() < 50) {
      locators.add(new RankedLocator(
        "$(byText(\"" + escape(text) + "\"))",
        "text", "fragile if i18n"));
    }
    if (locators.isEmpty()) {
      locators.add(new RankedLocator(
        "$(\"" + tag + "\")", "tag", "fragile"));
    }
    return locators;
  }

  public String recommended(List<RankedLocator> locators) {
    return locators.isEmpty() ? null : locators.get(0).code();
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
