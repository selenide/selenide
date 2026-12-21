package com.codeborne.selenide.mcp.tools;

import com.codeborne.selenide.ai.LocatorSuggestions;
import com.codeborne.selenide.mcp.BrowserSession;
import io.modelcontextprotocol.spec.McpSchema;

import java.util.Map;

class GenerateLocatorTool extends McpTool {
  GenerateLocatorTool(BrowserSession session) {
    super(session, "browser_generate_locator",
      "Generate ranked Selenide locators for an element");
  }

  @Override
  String inputSchema() {
    return """
      {
        "type": "object",
        "properties": {
          "selector": {
            "type": "string",
            "description": "Selector to identify the element"
          }
        },
        "required": ["selector"]
      }
      """;
  }

  @Override
  McpSchema.CallToolResult execute(Map<String, Object> args) {
    String selector = (String) args.get("selector");
    return success(LocatorSuggestions.suggest(session.getDriver().$(resolve(selector))));
  }
}
