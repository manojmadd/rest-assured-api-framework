package io.github.manojmadd.api.data;

/**
 * Country + postcode + house number pairs the postcode lookup resolves. An invoice is only accepted
 * when its city and state are the ones the lookup returns for these inputs, so tests start from one
 * of these and let {@link AddressResolver} fill the rest.
 */
public enum KnownAddress {
  INDIA("IN", "400001", "1"),
  NETHERLANDS("NL", "1012JS", "1"),
  UNITED_STATES("US", "10118", "350"),
  UNITED_KINGDOM("GB", "SW1A1AA", "1");

  private final String country;
  private final String postcode;
  private final String houseNumber;

  KnownAddress(String country, String postcode, String houseNumber) {
    this.country = country;
    this.postcode = postcode;
    this.houseNumber = houseNumber;
  }

  public String country() {
    return country;
  }

  public String postcode() {
    return postcode;
  }

  public String houseNumber() {
    return houseNumber;
  }
}
