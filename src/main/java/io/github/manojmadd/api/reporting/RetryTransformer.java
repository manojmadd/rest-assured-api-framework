package io.github.manojmadd.api.reporting;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import org.testng.IAnnotationTransformer;
import org.testng.annotations.ITestAnnotation;

/** Attaches {@link RetryAnalyzer} to every @Test so no test class has to declare it. */
public class RetryTransformer implements IAnnotationTransformer {
  @SuppressWarnings("rawtypes")
  @Override
  public void transform(
      ITestAnnotation annotation, Class testClass, Constructor testConstructor, Method testMethod) {
    if (annotation.getRetryAnalyzerClass() == null
        || annotation.getRetryAnalyzerClass()
            == org.testng.internal.annotations.DisabledRetryAnalyzer.class) {
      annotation.setRetryAnalyzer(RetryAnalyzer.class);
    }
  }
}
