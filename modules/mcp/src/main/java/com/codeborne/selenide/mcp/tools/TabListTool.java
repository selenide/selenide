package com.codeborne.selenide.mcp.tools;

import com.codeborne.selenide.ai.Tabs;
import com.codeborne.selenide.mcp.BrowserSession;
import io.modelcontextprotocol.spec.McpSchema;

import java.util.Map;

class TabListTool extends McpTool {
  TabListTool(BrowserSession session) {
    super(session, "browser_tab_list",
      "List all open browser tabs with index, handle, title and url");
  }

  @Override
  String inputSchema() {
    return EMPTY_SCHEMA;
  }

  @Override
  McpSchema.CallToolResult execute(Map<String, Object> args) {
    return success(Tabs.list(session.getDriver().getWebDriver()));
  }
}
