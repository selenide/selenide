package integration;

import com.codeborne.selenide.cli.SelenideCli;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * End-to-end check of the daemon/client model: several separate {@code SelenideCli.run(...)}
 * invocations drive one session (client → auto-spawned daemon subprocess → headless browser), and
 * the recording accumulates across invocations into generated Selenide code.
 *
 * <p>Runs under a browser task (e.g. {@code ./gradlew :modules:cli:chrome_headless}); excluded from
 * the browser-less {@code check} task like all {@code integration/**} tests.
 */
class SelenideCliIntegrationTest {
  @Test
  void recordsAcrossInvocationsAndGeneratesCode() throws IOException {
    Path page = Files.createTempFile("selenide-cli", ".html");
    Files.writeString(page, "<html><body><input id='name'><button id='go'>Go</button></body></html>", UTF_8);
    String session = "itest-" + System.nanoTime();
    String url = page.toUri().toString();

    try {
      assertThat(cli("-s", session, "open", "--headless", "--browser=chrome", url)).isZero();
      assertThat(cli("-s", session, "setValue", "#name", "Jane")).isZero();
      assertThat(cli("-s", session, "click", "#go")).isZero();
      assertThat(cli("-s", session, "should", "#name", "value", "Jane")).isZero();

      Captured code = capture("-s", session, "code");
      assertThat(code.exitCode).isZero();
      assertThat(code.out)
        .contains("$(\"#name\").setValue(\"Jane\");")
        .contains("$(\"#go\").click();")
        .contains("$(\"#name\").shouldHave(value(\"Jane\"));");
    }
    finally {
      cli("-s", session, "close");
      Files.deleteIfExists(page);
    }
  }

  @Test
  void passwordFromEnvironmentVariableIsTypedButNeverShown() throws IOException {
    String variable = "PATH"; // any variable that is always set
    String secret = System.getenv(variable);
    Path page = Files.createTempFile("selenide-cli", ".html");
    Files.writeString(page, "<html><body><input id='password' type='password'"
      + " oninput=\"document.getElementById('size').textContent = this.value.length\"><p id='size'></p></body></html>", UTF_8);
    String session = "itest-env-" + System.nanoTime();
    String expectedCode = "$(\"#password\").setValue(withText(System.getenv(\"PATH\")).sensitive());";

    try {
      assertThat(cli("-s", session, "open", "--headless", "--browser=chrome", page.toUri().toString())).isZero();

      Captured setValue = capture("-s", session, "setValue", "#password", "--env", variable);
      assertThat(setValue.exitCode).isZero();
      assertThat(setValue.out).contains(expectedCode).doesNotContain(secret);
      assertThat(cli("-s", session, "should", "#size", "exactText", String.valueOf(secret.length()))).isZero();

      assertThat(capture("-s", session, "code").out)
        .contains("import static com.codeborne.selenide.SetValueOptions.withText;", expectedCode)
        .doesNotContain(secret);
      assertThat(capture("-s", session, "snapshot").out)
        .contains("\"value\":\"********\"")
        .doesNotContain(secret);
    }
    finally {
      cli("-s", session, "close");
      Files.deleteIfExists(page);
    }
  }

  @Test
  void inspectionCommandsReadThePageAndAreNotRecorded() throws IOException {
    Path page = Files.createTempFile("selenide-cli", ".html");
    Files.writeString(page, "<html><head><title>Inspect</title></head><body><button id='go'>Go</button></body></html>", UTF_8);
    String session = "itest-inspect-" + System.nanoTime();

    try {
      assertThat(cli("-s", session, "open", "--headless", "--browser=chrome", page.toUri().toString())).isZero();

      assertThat(capture("-s", session, "tab", "list").out).contains("title=\"Inspect\"").contains("(active)");
      assertThat(capture("-s", session, "console").exitCode).isZero();
      assertThat(capture("-s", session, "snapshot").out).contains("Go");
      assertThat(capture("-s", session, "locator", "#go").out).contains("Recommended:").contains("#go");
      assertThat(cli("-s", session, "click", "#go")).isZero();

      assertThat(capture("-s", session, "code").out)
        .contains("$(\"#go\").click();")
        .doesNotContain("snapshot", "locator", "console", "tab");
    }
    finally {
      cli("-s", session, "close");
      Files.deleteIfExists(page);
    }
  }

  @Test
  void recommendsOnlyLocatorThatFindsExactlyTheRequestedElement() throws IOException {
    Path page = Files.createTempFile("selenide-cli", ".html");
    Files.writeString(page, """
      <html><body>
        <p id='alice'><button data-testid='edit'>Edit</button><button data-testid='delete' id='delete-alice'>Delete</button></p>
        <p id='bob'><button data-testid='edit'>Edit</button><button data-testid='delete' id='delete-bob'>Delete</button></p>
        <my:tag class='greeting'>Hello</my:tag>
        <a><span>Sign in</span></a>
      </body></html>""", UTF_8);
    String session = "itest-locator-" + System.nanoTime();

    try {
      assertThat(cli("-s", session, "open", "--headless", "--browser=chrome", page.toUri().toString())).isZero();

      assertThat(capture("-s", session, "locator", "#bob [data-testid=delete]").out)
        .contains("Recommended: $(\"#delete-bob\")")
        .contains("1. [stable] $(\"#delete-bob\")")
        .contains("2. [ambiguous: matches 2 elements] $(byAttribute(\"data-testid\", \"delete\"))");
      assertThat(capture("-s", session, "locator", "#bob [data-testid=edit]").out)
        .contains("Recommended: none")
        .contains("1. [ambiguous: matches 2 elements] $(byAttribute(\"data-testid\", \"edit\"))")
        .doesNotContain("[stable]");
      assertThat(capture("-s", session, "locator", ".greeting").out)
        .contains("Recommended: $(byText(\"Hello\"))")
        .contains("2. [matches no elements] $(\"my:tag.greeting\")");
      assertThat(capture("-s", session, "locator", "a").out)
        .contains("Recommended: $(\"a\")")
        .contains("1. [fragile] $(\"a\")")
        .contains("2. [matches a part inside this element] $(byText(\"Sign in\"))");
    }
    finally {
      cli("-s", session, "close");
      Files.deleteIfExists(page);
    }
  }

  @Test
  void networkCommandRequiresProxyAndListsRequestsWhenEnabled() throws IOException {
    Path page = Files.createTempFile("selenide-cli", ".html");
    Files.writeString(page, "<html><body>hi</body></html>", UTF_8);
    String withoutProxy = "itest-noproxy-" + System.nanoTime();
    String withProxy = "itest-proxy-" + System.nanoTime();

    try {
      assertThat(cli("-s", withoutProxy, "open", "--headless", "--browser=chrome", page.toUri().toString())).isZero();
      Captured disabled = capture("-s", withoutProxy, "network");
      assertThat(disabled.exitCode).isNotZero();
      assertThat(disabled.err).contains("--proxy-enabled");

      assertThat(cli("-s", withProxy, "open", "--headless", "--browser=chrome", "--proxy-enabled", "about:blank")).isZero();
      assertThat(capture("-s", withProxy, "network").exitCode).isZero();
    }
    finally {
      cli("-s", withoutProxy, "close");
      cli("-s", withProxy, "close");
      Files.deleteIfExists(page);
    }
  }

  private static int cli(String... args) {
    return capture(args).exitCode;
  }

  private static Captured capture(String... args) {
    ByteArrayOutputStream out = new ByteArrayOutputStream();
    ByteArrayOutputStream err = new ByteArrayOutputStream();
    PrintStream outStream = new PrintStream(out, true, UTF_8);
    PrintStream errStream = new PrintStream(err, true, UTF_8);
    try {
      int code = SelenideCli.run(new ArrayList<>(List.of(args)), outStream, errStream);
      return new Captured(code, out.toString(UTF_8), err.toString(UTF_8));
    }
    finally {
      outStream.close();
      errStream.close();
    }
  }

  private record Captured(int exitCode, String out, String err) {
  }
}
