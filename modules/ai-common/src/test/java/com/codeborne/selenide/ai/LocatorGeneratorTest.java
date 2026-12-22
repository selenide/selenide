package com.codeborne.selenide.ai;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class LocatorGeneratorTest {
  private final LocatorGenerator generator = new LocatorGenerator();

  @Test
  void ranksIdHighest() {
    Map<String, Object> element = Map.of(
      "tag", "button", "id", "submit-btn", "text", "Submit",
      "classes", List.of("btn", "primary")
    );
    List<LocatorGenerator.RankedLocator> locators = generator.rank(element);
    assertThat(locators.get(0).code()).contains("#submit-btn");
    assertThat(locators.get(0).confidence()).isEqualTo("stable");
  }

  @Test
  void ranksTestIdHighest_defaultAttribute() {
    Map<String, Object> element = Map.of(
      "tag", "button", "text", "Submit", "testId", "submit"
    );
    List<LocatorGenerator.RankedLocator> locators = generator.rank(element);
    assertThat(locators.get(0).code()).contains("data-test-id");
    assertThat(locators.get(0).confidence()).isEqualTo("stable");
  }

  @Test
  void ranksTestIdHighest_dataTestid() {
    Map<String, Object> element = Map.of(
      "tag", "button", "text", "Submit",
      "testId", "submit", "testIdAttr", "data-testid"
    );
    List<LocatorGenerator.RankedLocator> locators = generator.rank(element);
    assertThat(locators.get(0).code()).contains("data-testid");
    assertThat(locators.get(0).confidence()).isEqualTo("stable");
  }

  @Test
  void includesTextLocator() {
    Map<String, Object> element = Map.of("tag", "button", "text", "Submit");
    List<LocatorGenerator.RankedLocator> locators = generator.rank(element);
    assertThat(locators).anyMatch(l -> l.code().contains("byText"));
  }

  @Test
  void usesAttributeSelectorWhenIdHasCssMetacharacters() {
    Map<String, Object> element = Map.of("tag", "div", "id", "a.b");

    assertThat(generator.rank(element).get(0).code()).isEqualTo("$(\"[id='a.b']\")");
  }

  @Test
  void escapesQuotesInNameForCssAndJava() {
    Map<String, Object> element = Map.of("tag", "input", "name", "it's");

    assertThat(generator.rank(element).get(0).code()).isEqualTo("$(\"input[name='it\\\\'s']\")");
  }

  @Test
  void skipsClassesThatAreNotPlainCssIdentifiers() {
    Map<String, Object> element = Map.of("tag", "div", "classes", List.of("btn", "w-1/2"));

    assertThat(generator.rank(element)).extracting(LocatorGenerator.RankedLocator::code)
      .contains("$(\"div.btn\")")
      .noneMatch(code -> code.contains("w-1/2"));
  }

  @Test
  void keepsClassesThatAreValidCssIdentifiers() {
    Map<String, Object> element = Map.of("tag", "div", "classes", List.of("--active", "résumé", "_x-1"));

    assertThat(generator.rank(element).get(0).code()).isEqualTo("$(\"div.--active.résumé._x-1\")");
  }

  @Test
  void escapesLineBreaksInIdForCssAndJava() {
    Map<String, Object> element = Map.of("tag", "div", "id", "a\nb");

    assertThat(generator.rank(element).get(0).code()).isEqualTo("$(\"[id='a\\\\A b']\")");
  }

  @Test
  void escapesLineBreaksInNameForCssAndJava() {
    Map<String, Object> element = Map.of("tag", "input", "name", "x\ry");

    assertThat(generator.rank(element).get(0).code()).isEqualTo("$(\"input[name='x\\\\D y']\")");
  }

  @Test
  void escapesLineBreaksInTextAndTestIdForJava() {
    Map<String, Object> element = Map.of("tag", "p", "text", "line1\nline2", "testId", "t\r1");

    assertThat(generator.rank(element)).extracting(LocatorGenerator.RankedLocator::code)
      .contains("$(byText(\"line1\\nline2\"))", "$(byAttribute(\"data-test-id\", \"t\\r1\"))");
  }

  @Test
  void escapesFormFeedInIdAndNameForCss() {
    assertThat(generator.rank(Map.of("tag", "div", "id", "a\fb")).get(0).code()).isEqualTo("$(\"[id='a\\\\C b']\")");
    assertThat(generator.rank(Map.of("tag", "input", "name", "x\fy")).get(0).code()).isEqualTo("$(\"input[name='x\\\\C y']\")");
  }

  @Test
  void escapesFormFeedInTextForJava() {
    assertThat(generator.rank(Map.of("tag", "p", "text", "a\fb")).get(0).code()).isEqualTo("$(byText(\"a\\fb\"))");
  }
}
