package io.github.manojmadd.api.data;

import java.security.SecureRandom;

/**
 * Random passwords that satisfy the API's rules (length, upper, lower, digit, symbol). The API also
 * rejects passwords found in breach lists, so a fixed "Welcome01!" style value would fail at
 * registration; randomness keeps every registered user unique and acceptable.
 */
public final class Passwords {
  private static final SecureRandom RANDOM = new SecureRandom();
  private static final String LOWER = "abcdefghjkmnpqrstuvwxyz";
  private static final String UPPER = "ABCDEFGHJKLMNPQRSTUVWXYZ";
  private static final String DIGITS = "23456789";
  private static final String SYMBOLS = "!@#$%&*?";

  private Passwords() {}

  public static String strong() {
    StringBuilder sb = new StringBuilder();
    sb.append(pick(UPPER)).append(pick(LOWER)).append(pick(DIGITS)).append(pick(SYMBOLS));
    String all = LOWER + UPPER + DIGITS + SYMBOLS;
    for (int i = 0; i < 10; i++) {
      sb.append(pick(all));
    }
    return sb.toString();
  }

  private static char pick(String alphabet) {
    return alphabet.charAt(RANDOM.nextInt(alphabet.length()));
  }
}
