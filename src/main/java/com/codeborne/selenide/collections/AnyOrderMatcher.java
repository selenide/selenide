package com.codeborne.selenide.collections;

import java.util.Arrays;
import java.util.List;
import java.util.function.BiPredicate;

/**
 * Pairs every expected text with its own actual text, so that one actual text cannot satisfy two expected texts.
 */
class AnyOrderMatcher {
  private static final int NONE = -1;

  private final List<String> actualTexts;
  private final List<String> expectedTexts;
  private final BiPredicate<String, String> matches;
  private final int[] expectedIndexByActual;

  AnyOrderMatcher(List<String> actualTexts, List<String> expectedTexts, BiPredicate<String, String> matches) {
    this.actualTexts = actualTexts;
    this.expectedTexts = expectedTexts;
    this.matches = matches;
    this.expectedIndexByActual = new int[actualTexts.size()];
    Arrays.fill(expectedIndexByActual, NONE);
  }

  /**
   * @return index of the first expected text left without a pair, or -1 if all expected texts have a pair
   */
  int findUnmatched() {
    for (int i = 0; i < expectedTexts.size(); i++) {
      if (!findPair(i, new boolean[actualTexts.size()])) {
        return i;
      }
    }
    return NONE;
  }

  /**
   * If a suitable actual text is already taken, tries to find another pair for the expected text that took it.
   * It's needed for substrings: "o" matches both "One" and "Two", but "One" matches only "One".
   */
  private boolean findPair(int expectedIndex, boolean[] visited) {
    return takeFreeText(expectedIndex) || takeOccupiedText(expectedIndex, visited);
  }

  private boolean takeFreeText(int expectedIndex) {
    for (int i = 0; i < actualTexts.size(); i++) {
      if (expectedIndexByActual[i] == NONE && matches(i, expectedIndex)) {
        expectedIndexByActual[i] = expectedIndex;
        return true;
      }
    }
    return false;
  }

  private boolean takeOccupiedText(int expectedIndex, boolean[] visited) {
    for (int i = 0; i < actualTexts.size(); i++) {
      if (!visited[i] && matches(i, expectedIndex)) {
        visited[i] = true;
        if (findPair(expectedIndexByActual[i], visited)) {
          expectedIndexByActual[i] = expectedIndex;
          return true;
        }
      }
    }
    return false;
  }

  private boolean matches(int actualIndex, int expectedIndex) {
    return matches.test(actualTexts.get(actualIndex), expectedTexts.get(expectedIndex));
  }
}
