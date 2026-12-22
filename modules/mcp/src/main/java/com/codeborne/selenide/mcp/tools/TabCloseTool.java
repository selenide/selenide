package com.codeborne.selenide.mcp.tools;

import com.codeborne.selenide.ai.Tabs;
import com.codeborne.selenide.mcp.BrowserSession;
import io.modelcontextprotocol.spec.McpSchema;

import java.util.Map;

class TabCloseTool extends McpTool {
  TabCloseTool(BrowserSession session) {
    super(session, "browser_tab_close",
      "Close a browser tab. With no args, closes the current tab");
  }

  @Override
  String inputSchema() {
    return """
      {
        "type": "object",
        "properties": {
          "index":  {"type": "integer", "description": "0-based tab index"},
          "handle": {"type": "string",  "description": "Window handle string"}
        }
      }
      """;
  }

  @Override
  McpSchema.CallToolResult execute(Map<String, Object> args) {
    return success(Tabs.close(session.getDriver().getWebDriver(), (Number) args.get("index"), (String) args.get("handle")));
  }
}
