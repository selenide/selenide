package com.codeborne.selenide.appium;

import com.codeborne.selenide.BaseElementsCollection;
import com.codeborne.selenide.Driver;
import com.codeborne.selenide.Selenide;
import com.codeborne.selenide.SelenideElement;
import com.codeborne.selenide.impl.CollectionSource;
import com.codeborne.selenide.impl.NoOpsList;
import com.codeborne.selenide.impl.SelenidePageFactory;
import com.codeborne.selenide.impl.WebElementSource;
import io.appium.java_client.HasBrowserCheck;
import io.appium.java_client.pagefactory.AndroidFindAll;
import io.appium.java_client.pagefactory.AndroidFindBy;
import io.appium.java_client.pagefactory.AndroidFindByAllSet;
import io.appium.java_client.pagefactory.AndroidFindByChainSet;
import io.appium.java_client.pagefactory.AndroidFindBySet;
import io.appium.java_client.pagefactory.AndroidFindBys;
import io.appium.java_client.pagefactory.AppiumFieldDecorator;
import io.appium.java_client.pagefactory.DefaultElementByBuilder;
import io.appium.java_client.pagefactory.bys.ContentMappedBy;
import io.appium.java_client.pagefactory.bys.builder.AppiumByBuilder;
import io.appium.java_client.pagefactory.iOSXCUITFindAll;
import io.appium.java_client.pagefactory.iOSXCUITFindBy;
import io.appium.java_client.pagefactory.iOSXCUITFindByAllSet;
import io.appium.java_client.pagefactory.iOSXCUITFindByChainSet;
import io.appium.java_client.pagefactory.iOSXCUITFindBySet;
import io.appium.java_client.pagefactory.iOSXCUITFindBys;
import org.jspecify.annotations.Nullable;
import org.openqa.selenium.By;
import org.openqa.selenium.Capabilities;
import org.openqa.selenium.HasCapabilities;
import org.openqa.selenium.SearchContext;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebDriverException;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ByIdOrName;
import org.openqa.selenium.support.pagefactory.FieldDecorator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.annotation.Annotation;
import java.lang.reflect.Field;
import java.lang.reflect.Type;
import java.time.Duration;
import java.util.List;

import static io.appium.java_client.pagefactory.bys.ContentType.NATIVE_MOBILE_SPECIFIC;
import static io.appium.java_client.remote.options.SupportsAutomationNameOption.AUTOMATION_NAME_OPTION;
import static java.util.Objects.requireNonNull;

public class SelenideAppiumPageFactory extends SelenidePageFactory {
  private static final Logger logger = LoggerFactory.getLogger(SelenideAppiumPageFactory.class);
  private final List<Class<? extends Annotation>> platformAnnotations =
    List.of(AndroidFindBy.class, AndroidFindBys.class, AndroidFindAll.class, AndroidFindByAllSet.class, AndroidFindByChainSet.class,
      AndroidFindBySet.class, iOSXCUITFindBy.class, iOSXCUITFindBys.class, iOSXCUITFindAll.class, iOSXCUITFindByAllSet.class,
      iOSXCUITFindByChainSet.class, iOSXCUITFindBySet.class);

  @Override
  protected By findSelector(Driver driver, Field field) {
    AppiumByBuilder builder = byBuilder(driver, field);
    builder.setAnnotated(field);
    By selector = builder.buildBy();
    return selector != null ? nativeLocator(selector) : super.findSelector(driver, field);
  }

  /**
   * Since Appium java-client 11.1.0, {@link ContentMappedBy} detects content type on every search,
   * and its {@code toString()} contains both web and native locators.
   * Selenide uses the native locator (as Appium did before 11.1.0) to keep searching and error messages concise.
   */
  private static By nativeLocator(By selector) {
    return selector instanceof ContentMappedBy contentMappedBy ?
      requireNonNull(contentMappedBy.locatorFor(NATIVE_MOBILE_SPECIFIC)) :
      selector;
  }

  private DefaultElementByBuilder byBuilder(Driver driver, Field field) {
    if (!isPlatformAnnotationAdded(field)) {
      return new DefaultElementByBuilder(null, null);
    }

    if (!driver.hasWebDriverStarted()) {
      throw new WebDriverException("The SelenideAppiumPageFactory requires a webdriver instance to be created before page" +
        " initialization; No webdriver is bound to current thread. You need to call open() first");
    }

    WebDriver webDriver = driver.getWebDriver();
    if (webDriver instanceof HasBrowserCheck hasBrowserCheck && hasBrowserCheck.isBrowser()) {
      return new DefaultElementByBuilder(null, null);
    }

    if (webDriver instanceof HasCapabilities hasCapabilities) {
      Capabilities d = hasCapabilities.getCapabilities();
      String platform = String.valueOf(d.getPlatformName());
      String automationName = String.valueOf(d.getCapability(AUTOMATION_NAME_OPTION));
      return new DefaultElementByBuilder(platform, automationName);
    }

    return new DefaultElementByBuilder(null, null);
  }

  @Override
  protected FieldDecorator defaultFieldDecorator(Driver driver, @Nullable WebElementSource searchContext) {
    SearchContext context = getSearchContext(driver, searchContext);
    AppiumFieldDecorator appiumFieldDecorator = new AppiumFieldDecorator(context);
    return appiumFieldDecorator::decorate;
  }

  @Nullable
  @Override
  public Object decorate(
    ClassLoader loader,
    Driver driver,
    @Nullable WebElementSource searchContext,
    Field field,
    By selector,
    Type[] genericTypes
  ) {
    if (selector instanceof ByIdOrName) {
      return decorateWithAppium(loader, searchContext, field);
    }
    return super.decorate(loader, driver, searchContext, field, selector, genericTypes);
  }

  @Nullable
  private Object decorateWithAppium(ClassLoader loader, @Nullable WebElementSource searchContext, Field field) {
    if (searchContext == null) {
      logger.warn("Cannot initialize field {}", field);
      return null;
    }
    AppiumFieldDecorator defaultAppiumFieldDecorator = new AppiumFieldDecorator(searchContext.getWebElement(), Duration.ZERO);
    Object appiumElement = defaultAppiumFieldDecorator.decorate(loader, field);
    if (appiumElement instanceof WebElement) {
      // TODO Make appiumElement lazy-loaded
      return Selenide.$((WebElement) appiumElement);
    }
    return appiumElement;
  }

  @Override
  protected BaseElementsCollection<? extends SelenideElement, ? extends BaseElementsCollection<?, ?>> createCollection(
    CollectionSource collection, Class<?> klass
  ) {
    if (klass.isAssignableFrom(SelenideAppiumList.class)) {
      return new SelenideAppiumList(collection);
    }
    if (klass.isAssignableFrom(SelenideAppiumCollection.class)) {
      return new SelenideAppiumCollection(collection);
    }
    return super.createCollection(collection, klass);
  }

  private static class SelenideAppiumList extends BaseElementsCollection<SelenideAppiumElement, SelenideAppiumList>
    implements NoOpsList<SelenideAppiumElement> {
    SelenideAppiumList(CollectionSource collection) {
      super(collection);
    }

    @Override
    protected SelenideAppiumList create(CollectionSource source) {
      return new SelenideAppiumList(source);
    }
  }

  private boolean isPlatformAnnotationAdded(Field field) {
    return platformAnnotations.stream().anyMatch(field::isAnnotationPresent);
  }

  @Override
  protected Class<?> elementsBaseType() {
    return SelenideAppiumElement.class;
  }
}
