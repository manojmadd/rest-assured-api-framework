package io.github.manojmadd.api.support;

import com.fasterxml.jackson.core.type.TypeReference;
import io.github.manojmadd.api.clients.ProductsClient;
import io.github.manojmadd.api.models.Page;
import io.github.manojmadd.api.models.ProductResponse;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Reads the live catalogue so tests never hard-code product ids: the demo data is re-seeded every
 * hour and ids change. Orders placed by this suite drain stock, so cart tests pick in-stock items.
 */
public final class Catalogue {
  private static final TypeReference<Page<ProductResponse>> PAGE = new TypeReference<>() {};

  private Catalogue() {}

  public static Page<ProductResponse> page(int number) {
    return new ProductsClient()
        .list(java.util.Map.of("page", number))
        .then()
        .statusCode(200)
        .extract()
        .as(PAGE.getType());
  }

  /** Every product across all pages (the demo has about 50). */
  public static List<ProductResponse> all() {
    Page<ProductResponse> first = page(1);
    List<ProductResponse> all = new java.util.ArrayList<>(first.data());
    for (int p = 2; p <= first.lastPage(); p++) {
      all.addAll(page(p).data());
    }
    return all;
  }

  public static List<ProductResponse> inStock() {
    return all().stream()
        .filter(p -> Boolean.TRUE.equals(p.inStock()) && !Boolean.TRUE.equals(p.isRental()))
        .toList();
  }

  public static ProductResponse anyInStockProduct() {
    List<ProductResponse> candidates = inStock();
    if (candidates.isEmpty()) {
      throw new IllegalStateException("No in-stock, non-rental product in the catalogue");
    }
    return candidates.get(ThreadLocalRandom.current().nextInt(candidates.size()));
  }

  /** Two different in-stock products, for multi-line carts. */
  public static List<ProductResponse> twoInStockProducts() {
    List<ProductResponse> candidates = inStock();
    if (candidates.size() < 2) {
      throw new IllegalStateException("Need two in-stock products");
    }
    return List.of(candidates.get(0), candidates.get(candidates.size() - 1));
  }

  public static Optional<ProductResponse> anyOutOfStockProduct() {
    return all().stream().filter(p -> Boolean.FALSE.equals(p.inStock())).findFirst();
  }
}
