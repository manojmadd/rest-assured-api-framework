package io.github.manojmadd.api.support;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import io.github.manojmadd.api.specs.SpecFactory;
import io.restassured.module.jsv.JsonSchemaValidator;
import io.restassured.response.Response;

/**
 * Schema checks for a part of a response. REST Assured's matcher only accepts the whole body as a
 * string, so a nested node (one item of a page) is cut out of the raw JSON tree first; the raw tree
 * is used, not a deserialised record, so fields the record does not know are still checked.
 */
public final class Schemas {
  private Schemas() {}

  /** Asserts the node at the JSON pointer (e.g. "/data/0") matches the schema. */
  public static void assertNodeMatches(Response response, String pointer, String schema) {
    assertMatches(node(response, pointer), schema, pointer);
  }

  /** Asserts every element of the array at the JSON pointer (e.g. "/data") matches the schema. */
  public static void assertEachMatches(Response response, String pointer, String schema) {
    JsonNode array = node(response, pointer);
    assertThat(array.isArray()).as("%s is an array", pointer).isTrue();
    assertThat(array.size()).as("%s is not empty", pointer).isPositive();
    for (int i = 0; i < array.size(); i++) {
      assertMatches(array.get(i), schema, pointer + "/" + i);
    }
  }

  private static JsonNode node(Response response, String pointer) {
    try {
      JsonNode node = SpecFactory.objectMapper().readTree(response.asString()).at(pointer);
      assertThat(node.isMissingNode()).as("node %s exists", pointer).isFalse();
      return node;
    } catch (JsonProcessingException e) {
      throw new AssertionError("Response is not JSON: " + e.getMessage(), e);
    }
  }

  private static void assertMatches(JsonNode node, String schema, String label) {
    String json = node.toString();
    assertThat(JsonSchemaValidator.matchesJsonSchemaInClasspath(schema).matches(json))
        .as(
            "%s matches %s: %s",
            label, schema, json.length() > 200 ? json.substring(0, 200) + "..." : json)
        .isTrue();
  }
}
