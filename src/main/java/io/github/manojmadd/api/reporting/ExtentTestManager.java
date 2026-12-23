package io.github.manojmadd.api.reporting;

import com.aventstack.extentreports.ExtentTest;

/**
 * The ExtentTest for the current thread. Parallel methods each log into their own node; a static
 * field would interleave steps from different tests.
 */
public final class ExtentTestManager {
  private static final ThreadLocal<ExtentTest> TEST = new ThreadLocal<>();

  private ExtentTestManager() {}

  public static void set(ExtentTest test) {
    TEST.set(test);
  }

  public static ExtentTest get() {
    return TEST.get();
  }

  public static boolean isActive() {
    return TEST.get() != null;
  }

  public static void remove() {
    TEST.remove();
  }
}
