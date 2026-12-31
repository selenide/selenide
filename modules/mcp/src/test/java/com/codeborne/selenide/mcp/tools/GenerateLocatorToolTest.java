package com.codeborne.selenide.mcp.tools;

import com.codeborne.selenide.SelenideConfig;
import com.codeborne.selenide.SelenideDriver;
import com.codeborne.selenide.mcp.BrowserSession;
import io.modelcontextprotocol.spec.McpSchema;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.By;
import org.openqa.selenium.NoSuchElementException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.WrapsDriver;

import java.util.List;
import java.util.Map;

import static com.codeborne.selenide.AssertionMode.SOFT;
import static com.codeborne.selenide.mcp.tools.McpToolTestSupport.text;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.withSettings;

class GenerateLocatorToolTest {
  private final WebDriver webDriver = mock();
  private final BrowserSession session = mock();
  private final GenerateLocatorTool tool = new GenerateLocatorTool(session);

  @BeforeEach
  void setUp() {
    SelenideConfig config = new SelenideConfig().assertionMode(SOFT)
      .timeout(20).pollingInterval(1).screenshots(false).savePageSource(false);
    when(session.getDriver()).thenReturn(new SelenideDriver(config, webDriver, null));
  }

  @Test
  void worksInSoftAssertionMode() {
    WebElement button = mock(withSettings().extraInterfaces(WrapsDriver.class));
    when(((WrapsDriver) button).getWrappedDriver()).thenReturn(webDriver);
    when(button.getTagName()).thenReturn("button");
    when(button.getAttribute("id")).thenReturn("save");
    when(button.getText()).thenReturn("Save");
    when(webDriver.findElement(By.cssSelector("#save"))).thenReturn(button);
    when(webDriver.findElements(By.cssSelector("#save"))).thenReturn(List.of(button));

    McpSchema.CallToolResult result = call("#save");

    assertThat(result.isError()).isFalse();
    assertThat(text(result)).startsWith("Recommended: $(\"#save\")");
  }

  @Test
  void formatsErrorForMissingElement() {
    when(webDriver.findElement(By.cssSelector("#nope"))).thenThrow(new NoSuchElementException("no such element"));

    McpSchema.CallToolResult result = call("#nope");

    assertThat(result.isError()).isTrue();
    assertThat(text(result))
      .startsWith("Error: Element not found {#nope}")
      .contains("Selector: #nope")
      .contains("Type: element_not_found");
  }

  private McpSchema.CallToolResult call(String selector) {
    return tool.spec().callHandler().apply(null, new McpSchema.CallToolRequest(tool.name(), Map.of("selector", selector)));
  }
}
