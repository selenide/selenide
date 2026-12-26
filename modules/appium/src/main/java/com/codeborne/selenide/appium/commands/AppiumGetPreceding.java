package com.codeborne.selenide.appium.commands;

import com.codeborne.selenide.Command;
import com.codeborne.selenide.SelenideElement;
import com.codeborne.selenide.appium.SelenideAppiumElement;
import com.codeborne.selenide.impl.ElementFinder;
import com.codeborne.selenide.impl.WebElementSource;
import org.jspecify.annotations.Nullable;
import org.openqa.selenium.By;

import static com.codeborne.selenide.commands.Util.firstOf;

public class AppiumGetPreceding implements Command<SelenideAppiumElement> {
  @Override
  public SelenideAppiumElement execute(SelenideElement proxy, WebElementSource locator, Object @Nullable [] args) {
    int siblingIndex = (int) firstOf(args) + 1;
    By xpath = By.xpath(String.format("preceding-sibling::*[%d]", siblingIndex));
    return ElementFinder.wrap(locator.driver(), SelenideAppiumElement.class, locator.lookupSource(), xpath, 0);
  }
}
