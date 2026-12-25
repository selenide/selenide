package com.codeborne.selenide.appium;

import static java.util.stream.Collectors.joining;
import static java.util.function.Function.identity;
import static java.util.stream.Collectors.toMap;
import static java.util.stream.Collectors.toSet;
import static org.assertj.core.api.Assertions.assertThat;

import com.codeborne.selenide.ClickOptions;
import com.codeborne.selenide.DragAndDropOptions;
import com.codeborne.selenide.ElementsCollection;
import com.codeborne.selenide.HighlightOptions;
import com.codeborne.selenide.HoverOptions;
import com.codeborne.selenide.ScrollIntoViewOptions;
import com.codeborne.selenide.ScrollOptions;
import com.codeborne.selenide.SelenideElement;
import com.codeborne.selenide.SetValueOptions;
import com.codeborne.selenide.TypeOptions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.lang.reflect.Method;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

class SelenideAppiumElementReturnTypesTest {

  static Stream<Arguments> chainableMethods() {
    return Stream.of(
      Arguments.of("setValue", new Class<?>[]{String.class}),
      Arguments.of("setValue", new Class<?>[]{SetValueOptions.class}),
      Arguments.of("val", new Class<?>[]{String.class}),
      Arguments.of("val", new Class<?>[]{SetValueOptions.class}),
      Arguments.of("type", new Class<?>[]{CharSequence.class}),
      Arguments.of("type", new Class<?>[]{TypeOptions.class}),
      Arguments.of("append", new Class<?>[]{String.class}),
      Arguments.of("paste", new Class<?>[]{}),
      Arguments.of("press", new Class<?>[]{CharSequence[].class}),
      Arguments.of("pressEnter", new Class<?>[]{}),
      Arguments.of("pressEscape", new Class<?>[]{}),
      Arguments.of("pressTab", new Class<?>[]{}),
      Arguments.of("unfocus", new Class<?>[]{}),
      Arguments.of("setSelected", new Class<?>[]{boolean.class}),
      Arguments.of("click", new Class<?>[]{ClickOptions.class}),
      Arguments.of("contextClick", new Class<?>[]{}),
      Arguments.of("doubleClick", new Class<?>[]{}),
      Arguments.of("doubleClick", new Class<?>[]{ClickOptions.class}),
      Arguments.of("hover", new Class<?>[]{}),
      Arguments.of("hover", new Class<?>[]{HoverOptions.class}),
      Arguments.of("dragAndDrop", new Class<?>[]{DragAndDropOptions.class}),
      Arguments.of("scroll", new Class<?>[]{ScrollOptions.class}),
      Arguments.of("scrollIntoView", new Class<?>[]{ScrollIntoViewOptions.class}),
      Arguments.of("scrollIntoCenter", new Class<?>[]{}),
      Arguments.of("highlight", new Class<?>[]{}),
      Arguments.of("highlight", new Class<?>[]{HighlightOptions.class}),
      Arguments.of("unhighlight", new Class<?>[]{})
    );
  }

  @ParameterizedTest(name = "{0} {1}")
  @MethodSource("chainableMethods")
  @DisplayName("chainable method returns SelenideAppiumElement, so calls can be chained with tap/swipe")
  void chainableMethodsReturnAppiumElement(String name, Class<?>[] parameterTypes) throws NoSuchMethodException {
    Method method = SelenideAppiumElement.class.getMethod(name, parameterTypes);

    assertThat(method.getReturnType()).isEqualTo(SelenideAppiumElement.class);
  }

  /**
   * Methods that clearly make no sense in native mobile apps (they rely on HTML/CSS/JavaScript/&lt;select&gt;),
   * so they are intentionally NOT overridden in {@link SelenideAppiumElement}.
   */
  private static final Set<String> NOT_SUPPORTED_IN_MOBILE = Set.of(
    "ancestor(String)",
    "ancestor(String, int)",
    "closest(String)",
    "scrollIntoView(boolean)",
    "scrollIntoView(String)",
    "selectRadio(String)",
    "getSelectedOption()",
    "getSelectedOptions()",
    "getOptions()",
    "options()"
  );

  /**
   * Generic methods: the return type is inferred by the caller (erasure is SelenideElement), nothing to override.
   */
  private static final Set<String> GENERIC_RETURN_TYPE = Set.of("execute(FluentCommand)");

  @Test
  void allSelenideAppiumElementMethods_return_SelenideAppiumElement() {
    List<String> wrongReturnTypes = Stream.of(SelenideAppiumElement.class.getMethods())
      .filter(method -> !method.isBridge())
      .collect(toMap(SelenideAppiumElementReturnTypesTest::signature, identity(), SelenideAppiumElementReturnTypesTest::mostSpecific))
      .values().stream()
      .filter(method -> method.getReturnType() == SelenideElement.class || method.getReturnType() == ElementsCollection.class)
      .map(SelenideAppiumElementReturnTypesTest::signature)
      .filter(signature -> !NOT_SUPPORTED_IN_MOBILE.contains(signature) && !GENERIC_RETURN_TYPE.contains(signature))
      .sorted()
      .toList();

    assertThat(wrongReturnTypes)
      .as("Methods returning SelenideElement/ElementsCollection instead of SelenideAppiumElement/SelenideAppiumCollection")
      .isEmpty();
  }

  @Test
  void notSupportedInMobileMethods_exist_in_SelenideElement() {
    Set<String> existing = Stream.of(SelenideElement.class.getMethods())
      .map(SelenideAppiumElementReturnTypesTest::signature)
      .collect(toSet());

    assertThat(existing).containsAll(NOT_SUPPORTED_IN_MOBILE);
  }

  private static Method mostSpecific(Method a, Method b) {
    return a.getReturnType().isAssignableFrom(b.getReturnType()) ? b : a;
  }

  private static String signature(Method method) {
    return method.getName() + Stream.of(method.getParameterTypes())
      .map(Class::getSimpleName)
      .collect(joining(", ", "(", ")"));
  }
}
