package io.github.manojmadd.api.config;

import org.aeonbits.owner.Config;
import org.aeonbits.owner.Config.LoadPolicy;
import org.aeonbits.owner.Config.LoadType;
import org.aeonbits.owner.Config.Sources;

/**
 * Typed view of config/{env}.properties. System properties win over the file, so any value can be
 * overridden on the command line (-Dapi.baseUrl=...). The env file is chosen by {@link
 * Environment}; the value is injected through the ${env} variable in @Sources.
 */
@LoadPolicy(LoadType.MERGE)
@Sources({
  "system:properties",
  "classpath:config/${env}.properties",
  "classpath:config/qa.properties"
})
public interface FrameworkConfig extends Config {

  /** Base URL of the MAIN target; empty means "use the target's default". */
  @Key("api.baseUrl")
  @DefaultValue("")
  String apiBaseUrl();

  /** Base URL of the WITH_BUGS target; empty means "use the target's default". */
  @Key("api.withBugsBaseUrl")
  @DefaultValue("")
  String apiWithBugsBaseUrl();

  @Key("api.name")
  @DefaultValue("Toolshop")
  String apiName();

  @Key("timeout.connectMs")
  @DefaultValue("5000")
  int connectTimeoutMs();

  @Key("timeout.readMs")
  @DefaultValue("20000")
  int readTimeoutMs();

  /** Response-time budget asserted by the contract suite for list and read endpoints. */
  @Key("sla.readMs")
  @DefaultValue("3000")
  long readSlaMs();

  /** Response-time budget asserted for writes (login, register, invoice). */
  @Key("sla.writeMs")
  @DefaultValue("5000")
  long writeSlaMs();

  @Key("mock.port")
  @DefaultValue("8089")
  int mockPort();

  @Key("user.customer.email")
  String customerEmail();

  @Key("user.customer.password")
  String customerPassword();

  @Key("user.admin.email")
  String adminEmail();

  @Key("user.admin.password")
  String adminPassword();
}
