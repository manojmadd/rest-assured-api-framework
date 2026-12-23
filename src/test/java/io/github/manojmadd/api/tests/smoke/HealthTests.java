package io.github.manojmadd.api.tests.smoke;

import static io.restassured.module.jsv.JsonSchemaValidator.matchesJsonSchemaInClasspath;
import static org.assertj.core.api.Assertions.assertThat;

import io.github.manojmadd.api.clients.StatusClient;
import io.github.manojmadd.api.models.StatusResponse;
import io.github.manojmadd.api.specs.SpecFactory;
import io.github.manojmadd.api.support.BaseApiTest;
import org.testng.annotations.Test;

/** The API answers at all; everything else is pointless if this fails. */
public class HealthTests extends BaseApiTest {

  @Test(
      groups = {"smoke", "regression", "health"},
      description = "GET /status answers 200 with the app name and a version")
  public void statusEndpointIsUp() {
    StatusResponse status =
        new StatusClient()
            .status()
            .then()
            .spec(SpecFactory.okWithinReadSla())
            .body(matchesJsonSchemaInClasspath("schemas/status.json"))
            .extract()
            .as(StatusResponse.class);
    assertThat(status.appName()).isEqualTo("Toolshop");
    assertThat(status.version()).isNotBlank();
  }
}
