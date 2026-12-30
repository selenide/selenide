package com.codeborne.selenide.cli;

import java.util.List;
import java.util.Set;
import java.util.function.UnaryOperator;

import static java.util.Locale.ROOT;

/**
 * A sensitive value (e.g. a password) taken from an environment variable: {@code setValue #password --env TEST_PASSWORD}.
 * Only the name of the variable appears in the output and in the generated code, never its value.
 *
 * <p>The variable is read by the client, because the daemon only sees the environment it was started with.
 * The client sends the value to the daemon as an additional last token: {@code setValue #password --env TEST_PASSWORD <value>}.
 */
record EnvValue(String name, String value) {
  private static final String FLAG = "--env";
  private static final String FLAG_WITH_NAME = FLAG + "=";
  private static final Set<String> COMMANDS = Set.of("setvalue", "type");
  private static final int FLAG_POSITION = 2;
  private static final String USAGE = "usage: setValue <selector> --env <VARIABLE>";

  /** Client side: reads the variable and adds its value to the command. Other commands are returned as is. */
  static List<String> resolve(List<String> args, UnaryOperator<String> environment) {
    if (!isUsedIn(args)) {
      return args;
    }
    String name = variableName(args);
    String value = environment.apply(name);
    if (value == null || value.isEmpty()) {
      throw new CommandException("Environment variable '" + name + "' is not set or empty");
    }
    return List.of(args.get(0), args.get(1), FLAG, name, value);
  }

  /** Daemon side: {@code true} if the command has been sent with {@code --env}. */
  static boolean isUsedIn(Args args) {
    return args.count() > FLAG_POSITION && args.nth(FLAG_POSITION).equals(FLAG);
  }

  /** Daemon side: extracts the name and the value added by {@link #resolve}. */
  static EnvValue parse(Args args) {
    if (args.count() != FLAG_POSITION + 3) {
      throw new CommandException(USAGE);
    }
    return new EnvValue(args.nth(FLAG_POSITION + 1), args.nth(FLAG_POSITION + 2));
  }

  /** Does not show the value, even if this object gets logged by accident. */
  @Override
  public String toString() {
    return FLAG + " " + name;
  }

  private static boolean isUsedIn(List<String> args) {
    if (args.size() <= FLAG_POSITION || !COMMANDS.contains(args.get(0).toLowerCase(ROOT))) {
      return false;
    }
    String flag = args.get(FLAG_POSITION);
    return flag.equals(FLAG) || flag.startsWith(FLAG_WITH_NAME);
  }

  private static String variableName(List<String> args) {
    String flag = args.get(FLAG_POSITION);
    boolean nameInFlag = flag.startsWith(FLAG_WITH_NAME);
    int expectedSize = nameInFlag ? FLAG_POSITION + 1 : FLAG_POSITION + 2;
    String name = nameInFlag ? flag.substring(FLAG_WITH_NAME.length()) : args.get(args.size() - 1);
    if (args.size() != expectedSize || name.isBlank()) {
      throw new CommandException(USAGE);
    }
    return name;
  }
}
