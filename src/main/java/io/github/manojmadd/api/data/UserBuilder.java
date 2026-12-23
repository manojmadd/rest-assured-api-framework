package io.github.manojmadd.api.data;

import io.github.manojmadd.api.models.Address;
import io.github.manojmadd.api.models.UserRequest;
import java.util.UUID;
import net.datafaker.Faker;

/**
 * Fluent factory for registration payloads. Defaults are valid, so a test changes only the field it
 * is about. Emails are unique per call because the API refuses duplicates and never resets within
 * the hour.
 */
public final class UserBuilder {
  private static final Faker FAKER = new Faker();

  private String firstName = FAKER.name().firstName();
  private String lastName = FAKER.name().lastName();
  private Address address = AddressResolver.resolve(KnownAddress.INDIA);
  private String phone = "0987654321";
  private String dob = "1990-05-15";
  private String password = Passwords.strong();
  private String email = uniqueEmail();

  public static UserBuilder aUser() {
    return new UserBuilder();
  }

  public static String uniqueEmail() {
    return "api.user." + UUID.randomUUID().toString().substring(0, 8) + "@example.com";
  }

  public UserBuilder firstName(String v) {
    this.firstName = v;
    return this;
  }

  public UserBuilder lastName(String v) {
    this.lastName = v;
    return this;
  }

  public UserBuilder address(Address v) {
    this.address = v;
    return this;
  }

  public UserBuilder phone(String v) {
    this.phone = v;
    return this;
  }

  public UserBuilder dob(String v) {
    this.dob = v;
    return this;
  }

  public UserBuilder password(String v) {
    this.password = v;
    return this;
  }

  public UserBuilder email(String v) {
    this.email = v;
    return this;
  }

  public String password() {
    return password;
  }

  public String email() {
    return email;
  }

  public UserRequest build() {
    return new UserRequest(firstName, lastName, address, phone, dob, password, email);
  }
}
