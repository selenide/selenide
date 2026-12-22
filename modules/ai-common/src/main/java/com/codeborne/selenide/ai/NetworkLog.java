package com.codeborne.selenide.ai;

import com.browserup.bup.BrowserUpProxy;
import com.browserup.bup.proxy.CaptureType;
import com.codeborne.selenide.SelenideDriver;
import com.codeborne.selenide.proxy.SelenideProxyServer;
import de.sstoehr.harreader.model.Har;
import de.sstoehr.harreader.model.HarEntry;
import de.sstoehr.harreader.model.HarHeader;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Network requests captured by the Selenide proxy, shared by Selenide CLI and Selenide MCP.
 */
public final class NetworkLog {
  private static final int MAX_ENTRIES = 100;

  private NetworkLog() {
  }

  /**
   * {@code driver.getProxy()} never returns null: it throws its own {@code IllegalStateException} when
   * the proxy isn't enabled. Translate that into the message that tells the user how to enable it.
   */
  public static SelenideProxyServer requireProxy(SelenideDriver driver, String proxyDisabledMessage) {
    try {
      return driver.getProxy();
    }
    catch (IllegalStateException e) {
      throw new IllegalStateException(proxyDisabledMessage, e);
    }
  }

  /**
   * Starts a fresh HAR that records request/response headers too (BrowserUp captures none by default,
   * and fixes the captured types when the HAR is started).
   */
  public static void startCapture(BrowserUpProxy proxy) {
    proxy.enableHarCaptureTypes(CaptureType.REQUEST_HEADERS, CaptureType.RESPONSE_HEADERS);
    proxy.newHar("selenide");
  }

  /**
   * Returns everything captured so far (starting the capture first, if it was not started yet).
   */
  public static List<HarEntry> entries(BrowserUpProxy proxy) {
    Har har = proxy.getHar();
    if (har == null) {
      startCapture(proxy);
      return List.of();
    }
    return har.getLog().getEntries();
  }

  /**
   * One line per request (the newest {@value #MAX_ENTRIES}), optionally filtered by URL substring.
   *
   * @param withIndex prefix each line with the request's position in {@code entries}, usable in {@link #detail(List, int)}
   */
  public static String list(List<HarEntry> entries, @Nullable String urlPattern, boolean withIndex) {
    List<Integer> matching = new ArrayList<>();
    for (int i = 0; i < entries.size(); i++) {
      String url = entries.get(i).getRequest().getUrl();
      if (url != null && (urlPattern == null || url.contains(urlPattern))) {
        matching.add(i);
      }
    }
    if (matching.isEmpty()) {
      return "No matching network requests";
    }
    StringBuilder out = new StringBuilder();
    for (int n = Math.max(0, matching.size() - MAX_ENTRIES); n < matching.size(); n++) {
      int index = matching.get(n);
      HarEntry e = entries.get(index);
      if (withIndex) {
        out.append('[').append(index).append("] ");
      }
      out.append(nullToDash(e.getRequest().getMethod())).append(' ').append(e.getRequest().getUrl())
        .append(" -> ").append(e.getResponse().getStatus()).append(' ')
        .append(nullToDash(e.getResponse().getContent().getMimeType())).append(' ')
        .append(e.getTime() != null ? (long) e.getTime() : 0L).append("ms\n");
    }
    return out.toString().trim();
  }

  public static HarEntry latestMatching(List<HarEntry> entries, String urlPattern) {
    for (int i = entries.size() - 1; i >= 0; i--) {
      String url = entries.get(i).getRequest().getUrl();
      if (url != null && url.contains(urlPattern)) {
        return entries.get(i);
      }
    }
    throw new IllegalArgumentException("No network request matching: " + urlPattern);
  }

  public static String detail(List<HarEntry> entries, int index) {
    if (entries.isEmpty()) {
      throw new IllegalArgumentException("No network requests captured yet");
    }
    if (index < 0 || index >= entries.size()) {
      throw new IllegalArgumentException("No network request #" + index + " (0.." + (entries.size() - 1) + ")");
    }
    return detail(entries.get(index));
  }

  public static String detail(HarEntry e) {
    StringBuilder out = new StringBuilder();
    out.append(nullToDash(e.getRequest().getMethod())).append(' ').append(e.getRequest().getUrl()).append('\n');
    out.append("Status: ").append(e.getResponse().getStatus()).append(' ')
      .append(nullToDash(e.getResponse().getStatusText())).append('\n');
    out.append("Duration: ").append(e.getTime() != null ? (long) e.getTime() : 0L).append("ms\n");
    out.append("Request headers:\n");
    appendHeaders(out, e.getRequest().getHeaders());
    out.append("Response headers:\n");
    appendHeaders(out, e.getResponse().getHeaders());
    return out.toString().trim();
  }

  private static void appendHeaders(StringBuilder out, List<HarHeader> headers) {
    for (HarHeader h : headers) {
      out.append("  ").append(h.getName()).append(": ").append(h.getValue()).append('\n');
    }
  }

  private static String nullToDash(@Nullable Object o) {
    if (o == null) return "-";
    String s = o.toString();
    return s.isEmpty() ? "-" : s;
  }
}
