package com.codeborne.selenide.mcp.tools;

import com.codeborne.selenide.ai.ConsoleLogs;
import com.codeborne.selenide.mcp.BrowserSession;
import io.modelcontextprotocol.spec.McpSchema;

import java.util.Map;

class ConsoleLogsTool extends McpTool {
  ConsoleLogsTool(BrowserSession session) {
    super(session, "browser_console_logs",
      "Retrieve browser console log entries (Chromium-based browsers only)");
  }

  @Override
  String inputSchema() {
    return """
      {
        "type": "object",
        "properties": {
          "level": {
            "type": "string",
            "enum": ["ALL", "SEVERE", "WARNING", "INFO"],
            "description": "Minimum log level to return (default ALL)"
          }
        }
      }
      """;
  }

  @Override
  McpSchema.CallToolResult execute(Map<String, Object> args) {
    return success(ConsoleLogs.read(session.getDriver().getWebDriver(), (String) args.getOrDefault("level", "ALL")));
  }

  @Override
  protected String errorContext(Map<String, Object> args) {
    return "(console logs)";
  }
}
