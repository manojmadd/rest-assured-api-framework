package io.github.manojmadd.api.data;

import io.github.manojmadd.api.clients.PostcodeClient;
import io.github.manojmadd.api.models.Address;
import io.github.manojmadd.api.models.PostcodeResponse;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Turns a {@link KnownAddress} into the full address the API will accept, by asking the API's own
 * postcode lookup. The answer is deterministic for a country + postcode, so it is cached per JVM.
 */
public final class AddressResolver {
  private static final Map<KnownAddress, Address> CACHE = new ConcurrentHashMap<>();

  private AddressResolver() {}

  public static Address resolve(KnownAddress known) {
    return CACHE.computeIfAbsent(known, AddressResolver::lookup);
  }

  private static Address lookup(KnownAddress known) {
    PostcodeResponse found =
        new PostcodeClient()
            .lookup(known.country(), known.postcode(), known.houseNumber())
            .then()
            .statusCode(200)
            .extract()
            .as(PostcodeResponse.class);
    return new Address(
        found.street(),
        found.houseNumber(),
        found.city(),
        found.state(),
        found.country(),
        found.postcode());
  }
}
