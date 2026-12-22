package com.codeborne.selenide.cli;

import com.codeborne.selenide.SelenideConfig;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CliConfigTest {
  @Test
  void appliesBrowser() {
    assertThat(CliConfig.toConfig(new String[]{"--browser=firefox"}).browser()).isEqualTo("firefox");
  }

  @Test
  void appliesHeadless() {
    assertThat(CliConfig.toConfig(new String[]{"--headless"}).headless()).isTrue();
  }

  @Test
  void appliesBaseUrlAndSize() {
    SelenideConfig config = CliConfig.toConfig(new String[]{"--base-url=https://example.com", "--browser-size=800x600"});
    assertThat(config.baseUrl()).isEqualTo("https://example.com");
    assertThat(config.browserSize()).isEqualTo("800x600");
  }

  @Test
  void appliesTimeout() {
    assertThat(CliConfig.toConfig(new String[]{"--timeout=9000"}).timeout()).isEqualTo(9000L);
  }

  @Test
  void appliesRemote() {
    assertThat(CliConfig.toConfig(new String[]{"--remote=http://grid:4444"}).remote()).isEqualTo("http://grid:4444");
  }

  @Test
  void appliesTimezone() {
    assertThat(CliConfig.toConfig(new String[]{"--timezone=Asia/Tokyo"}).timezone()).isEqualTo("Asia/Tokyo");
  }

  @Test
  void alwaysSavesPageSourceAsPlainHtml() {
    String previousValue = System.setProperty("selenide.savePageSourceWithResources", "true");
    try {
      assertThat(CliConfig.toConfig(new String[0]).savePageSourceWithResources()).isFalse();
    }
    finally {
      if (previousValue == null) {
        System.clearProperty("selenide.savePageSourceWithResources");
      }
      else {
        System.setProperty("selenide.savePageSourceWithResources", previousValue);
      }
    }
  }

  @Test
  void ignoresPositionalUrlAndUnknownFlags() {
    SelenideConfig config = CliConfig.toConfig(new String[]{"https://example.com", "--browser=edge"});
    assertThat(config.browser()).isEqualTo("edge");
  }

  @Test
  void reportsAClearErrorForAnInvalidTimeoutValue() {
    assertThatThrownBy(() -> CliConfig.toConfig(new String[]{"--timeout=5ooo"}))
      .isInstanceOf(IllegalArgumentException.class)
      .hasMessageContaining("--timeout")
      .hasMessageContaining("5ooo");
  }

  @Test
  void reportsAClearErrorForAnInvalidPollingIntervalValue() {
    assertThatThrownBy(() -> CliConfig.toConfig(new String[]{"--polling-interval=abc"}))
      .isInstanceOf(IllegalArgumentException.class)
      .hasMessageContaining("--polling-interval");
  }

  @Test
  void reportsAClearErrorForAnInvalidPageLoadTimeoutValue() {
    assertThatThrownBy(() -> CliConfig.toConfig(new String[]{"--page-load-timeout=abc"}))
      .isInstanceOf(IllegalArgumentException.class)
      .hasMessageContaining("--page-load-timeout");
  }

  @Test
  void appliesCapabilities() {
    SelenideConfig config = CliConfig.toConfig(new String[]{
      "--capability=custom:name=a=b",
      "--capability=acceptInsecureCerts=false",
      "--capability=custom:retries=3",
      "--capability=goog:chromeOptions={\"args\":[\"--no-sandbox\"]}",
    });
    assertThat(config.browserCapabilities().getCapability("custom:name")).isEqualTo("a=b");
    assertThat(config.browserCapabilities().getCapability("acceptInsecureCerts")).isEqualTo(false);
    assertThat(config.browserCapabilities().getCapability("custom:retries")).isEqualTo(3);
    assertThat(config.browserCapabilities().getCapability("goog:chromeOptions"))
      .isEqualTo(Map.of("args", List.of("--no-sandbox")));
  }

  @Test
  void reportsAClearErrorForACapabilityWithoutValue() {
    assertThatThrownBy(() -> CliConfig.toConfig(new String[]{"--capability=platformName"}))
      .isInstanceOf(IllegalArgumentException.class)
      .hasMessage("Expected --capability=<name>=<value>, but received: --capability=platformName");
  }

  @Test
  void reportsAClearErrorForACapabilityWithInvalidJson() {
    assertThatThrownBy(() -> CliConfig.toConfig(new String[]{"--capability=selenoid:options={enableVNC"}))
      .isInstanceOf(IllegalArgumentException.class)
      .hasMessageStartingWith("Invalid JSON in capability selenoid:options: {enableVNC");
  }

  @Test
  void capabilityIntegerBoundaries() {
    SelenideConfig config = CliConfig.toConfig(new String[]{
      "--capability=custom:min=-2147483648",
      "--capability=custom:max=2147483647",
      "--capability=custom:big=1000000000",
      "--capability=custom:tooBig=2147483648",
    });
    assertThat(config.browserCapabilities().getCapability("custom:min")).isEqualTo(Integer.MIN_VALUE);
    assertThat(config.browserCapabilities().getCapability("custom:max")).isEqualTo(Integer.MAX_VALUE);
    assertThat(config.browserCapabilities().getCapability("custom:big")).isEqualTo(1_000_000_000);
    assertThat(config.browserCapabilities().getCapability("custom:tooBig")).isEqualTo("2147483648");
  }

  @Test
  void bareCapabilityFlagThrows() {
    assertThatThrownBy(() -> CliConfig.toConfig(new String[]{"--capability", "custom:name=value"}))
      .isInstanceOf(IllegalArgumentException.class)
      .hasMessage("Expected --capability=<name>=<value>, but received: --capability");
  }

  @Test
  void appliesProxyOptions() {
    SelenideConfig config = CliConfig.toConfig(new String[]{"--proxy-enabled", "--proxy-host=localhost", "--proxy-port=8081"});

    assertThat(config.proxyEnabled()).isTrue();
    assertThat(config.proxyHost()).isEqualTo("localhost");
    assertThat(config.proxyPort()).isEqualTo(8081);
  }

  @Test
  void rejectsInvalidProxyPort() {
    assertThatThrownBy(() -> CliConfig.toConfig(new String[]{"--proxy-port=abc"}))
      .isInstanceOf(IllegalArgumentException.class)
      .hasMessageContaining("--proxy-port");
  }

  @Test
  void rejectsProxyPortOutOfRange() {
    assertThatThrownBy(() -> CliConfig.toConfig(new String[]{"--proxy-port=4294975377"}))
      .isInstanceOf(IllegalArgumentException.class)
      .hasMessageContaining("--proxy-port");
    assertThatThrownBy(() -> CliConfig.toConfig(new String[]{"--proxy-port=70000"}))
      .isInstanceOf(IllegalArgumentException.class);
    assertThat(CliConfig.toConfig(new String[]{"--proxy-port=0"}).proxyPort()).isZero();
  }
}
