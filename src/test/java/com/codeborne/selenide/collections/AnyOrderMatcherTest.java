package com.codeborne.selenide.collections;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

final class AnyOrderMatcherTest {
  @Test
  void allTextsHavePair() {
    assertThat(unmatched(List.of("One", "Two", "One"), List.of("One", "One", "Two"))).isEqualTo(-1);
  }

  @Test
  void sameActualTextCannotBeUsedTwice() {
    assertThat(unmatched(List.of("One", "Two", "Three"), List.of("One", "One", "Two"))).isEqualTo(1);
  }

  @Test
  void missingText() {
    assertThat(unmatched(List.of("One", "Two", "Three"), List.of("One", "Two", "Four"))).isEqualTo(2);
  }

  @Test
  void reassignsPairs_ifExpectedTextMatchesSeveralActualTexts() {
    assertThat(unmatched(List.of("ab", "bc", "cd"), List.of("b", "c", "ab"))).isEqualTo(-1);
    assertThat(unmatched(List.of("ab", "bc", "cd"), List.of("b", "ab", "bc"))).isEqualTo(2);
  }

  private static int unmatched(List<String> actualTexts, List<String> expectedTexts) {
    return new AnyOrderMatcher(actualTexts, expectedTexts, String::contains).findUnmatched();
  }
}
