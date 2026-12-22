package com.codeborne.selenide.ai;

import com.codeborne.selenide.SelenideDriver;
import org.jspecify.annotations.Nullable;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WindowType;

import java.util.List;
import java.util.Set;

/**
 * Browser tab operations shared by Selenide CLI and Selenide MCP.
 * Every method returns a human-readable message for an AI agent.
 */
public final class Tabs {
  private Tabs() {
  }

  public static String list(WebDriver driver) {
    String activeHandle = driver.getWindowHandle();
    StringBuilder out = new StringBuilder();
    int i = 0;
    try {
      for (String handle : driver.getWindowHandles()) {
        driver.switchTo().window(handle);
        out.append('[').append(i++).append("] handle=\"").append(handle).append('"')
          .append(" title=\"").append(driver.getTitle()).append('"')
          .append(" url=\"").append(driver.getCurrentUrl()).append('"');
        if (handle.equals(activeHandle)) {
          out.append(" (active)");
        }
        out.append('\n');
      }
    }
    finally {
      driver.switchTo().window(activeHandle);
    }
    return out.toString().trim();
  }

  public static String open(SelenideDriver driver, @Nullable String url) {
    driver.getWebDriver().switchTo().newWindow(WindowType.TAB);
    if (url != null && !url.isEmpty()) {
      driver.open(url);
    }
    return "Opened new tab" + (url != null ? " at " + url : "");
  }

  public static String select(WebDriver driver, @Nullable Number index, @Nullable String handle) {
    String target = resolveWindowHandle(driver, index, handle);
    driver.switchTo().window(target);
    return "Switched to tab: " + target;
  }

  public static String close(WebDriver driver, @Nullable Number index, @Nullable String handle) {
    String target = index == null && handle == null
      ? driver.getWindowHandle()
      : resolveWindowHandle(driver, index, handle);
    String active = driver.getWindowHandle();
    // Closing the last open window typically ends the WebDriver session, so getWindowHandles()
    // afterwards would throw; decide upfront instead of probing the driver after close().
    boolean closingLastTab = driver.getWindowHandles().size() == 1;
    driver.switchTo().window(target);
    driver.close();
    if (closingLastTab) {
      return "Closed last tab; no remaining tabs";
    }
    Set<String> remaining = driver.getWindowHandles();
    String next = remaining.contains(active) ? active : remaining.iterator().next();
    driver.switchTo().window(next);
    return "Closed tab: " + target;
  }

  /**
   * Resolves a browser tab's window handle from either a 0-based {@code index} or an explicit
   * {@code handle}. Exactly one of them must be non-null; both are validated here.
   */
  public static String resolveWindowHandle(WebDriver driver, @Nullable Number index, @Nullable String handle) {
    if (index == null && handle == null) {
      throw new IllegalArgumentException("Provide either 'index' or 'handle'");
    }
    if (index != null && handle != null) {
      throw new IllegalArgumentException("Provide only one of 'index' or 'handle'");
    }
    if (index == null) {
      return handle;
    }
    List<String> handles = List.copyOf(driver.getWindowHandles());
    int i = index.intValue();
    if (i < 0 || i >= handles.size()) {
      throw new IllegalArgumentException("Tab index " + i + " out of range (0.." + (handles.size() - 1) + ")");
    }
    return handles.get(i);
  }
}
