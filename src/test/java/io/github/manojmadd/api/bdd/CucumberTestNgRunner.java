package io.github.manojmadd.api.bdd;

import io.cucumber.testng.AbstractTestNGCucumberTests;
import io.cucumber.testng.CucumberOptions;
import org.testng.ITestContext;
import org.testng.annotations.DataProvider;

/**
 * Runs the Gherkin features through TestNG, so the same Surefire run, listeners and report hold
 * both layers. Tags come from -Dcucumber.filter.tags (Surefire passes user properties through).
 */
@CucumberOptions(
    features = "src/test/resources/features",
    glue = "io.github.manojmadd.api.bdd",
    plugin = {
      "pretty",
      "summary",
      "json:target/reports/cucumber.json",
      "html:target/reports/cucumber.html"
    },
    monochrome = true)
public class CucumberTestNgRunner extends AbstractTestNGCucumberTests {

  @Override
  @DataProvider(parallel = true)
  public Object[][] scenarios(ITestContext context) {
    return super.scenarios(context);
  }
}
