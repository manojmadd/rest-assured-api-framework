package io.github.manojmadd.api.tests.karate;

import static org.assertj.core.api.Assertions.assertThat;

import com.intuit.karate.Results;
import com.intuit.karate.Runner;
import io.github.manojmadd.api.config.ConfigManager;
import io.github.manojmadd.api.support.BaseApiTest;
import org.testng.annotations.Test;

/**
 * Drives the Karate features through Karate's own Runner from a TestNG test, so one Surefire run
 * and one report cover all three layers. Karate is a small sample here (five scenarios), kept to
 * show the style; the REST Assured layer is the main suite.
 */
public class KarateRunnerTest extends BaseApiTest {

  @Test(
      groups = {"karate"},
      description = "All Karate scenarios pass")
  public void karateScenariosPass() {
    System.setProperty("target", ConfigManager.target().name().toLowerCase().replace('_', '-'));
    Results results =
        Runner.path("classpath:karate")
            .outputCucumberJson(true)
            .reportDir("target/reports/karate")
            .parallel(1);
    assertThat(results.getFailCount()).as(results.getErrorMessages()).isZero();
    assertThat(results.getScenariosPassed()).isGreaterThanOrEqualTo(5);
  }
}
