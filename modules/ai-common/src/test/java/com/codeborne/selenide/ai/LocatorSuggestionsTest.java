package com.codeborne.selenide.ai;

import com.codeborne.selenide.SelenideElement;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class LocatorSuggestionsTest {
  private final SelenideElement element = mock();

  @Test
  void ranksTestIdFirstAndListsAllStrategies() {
    when(element.getTagName()).thenReturn("input");
    when(element.getAttribute("id")).thenReturn("email");
    when(element.getAttribute("data-testid")).thenReturn("mail");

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

    assertThat(LocatorSuggestions.suggest(element)).contains("1. [fragile] $(\"section\") (strategy: tag)");
  }
}
