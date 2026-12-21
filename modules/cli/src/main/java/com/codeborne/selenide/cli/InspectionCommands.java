package com.codeborne.selenide.cli;

import com.codeborne.selenide.SelenideDriver;
import com.codeborne.selenide.ai.ConsoleLogs;
import com.codeborne.selenide.ai.Tabs;
import com.codeborne.selenide.cli.CommandExecutor.Result;

import java.util.Map;
import java.util.Set;
import java.util.function.Function;

import static java.util.Locale.ROOT;

/**
 * Commands that only read the state of the browser (tabs, console, snapshot, ...) and are therefore
 * never recorded into the generated code. They reuse the implementation shared with Selenide MCP.
 */
final class InspectionCommands {
  private static final String TAB_USAGE = "usage: tab list|new [url]|select <n>|close [n]";

  /** Lower-case names of all commands handled here. */
  static final Set<String> NAMES = Set.of("tab", "console");

  private final SelenideDriver driver;
  private final Map<String, Function<Args, String>> handlers = Map.of(
    "tab", this::tab,
    "console", this::console
  );

  InspectionCommands(SelenideDriver driver) {
    this.driver = driver;
  }

  Result execute(Args args) {
    try {
      return Result.ok(handlers.get(args.command()).apply(args));
    }
    catch (RuntimeException e) {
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
