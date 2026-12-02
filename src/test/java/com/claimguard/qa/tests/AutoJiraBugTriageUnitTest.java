package com.claimguard.qa.tests;

import com.claimguard.qa.framework.ApiContextHolder.ApiSnapshot;
import com.claimguard.qa.framework.BaseApiTest;
import com.claimguard.qa.triage.GeminiBugTriageService;
import io.qameta.allure.Allure;
import io.qameta.allure.Description;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Severity;
import io.qameta.allure.SeverityLevel;
import org.testng.Assert;
import org.testng.annotations.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

@Epic("AI-Driven Failure Triage")
@Feature("Auto-Jira Bug Report Generation")
public class AutoJiraBugTriageUnitTest extends BaseApiTest {

    @Test(description = "GeminiBugTriageService generates structured Jira Markdown report for simulated 500/403 API failure")
    @Severity(SeverityLevel.CRITICAL)
    @Description("Validates AI/deterministic Jira bug report structure and saves a preview artifact attached to Allure")
    public void testAutoJiraReportGenerationAndPreviewArtifact() throws IOException {
        GeminiBugTriageService triageService = new GeminiBugTriageService();

        ApiSnapshot simulated500Snapshot = ApiSnapshot.of(
                "POST",
                "http://localhost:8086/api/v1/claims",
                500,
                "{\"policyId\":\"POL-1001\",\"claimType\":\"HOSPITALIZATION\",\"amountInr\":45000.00}",
                "{\"status\":500,\"error\":\"Internal Server Error\",\"message\":\"NullPointerException in settlement calculator\"}"
        );

        String report500 = triageService.generateJiraBugReport(
                "ClaimSubmissionSmokeTest.testCreateClaim",
                "Expected status code <201> but was <500>.",
                simulated500Snapshot
        );

        assertContainsRequiredJiraSections(report500);

        ApiSnapshot simulated403Snapshot = ApiSnapshot.of(
                "GET",
                "http://localhost:8086/api/v1/claims/CLM-1001",
                200,
                "",
                "{\"claimId\":\"CLM-1001\",\"userId\":\"USR-CUST-01\",\"amountInr\":45000.00}"
        );

        String report403 = triageService.generateJiraBugReport(
                "RbacAndBolaSecurityTest.testBolaUnauthorizedAccess",
                "Expected status code <403> (Forbidden) for cross-customer BOLA check, but was <200>.",
                simulated403Snapshot
        );

        assertContainsRequiredJiraSections(report403);

        String combinedPreview = report500 + System.lineSeparator() + "---" + System.lineSeparator() + report403;
        Path previewPath = Paths.get("target", "jira-bug-reports", "sample-jira-triage-preview.md");
        Files.createDirectories(previewPath.getParent());
        Files.writeString(previewPath, combinedPreview, StandardCharsets.UTF_8);

        Allure.addAttachment("Sample Auto-Jira Triage Preview", "text/markdown", combinedPreview, ".md");
        Assert.assertTrue(Files.exists(previewPath), "Preview report file should exist on disk");
    }

    private void assertContainsRequiredJiraSections(String report) {
        Assert.assertTrue(report.contains("Summary"), "Report missing Summary section");
        Assert.assertTrue(report.contains("Severity"), "Report missing Severity section");
        Assert.assertTrue(report.contains("Priority"), "Report missing Priority section");
        Assert.assertTrue(report.contains("Steps to Reproduce"), "Report missing Steps to Reproduce section");
        Assert.assertTrue(report.contains("Expected Result"), "Report missing Expected Result");
        Assert.assertTrue(report.contains("Actual Result"), "Report missing Actual Result");
    }
}
