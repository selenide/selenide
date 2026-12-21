package com.codeborne.selenide.mcp.tools;

import com.codeborne.selenide.ai.Tabs;
import com.codeborne.selenide.mcp.BrowserSession;
import io.modelcontextprotocol.spec.McpSchema;

import java.util.Map;

class TabNewTool extends McpTool {
  TabNewTool(BrowserSession session) {
    super(session, "browser_tab_new",
      "Open a new browser tab; optionally navigate to a URL");
  }

  @Override
  String inputSchema() {
    return """
      {
        "type": "object",
        "properties": {
          "url": {"type": "string", "description": "Optional URL to open in the new tab"}
        }
      }
      """;
  }

  @Override
  McpSchema.CallToolResult execute(Map<String, Object> args) {
    return success(Tabs.open(session.getDriver(), (String) args.get("url")));
  }
}
