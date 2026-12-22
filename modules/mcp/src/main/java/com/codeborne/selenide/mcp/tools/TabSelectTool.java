package com.codeborne.selenide.mcp.tools;

import com.codeborne.selenide.ai.Tabs;
import com.codeborne.selenide.mcp.BrowserSession;
import io.modelcontextprotocol.spec.McpSchema;

import java.util.Map;

class TabSelectTool extends McpTool {
  TabSelectTool(BrowserSession session) {
    super(session, "browser_tab_select",
      "Switch to a tab by 0-based index or by window handle");
  }

  @Override
  String inputSchema() {
    return """
      {
        "type": "object",
        "properties": {
          "index":  {"type": "integer", "description": "0-based tab index"},
          "handle": {"type": "string",  "description": "Window handle string"}
        },
        "minProperties": 1
      }
      """;
  }

  @Override
  McpSchema.CallToolResult execute(Map<String, Object> args) {
    return success(Tabs.select(session.getDriver().getWebDriver(), (Number) args.get("index"), (String) args.get("handle")));
  }
}
