package io.github.manojmadd.api.reporting;

import com.aventstack.extentreports.ExtentTest;
import com.aventstack.extentreports.Status;
import com.aventstack.extentreports.markuputils.CodeLanguage;
import com.aventstack.extentreports.markuputils.MarkupHelper;
import java.util.Arrays;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.testng.ITestContext;
import org.testng.ITestListener;
import org.testng.ITestResult;

/**
 * Bridges TestNG events to the Extent report. On failure the last HTTP exchanges of the thread are
 * attached, so the report answers "what did the API actually return?" without a re-run.
 */
public class TestListener implements ITestListener {
  private static final Logger LOG = LogManager.getLogger(TestListener.class);

  @Override
  public void onTestStart(ITestResult result) {
    ApiCallLog.clear();
    String name = result.getMethod().getMethodName();
    String description = result.getMethod().getDescription();
    ExtentTest test =
        ExtentManager.get()
            .createTest(
                result.getTestClass().getRealClass().getSimpleName() + "." + name,
                description == null ? "" : description);
    test.assignCategory(result.getMethod().getGroups());
    Object[] params = result.getParameters();
    if (params.length > 0) {
      test.info("Parameters: " + Arrays.toString(params));
    }
    ExtentTestManager.set(test);
  }

  @Override
  public void onTestSuccess(ITestResult result) {
    ExtentTestManager.get().pass("Passed");
    ExtentTestManager.remove();
  }

  @Override
  public void onTestFailure(ITestResult result) {
    ExtentTest test = ExtentTestManager.get();
    Throwable error = result.getThrowable();
    ApiCallLog.Entry last = ApiCallLog.last();
    if (last != null) {
      LOG.warn("{} failed after {}", result.getMethod().getMethodName(), last.title());
    }
    for (ApiCallLog.Entry entry : ApiCallLog.recent()) {
      test.info("<b>" + entry.title() + "</b>");
      test.info(MarkupHelper.createCodeBlock(entry.request(), CodeLanguage.JSON));
      test.info(MarkupHelper.createCodeBlock(entry.response(), CodeLanguage.JSON));
    }
    test.fail(error);
    ExtentTestManager.remove();
  }

  @Override
  public void onTestSkipped(ITestResult result) {
    ExtentTest test = ExtentTestManager.get();
    if (test == null) {
      // skipped before onTestStart (e.g. a failed @BeforeClass); still record it
      test = ExtentManager.get().createTest(result.getMethod().getMethodName());
    }
    if (result.wasRetried()) {
      test.log(Status.WARNING, "Failed, retrying (flaky)");
      if (result.getThrowable() != null) {
        test.log(Status.WARNING, result.getThrowable().getMessage());
      }
    } else {
      test.skip(result.getThrowable() == null ? "Skipped" : result.getThrowable().getMessage());
    }
    ExtentTestManager.remove();
  }

  @Override
  public void onStart(ITestContext context) {
    LOG.info("Test context '{}' starting", context.getName());
  }

  @Override
  public void onFinish(ITestContext context) {
    LOG.info(
        "Test context '{}' finished: passed={} failed={} skipped={}",
        context.getName(),
        context.getPassedTests().size(),
        context.getFailedTests().size(),
        context.getSkippedTests().size());
    ExtentManager.flush();
  }
}
