package com.codeborne.selenide.appium.commands;

import com.codeborne.selenide.Command;
import com.codeborne.selenide.SelenideElement;
import com.codeborne.selenide.appium.SelenideAppiumElement;
import com.codeborne.selenide.impl.WebElementSource;
import org.jspecify.annotations.Nullable;

import static com.codeborne.selenide.impl.WebElementWrapper.wrap;

public class AppiumCacheElement implements Command<SelenideAppiumElement> {
  @Override
  public SelenideAppiumElement execute(SelenideElement proxy, WebElementSource locator, Object @Nullable [] args) {
    return wrap(SelenideAppiumElement.class, locator.driver(), locator.getWebElement(), locator.getSearchCriteria());
  }
}
