package com.claimguard.qa.triage;

import com.claimguard.qa.framework.ApiContextHolder;
import com.claimguard.qa.framework.ApiContextHolder.ApiSnapshot;
import io.qameta.allure.Allure;
import org.testng.ISuite;
import org.testng.ISuiteListener;
import org.testng.ITestListener;
import org.testng.ITestResult;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.time.Instant;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * TestNG listener that automatically triages test failures into Jira-ready Markdown bug reports
 * via GeminiBugTriageService, attaches them to Allure, and publishes CI step summaries.
 */
public class AutoJiraBugListener implements ITestListener, ISuiteListener {

    private static final Path REPORT_DIR = Paths.get("target", "jira-bug-reports");

    private final GeminiBugTriageService triageService = new GeminiBugTriageService();
    private final AtomicInteger passedCount = new AtomicInteger();
    private final AtomicInteger failedCount = new AtomicInteger();
    private final AtomicInteger skippedCount = new AtomicInteger();
    private final Queue<String> generatedReports = new ConcurrentLinkedQueue<>();

    @Override
    public void onTestStart(ITestResult result) {
        ApiContextHolder.clear();
    }

    @Override
    public void onTestSuccess(ITestResult result) {
        passedCount.incrementAndGet();
        ApiContextHolder.clear();
    }

    @Override
    public void onTestSkipped(ITestResult result) {
        skippedCount.incrementAndGet();
        ApiContextHolder.clear();
    }

    @Override
    public void onTestFailure(ITestResult result) {
        failedCount.incrementAndGet();
        String testName = result.getTestClass().getRealClass().getSimpleName() + "." + result.getMethod().getMethodName();
        ApiSnapshot snapshot = ApiContextHolder.get();

        String markdownReport = triageService.generateJiraBugReport(testName, result.getThrowable(), snapshot);
        String fileName = sanitizeFileName(testName) + "-" + Instant.now().toEpochMilli() + ".md";
        Path reportPath = REPORT_DIR.resolve(fileName);

        writeFileQuietly(reportPath, markdownReport, false);
        generatedReports.add(reportPath.toString());

        Allure.addAttachment("Auto-Jira Bug Report - " + testName, "text/markdown", markdownReport, ".md");
        appendToGithubStepSummary(markdownReport + System.lineSeparator() + "---" + System.lineSeparator());
        ApiContextHolder.clear();
    }

    @Override
    public void onFinish(ISuite suite) {
        int passed = passedCount.get();
        int failed = failedCount.get();
        int skipped = skippedCount.get();
        int total = passed + failed + skipped;

        String triageMode = (System.getenv("GEMINI_API_KEY") != null && !System.getenv("GEMINI_API_KEY").isBlank())
                ? "Gemini Live AI + Deterministic Fallback"
                : "Deterministic Offline Fallback (`GEMINI_API_KEY` not set)";

        String summary = """
                ## ClaimGuard QA Suite Execution & Auto-Jira Triage Summary
                - **Suite:** `%s`
                - **Total Executed:** %d | **Passed:** %d | **Failed:** %d | **Skipped:** %d
                - **Auto-Jira Bug Reports Generated on Failures:** %d
                - **Triage Engine Mode:** %s
                - **Report Directory:** `target/jira-bug-reports/`
                """.formatted(suite.getName(), total, passed, failed, skipped, generatedReports.size(), triageMode);

        writeFileQuietly(REPORT_DIR.resolve("suite-triage-summary.md"), summary, false);
        appendToGithubStepSummary(summary);
    }

    private void appendToGithubStepSummary(String content) {
        String stepSummaryPath = System.getenv("GITHUB_STEP_SUMMARY");
        if (stepSummaryPath == null || stepSummaryPath.isBlank()) {
            return;
        }
        writeFileQuietly(Paths.get(stepSummaryPath), content + System.lineSeparator(), true);
    }

    private void writeFileQuietly(Path path, String content, boolean append) {
        try {
            Path parent = path.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            if (append) {
                Files.writeString(path, content, StandardCharsets.UTF_8,
                        StandardOpenOption.CREATE, StandardOpenOption.APPEND);
            } else {
                Files.writeString(path, content, StandardCharsets.UTF_8,
                        StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
            }
        } catch (IOException ignored) {
            // Do not mask primary test assertion status if filesystem write fails
        }
    }

    private String sanitizeFileName(String name) {
        return name.replaceAll("[^a-zA-Z0-9._-]", "_");
    }
}
