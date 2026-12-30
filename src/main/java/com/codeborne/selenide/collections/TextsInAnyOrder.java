package com.codeborne.selenide.collections;

import com.codeborne.selenide.CheckResult;
import com.codeborne.selenide.Driver;
import com.codeborne.selenide.impl.ElementCommunicator;
import org.openqa.selenium.WebElement;

import java.util.List;

import static com.codeborne.selenide.CheckResult.rejected;
import static com.codeborne.selenide.impl.Plugins.inject;

public class TextsInAnyOrder extends ExactTexts {
  private static final ElementCommunicator communicator = inject(ElementCommunicator.class);

  public TextsInAnyOrder(String... expectedTexts) {
    super(expectedTexts);
  }

  public TextsInAnyOrder(List<String> expectedTexts) {
    super(expectedTexts);
  }

  @Override
  public CheckResult check(Driver driver, List<WebElement> elements) {
    List<String> actualTexts = communicator.texts(driver, elements);
    int expectedTextsSize = expectedTexts.size();
    int actualTextsSize = actualTexts.size();
    if (actualTextsSize != expectedTextsSize) {
      String message = String.format("List size mismatch (expected: %s, actual: %s)", expectedTextsSize, actualTextsSize);
      return rejected(message, actualTexts);
    }

    int unmatched = new AnyOrderMatcher(actualTexts, expectedTexts,
      (actual, expected) -> matches(driver.config().textCheck(), actual, expected)).findUnmatched();
    if (unmatched >= 0) {
      String message = String.format("Text #%s not found: \"%s\"", unmatched, expectedTexts.get(unmatched));
      return rejected(message, actualTexts);
    }
    return CheckResult.accepted();
  }

  @Override
  public String toString() {
    return "TextsInAnyOrder " + expectedTexts;
  }
}
