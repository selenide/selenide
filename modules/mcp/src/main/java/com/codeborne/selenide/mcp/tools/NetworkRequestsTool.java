package com.codeborne.selenide.mcp.tools;

import com.codeborne.selenide.ai.NetworkLog;
import com.codeborne.selenide.mcp.BrowserSession;
import com.codeborne.selenide.proxy.SelenideProxyServer;
import io.modelcontextprotocol.spec.McpSchema;

import java.util.Map;

class NetworkRequestsTool extends McpTool {
  NetworkRequestsTool(BrowserSession session) {
    super(session, "browser_network_requests",
      "List recently captured network requests. Requires --proxy-enabled at startup. "
        + "Optional 'urlPattern' filters by URL substring.");
  }

  @Override
  String inputSchema() {
    return """
      {
        "type": "object",
        "properties": {
          "urlPattern": {"type": "string", "description": "Substring to match against the URL"}
        }
      }
      """;
  }

  @Override
  McpSchema.CallToolResult execute(Map<String, Object> args) {
    SelenideProxyServer proxy = NetworkTools.requireProxy(session);
    return success(NetworkLog.list(NetworkLog.entries(proxy.getProxy()), (String) args.get("urlPattern"), false));
  }
}
