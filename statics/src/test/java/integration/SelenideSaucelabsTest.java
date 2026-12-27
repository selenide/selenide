package integration;

import com.codeborne.selenide.Configuration;
import com.codeborne.selenide.junit5.TextReportExtension;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.extension.ExtendWith;

import static com.codeborne.selenide.Condition.text;
import static com.codeborne.selenide.Selectors.by;
import static com.codeborne.selenide.Selenide.$;
import static com.codeborne.selenide.Selenide.clearBrowserCookies;
import static com.codeborne.selenide.Selenide.open;
import static com.codeborne.selenide.WebDriverRunner.hasWebDriverStarted;

@ExtendWith(TextReportExtension.class)
public class SelenideSaucelabsTest {

  static {
    Configuration.pageLoadStrategy = "none";
    Configuration.headless = false;
    Configuration.fastSetValue = true;
//        Configuration.browser = "firefox";
  }

  @BeforeEach
  void setUp() {
    if (!hasWebDriverStarted()) {
      open();
    }
    else {
//            sessionStorage().clear();
//            localStorage().clear();
      clearBrowserCookies();
    }
  }

  @RepeatedTest(1)
  public void product() {
    open("https://www.saucedemo.com/");
    //sleep(1000);
    //$("#user-name").shouldBe(visible);
    $("#user-name").val("standard_user");
    $("#password").val("secret_sauce");
    $("#login-button").click();
    $(by("data-test", "title")).shouldHave(text("Products"));
  }
}
