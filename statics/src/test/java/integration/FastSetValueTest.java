package integration;

import com.codeborne.selenide.Configuration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static com.codeborne.selenide.Condition.appear;
import static com.codeborne.selenide.Condition.disappear;
import static com.codeborne.selenide.Condition.text;
import static com.codeborne.selenide.Condition.visible;
import static com.codeborne.selenide.Selenide.$;
import static com.codeborne.selenide.Selenide.switchTo;
import static com.codeborne.selenide.SetValueMethod.JS;
import static com.codeborne.selenide.SetValueOptions.withText;

final class FastSetValueTest extends IntegrationTest {
  @BeforeEach
  void openTestPageWithJQuery() {
    openFile("page_with_inputs_and_hints.html");
  }

  @Test
  void standardSetValue_triggersBlurCorrectly() {
    Configuration.fastSetValue = false;
    $("#username").setValue("john");
    $("#usernameHint").should(appear);

    $("#password").setValue("admin");
    $("#usernameHint").should(disappear);
    $("#passwordHint").should(appear);
  }

  @Test
  void fastSetValue_triggersBlurCorrectly() {
    Configuration.fastSetValue = true;
    $("#username").setValue("john");
    $("#usernameHint").should(appear);

    $("#password").setValue("admin");
    $("#usernameHint").should(disappear);
    $("#passwordHint").should(appear);
  }

  @Test
  void fastSetValue_insideFrame() {
    Configuration.fastSetValue = true;
    openFile("page_with_frames.html");
    switchTo().frame("mainFrame");

    $("#username").setValue("john in frame");
    $("h2").should(appear).shouldHave(text("john in frame"));
  }

  @Test
  void fastSetValue_usingOptions() {
    Configuration.fastSetValue = false;
    $("#username").setValue(withText("john").withDisplayedText("J* username").usingMethod(JS));
    $("#usernameHint").should(appear);

    $("#password").setValue(withText("admin").sensitive().usingMethod(JS));
    $("#usernameHint").should(disappear);
    $("#passwordHint").should(appear);
  }

  @Test
  void setValueInFloatingInput() {
    $("#greeting").doubleClick();
    $("#greeting input")
      .setValue(withText("The lord of the Galaxy").usingMethod(JS))
      .pressEnter();

    $("#greeting input").should(disappear);
    $("#greeting .view").shouldBe(visible).shouldHave(text("The lord of the Galaxy"));
  }

  @Test
  void fastSetValue_notifiesFrameworksThatTrackValueChanges() {
    Configuration.fastSetValue = true;
    openFile("page_with_react_like_inputs.html");

    $("#username").setValue("standard_user");
    $("#state").shouldHave(text("standard_user"));
  }
}
