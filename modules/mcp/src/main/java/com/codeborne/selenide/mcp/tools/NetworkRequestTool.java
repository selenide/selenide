package com.codeborne.selenide.mcp.tools;

import com.codeborne.selenide.ai.NetworkLog;
import com.codeborne.selenide.mcp.BrowserSession;
import com.codeborne.selenide.proxy.SelenideProxyServer;
import io.modelcontextprotocol.spec.McpSchema;

import java.util.Map;

class NetworkRequestTool extends McpTool {
  NetworkRequestTool(BrowserSession session) {
    super(session, "browser_network_request",
      "Get full detail (headers, status, duration) for the most recent network "
        + "request whose URL contains 'urlPattern'. Requires --proxy-enabled.");
  }

  @Override
  String inputSchema() {
    return """
      {
        "type": "object",
        "properties": {
          "urlPattern": {"type": "string", "description": "Substring to match against the URL"}
        },
        "required": ["urlPattern"]
      }
      """;
  }

  @Override
  McpSchema.CallToolResult execute(Map<String, Object> args) {
    SelenideProxyServer proxy = NetworkTools.requireProxy(session);
    String pattern = (String) args.get("urlPattern");
    if (pattern == null || pattern.isEmpty()) {
      throw new IllegalArgumentException("'urlPattern' is required");
    }
    return success(NetworkLog.detail(NetworkLog.latestMatching(NetworkLog.entries(proxy.getProxy()), pattern)));
  }
}
