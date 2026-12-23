package io.github.manojmadd.api.data;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.manojmadd.api.specs.SpecFactory;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.List;

/** Loads data-driven rows from a classpath JSON file into records, for TestNG data providers. */
public final class JsonData {
  private static final ObjectMapper MAPPER = SpecFactory.objectMapper();

  private JsonData() {}

  public static <T> List<T> list(String classpathFile, TypeReference<List<T>> type) {
    try (InputStream in = JsonData.class.getClassLoader().getResourceAsStream(classpathFile)) {
      if (in == null) {
        throw new IllegalArgumentException("Data file not on classpath: " + classpathFile);
      }
      return MAPPER.readValue(in, type);
    } catch (IOException e) {
      throw new UncheckedIOException("Cannot read " + classpathFile, e);
    }
  }

  /** Rows as a TestNG Object[][] with one record per row. */
  public static <T> Object[][] rows(String classpathFile, TypeReference<List<T>> type) {
    List<T> items = list(classpathFile, type);
    Object[][] rows = new Object[items.size()][1];
    for (int i = 0; i < items.size(); i++) {
      rows[i][0] = items.get(i);
    }
    return rows;
  }
}
