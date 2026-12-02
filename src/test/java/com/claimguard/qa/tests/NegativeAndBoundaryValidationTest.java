package com.claimguard.qa.tests;

import com.claimguard.qa.framework.BaseApiTest;
import com.claimguard.qa.models.ClaimDecisionRequest;
import com.claimguard.qa.models.ClaimDto;
import com.claimguard.qa.models.CreateClaimRequest;
import com.claimguard.qa.models.UpdateClaimRequest;
import io.qameta.allure.Description;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Severity;
import io.qameta.allure.SeverityLevel;
import io.restassured.RestAssured;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

import java.math.BigDecimal;

import static io.restassured.module.jsv.JsonSchemaValidator.matchesJsonSchemaInClasspath;

@Epic("ClaimGuard Input & Business Validation")
@Feature("Boundary, Negative & State Transition Checks")
public class NegativeAndBoundaryValidationTest extends BaseApiTest {

    private String customer1Token;
    private String adminToken;

    @BeforeClass(alwaysRun = true)
    public void initTokens() {
        resetServerData();
        customer1Token = loginAsCustomer1().getToken();
        adminToken = loginAsAdmin().getToken();
    }

    @DataProvider(name = "invalidClaimAmounts")
    public Object[][] invalidClaimAmounts() {
        return new Object[][]{
                {"Zero amount", new BigDecimal("0.00")},
                {"Negative amount", new BigDecimal("-1500.00")},
                {"Exceeds coverage limit (500000.00)", new BigDecimal("500000.01")}
        };
    }

    @Test(dataProvider = "invalidClaimAmounts", description = "Invalid INR claim amounts return 400 Bad Request matching error schema")
    @Severity(SeverityLevel.NORMAL)
    @Description("Boundary testing for zero, negative, and over-coverage-limit claim amounts")
    public void testInvalidClaimAmountsReturn400(String scenario, BigDecimal amountInr) {
        RestAssured.given()
                .spec(authSpec(customer1Token))
                .body(new CreateClaimRequest(
                        "POL-1001",
                        "HOSPITALIZATION",
                        amountInr,
                        "Kokilaben Hospital, Mumbai",
                        "Boundary test case: " + scenario
                ))
                .when()
                .post("/api/v1/claims")
                .then()
                .statusCode(400)
                .body(matchesJsonSchemaInClasspath("schemas/error-response-schema.json"));
    }

    @Test(description = "Nonexistent policyId returns 404 Not Found matching error schema")
    @Severity(SeverityLevel.NORMAL)
    public void testNonexistentPolicyReturns404() {
        RestAssured.given()
                .spec(authSpec(customer1Token))
                .when()
                .get("/api/v1/policies/POL-999999")
                .then()
                .statusCode(404)
                .body(matchesJsonSchemaInClasspath("schemas/error-response-schema.json"));
    }

    @Test(description = "Nonexistent claimId returns 404 Not Found matching error schema")
    @Severity(SeverityLevel.NORMAL)
    public void testNonexistentClaimReturns404() {
        RestAssured.given()
                .spec(authSpec(customer1Token))
                .when()
                .get("/api/v1/claims/CLM-999999")
                .then()
                .statusCode(404)
                .body(matchesJsonSchemaInClasspath("schemas/error-response-schema.json"));
    }

    @Test(description = "Filing claim against LAPSED policy returns 409 Conflict")
    @Severity(SeverityLevel.NORMAL)
    public void testClaimAgainstLapsedPolicyReturns409() {
        RestAssured.given()
                .spec(authSpec(customer1Token))
                .body(new CreateClaimRequest(
                        "POL-1099",
                        "DIAGNOSTICS",
                        new BigDecimal("12000.00"),
                        "Manipal Hospital",
                        "Claim filed against lapsed policy"
                ))
                .when()
                .post("/api/v1/claims")
                .then()
                .statusCode(409)
                .body(matchesJsonSchemaInClasspath("schemas/error-response-schema.json"));
    }

    @Test(description = "Updating an already-approved claim returns 409 Conflict matching error schema")
    @Severity(SeverityLevel.CRITICAL)
    public void testEditingApprovedClaimReturns409() {
        ClaimDto created = RestAssured.given()
                .spec(authSpec(customer1Token))
                .body(new CreateClaimRequest(
                        "POL-1001",
                        "DIAGNOSTICS",
                        new BigDecimal("14500.00"),
                        "Nanavati Max Hospital, Mumbai",
                        "CT scan and pathology panel"
                ))
                .when()
                .post("/api/v1/claims")
                .then()
                .statusCode(201)
                .extract()
                .as(ClaimDto.class);

        RestAssured.given()
                .spec(authSpec(adminToken))
                .body(new ClaimDecisionRequest("APPROVED", "Approved for settlement"))
                .when()
                .patch("/api/v1/claims/{claimId}/decision", created.getClaimId())
                .then()
                .statusCode(200);

        RestAssured.given()
                .spec(authSpec(customer1Token))
                .body(new UpdateClaimRequest(new BigDecimal("20000.00"), "Post-approval edit attempt"))
                .when()
                .put("/api/v1/claims/{claimId}", created.getClaimId())
                .then()
                .statusCode(409)
                .body(matchesJsonSchemaInClasspath("schemas/error-response-schema.json"));
    }
}
