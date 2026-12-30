package com.codeborne.selenide.cli;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.function.UnaryOperator;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class EnvValueTest {
  private final UnaryOperator<String> environment = Map.of("TEST_PASSWORD", "s3 cret", "EMPTY", "")::get;

  @Test
  void sendsTheValueInSeparateCommand_soThatOldDaemonRejectsIt() {
    List<String> expected = List.of("setvaluefromenv", "#password", "TEST_PASSWORD", "s3 cret");

    assertThat(resolve("setValue", "#password", "--env", "TEST_PASSWORD")).isEqualTo(expected);
    assertThat(resolve("setValue", "#password", "--env=TEST_PASSWORD")).isEqualTo(expected);
  }

  @Test
  void supportsTypeAlias_caseInsensitively() {
    assertThat(resolve("TYPE", "#password", "--env", "TEST_PASSWORD"))
      .containsExactly("setvaluefromenv", "#password", "TEST_PASSWORD", "s3 cret");
  }

  @Test
  void doesNotTouchOtherCommands() {
    assertThat(resolve("setValue", "#q", "hello", "--env")).containsExactly("setValue", "#q", "hello", "--env");
    assertThat(resolve("click", "#q")).containsExactly("click", "#q");
    assertThat(resolve("append", "#q", "--env", "TEST_PASSWORD")).containsExactly("append", "#q", "--env", "TEST_PASSWORD");
  }

  @Test
  void failsIfVariableIsNotSetOrEmpty() {
    assertThatThrownBy(() -> resolve("setValue", "#password", "--env", "UNKNOWN"))
      .isInstanceOf(CommandException.class)
      .hasMessage("Environment variable 'UNKNOWN' is not set or empty");
    assertThatThrownBy(() -> resolve("setValue", "#password", "--env", "EMPTY"))
      .isInstanceOf(CommandException.class)
      .hasMessage("Environment variable 'EMPTY' is not set or empty");
  }

  @Test
  void failsIfVariableNameIsMissingOrThereAreExtraArguments() {
    assertInvalidUsage("setValue", "#password", "--env");
    assertInvalidUsage("setValue", "#password", "--env=");
    assertInvalidUsage("setValue", "#password", "--env", "TEST_PASSWORD", "extra");
    assertInvalidUsage("setValue", "#password", "--env=TEST_PASSWORD", "extra");
  }

  @Test
  void toStringDoesNotRevealTheValue() {
    EnvValue env = EnvValue.parse(Args.ofTokens(resolve("setValue", "#password", "--env", "TEST_PASSWORD")));

    assertThat(env.value()).isEqualTo("s3 cret");
    assertThat(env).hasToString("--env TEST_PASSWORD");
  }

  private void assertInvalidUsage(String... args) {
    assertThatThrownBy(() -> resolve(args))
      .isInstanceOf(CommandException.class)
      .hasMessage("usage: setValue <selector> --env <VARIABLE>");
  }

  private List<String> resolve(String... args) {
    return EnvValue.resolve(List.of(args), environment);
  }
}
