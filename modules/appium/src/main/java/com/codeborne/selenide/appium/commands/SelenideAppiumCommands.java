package com.codeborne.selenide.appium.commands;

import com.codeborne.selenide.commands.Commands;

public class SelenideAppiumCommands extends Commands {
  public SelenideAppiumCommands() {
    add("find", new AppiumFind());
    add("$", new AppiumFind());
    add("$x", new AppiumFindByXpath());
    add("findAll", new AppiumFindAll());
    add("$$", new AppiumFindAll());
    add("$$x", new AppiumFindAllByXpath());
    add("dragAndDrop", new AppiumDragAndDrop());
    add("click", new AppiumClick());
    add("doubleClick", new AppiumDoubleClick());
    add("clear", new AppiumClear());
    add("setValue", new AppiumSetValue());
    add("val", new AppiumVal());
    add("type", new AppiumType());
    add("hideKeyboard", new HideKeyboard());
    add("scrollTo", new AppiumScrollTo());
    add("scroll", new AppiumScrollTo());
    add("swipe", new AppiumSwipeTo());
    add("swipeTo", new AppiumSwipeTo());
    add("tap", new AppiumTap());
    add("doubleTap", new AppiumDoubleTap());
    add("unfocus", new AppiumUnfocus());
    add("parent", new AppiumGetParent());
    add("sibling", new AppiumGetSibling());
    add("preceding", new AppiumGetPreceding());
    add("lastChild", new AppiumGetLastChild());
    add("cached", new AppiumCacheElement());
  }
}
