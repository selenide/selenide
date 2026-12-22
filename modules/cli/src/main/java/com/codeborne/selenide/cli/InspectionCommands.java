package com.codeborne.selenide.cli;

import com.codeborne.selenide.SelenideDriver;
import com.codeborne.selenide.ai.ConsoleLogs;
import com.codeborne.selenide.ai.LocatorSuggestions;
import com.codeborne.selenide.ai.NetworkLog;
import com.codeborne.selenide.ai.PageSnapshot;
import com.codeborne.selenide.ai.Tabs;
import com.codeborne.selenide.cli.CommandExecutor.Result;

import de.sstoehr.harreader.model.HarEntry;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;

import static java.util.Locale.ROOT;

/**
 * Commands that only read the state of the browser (tabs, console, snapshot, ...) and are therefore
 * never recorded into the generated code. They reuse the implementation shared with Selenide MCP.
 */
final class InspectionCommands {
  private static final List<String> SNAPSHOT_MODES = List.of("action", "assert", "full");
  private static final PageSnapshot PAGE_SNAPSHOT = new PageSnapshot();
  private static final String PROXY_DISABLED =
    "Network capture requires --proxy-enabled: run 'selenide close', then 'selenide open --proxy-enabled <url>'";
  private static final String TAB_USAGE = "usage: tab list|new [url]|select <n>|close [n]";

  /** Lower-case names of all commands handled here. */
  static final Set<String> NAMES = Set.of("tab", "console", "snapshot", "locator", "network");

  private final SelenideDriver driver;
  private final Map<String, Function<Args, String>> handlers = Map.of(
    "tab", this::tab,
    "console", this::console,
    "snapshot", this::snapshot,
    "locator", this::locator,
    "network", this::network
  );

  InspectionCommands(SelenideDriver driver) {
    this.driver = driver;
  }

  Result execute(Args args) {
    try {
      return Result.ok(handlers.get(args.command()).apply(args));
    }
    catch (RuntimeException | AssertionError e) {
      return Result.error(SelenideExecutor.firstLine(e));
    }
  }

  private String tab(Args args) {
    if (args.count() < 2) {
      throw new CommandException(TAB_USAGE);
    }
    return switch (args.nth(1).toLowerCase(ROOT)) {
      case "list" -> Tabs.list(driver.getWebDriver());
      case "new" -> Tabs.open(driver, args.count() > 2 ? args.nth(2) : null);
      case "select" -> Tabs.select(driver.getWebDriver(), tabIndex(args, 2), null);
      case "close" -> Tabs.close(driver.getWebDriver(), args.count() > 2 ? tabIndex(args, 2) : null, null);
      default -> throw new CommandException(TAB_USAGE);
    };
  }

  private String console(Args args) {
    return ConsoleLogs.read(driver.getWebDriver(), args.count() > 1 ? args.nth(1).toUpperCase(ROOT) : null);
  }

  private String snapshot(Args args) {
    String mode = "assert";
    boolean visibleOnly = true;
    Integer depth = null;
    StringBuilder selector = new StringBuilder();
    for (int i = 1; i < args.count(); i++) {
      String token = args.nth(i);
      if (token.startsWith("--mode=")) {
        mode = snapshotMode(token.substring("--mode=".length()));
      }
      else if (token.startsWith("--depth=")) {
        depth = snapshotDepth(token.substring("--depth=".length()));
      }
      else if (token.equals("--all")) {
        visibleOnly = false;
      }
      else {
        selector.append(selector.isEmpty() ? "" : " ").append(token);
      }
    }
    return PAGE_SNAPSHOT.build(driver, selector.isEmpty() ? null : selector.toString(), mode, visibleOnly, depth);
  }

  private static String snapshotMode(String mode) {
    if (!SNAPSHOT_MODES.contains(mode)) {
      throw new CommandException("invalid snapshot mode '" + mode + "': expected one of " + SNAPSHOT_MODES);
    }
    return mode;
  }

  private String locator(Args args) {
    return LocatorSuggestions.suggest(driver.$(Locator.parse(args.selectorRest()).by()));
  }

  private String network(Args args) {
    List<HarEntry> entries = NetworkLog.entries(NetworkLog.requireProxy(driver, PROXY_DISABLED).getProxy());
    if (args.count() < 2) {
      return NetworkLog.list(entries, null, true);
    }
    String argument = args.rest(1);
    return argument.chars().allMatch(Character::isDigit)
      ? NetworkLog.detail(entries, Integer.parseInt(argument))
      : NetworkLog.list(entries, argument, true);
  }

  private static int snapshotDepth(String depth) {
    try {
      return Integer.parseInt(depth);
    }
    catch (NumberFormatException e) {
      throw new CommandException("invalid snapshot depth '" + depth + "': expected a number");
    }
  }

  private static int tabIndex(Args args, int position) {
    String value = args.nth(position);
    try {
      return Integer.parseInt(value);
    }
    catch (NumberFormatException e) {
      throw new CommandException("invalid tab index '" + value + "': expected a 0-based number (see 'tab list')");
    }
  }
}
