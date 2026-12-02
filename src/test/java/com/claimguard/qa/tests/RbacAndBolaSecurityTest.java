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
import org.testng.Assert;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

import java.math.BigDecimal;

import static io.restassured.module.jsv.JsonSchemaValidator.matchesJsonSchemaInClasspath;

@Epic("ClaimGuard API Security")
@Feature("RBAC & BOLA/IDOR Authorization Controls")
public class RbacAndBolaSecurityTest extends BaseApiTest {

    private String customer1Token;
    private String customer2Token;
    private String adminToken;
    private String customer1ClaimId;

    @BeforeClass(alwaysRun = true)
    public void setupTokensAndBaselineClaim() {
        resetServerData();
        customer1Token = loginAsCustomer1().getToken();
        customer2Token = loginAsCustomer2().getToken();
        adminToken = loginAsAdmin().getToken();

        ClaimDto created = RestAssured.given()
                .spec(authSpec(customer1Token))
                .body(new CreateClaimRequest(
                        "POL-1001",
                        "HOSPITALIZATION",
                        new BigDecimal("42500.00"),
                        "Deenanath Mangeshkar Hospital, Pune",
                        "Orthopedic knee arthroscopy procedure"
                ))
                .when()
                .post("/api/v1/claims")
                .then()
                .statusCode(201)
                .body(matchesJsonSchemaInClasspath("schemas/claim-schema.json"))
                .extract()
                .as(ClaimDto.class);

        customer1ClaimId = created.getClaimId();
        Assert.assertNotNull(customer1ClaimId);
    }

    @Test(priority = 1, description = "BOLA/IDOR: Customer 2 cannot GET Customer 1's claim (403 Forbidden)")
    @Severity(SeverityLevel.CRITICAL)
    @Description("Ensures strict object-level authorization prevents horizontal claim read")
    public void testBolaPreventReadOtherCustomerClaim() {
        RestAssured.given()
                .spec(authSpec(customer2Token))
                .when()
                .get("/api/v1/claims/{claimId}", customer1ClaimId)
                .then()
                .statusCode(403)
                .body(matchesJsonSchemaInClasspath("schemas/error-response-schema.json"));
    }

    @Test(priority = 2, description = "BOLA/IDOR: Customer 2 cannot PUT Customer 1's claim (403 Forbidden)")
    @Severity(SeverityLevel.CRITICAL)
    public void testBolaPreventUpdateOtherCustomerClaim() {
        RestAssured.given()
                .spec(authSpec(customer2Token))
                .body(new UpdateClaimRequest(new BigDecimal("1000.00"), "Unauthorized modification attempt"))
                .when()
                .put("/api/v1/claims/{claimId}", customer1ClaimId)
                .then()
                .statusCode(403)
                .body(matchesJsonSchemaInClasspath("schemas/error-response-schema.json"));
    }

    @Test(priority = 3, description = "BOLA/IDOR: Customer 2 cannot DELETE Customer 1's claim (403 Forbidden)")
    @Severity(SeverityLevel.CRITICAL)
    public void testBolaPreventDeleteOtherCustomerClaim() {
        RestAssured.given()
                .spec(authSpec(customer2Token))
                .when()
                .delete("/api/v1/claims/{claimId}", customer1ClaimId)
                .then()
                .statusCode(403)
                .body(matchesJsonSchemaInClasspath("schemas/error-response-schema.json"));
    }

    @Test(priority = 4, description = "BOLA/IDOR: Customer 2 cannot read or file claim against Customer 1's policy (403 Forbidden)")
    @Severity(SeverityLevel.CRITICAL)
    public void testBolaPreventPolicyAndCrossPolicyClaimCreation() {
        RestAssured.given()
                .spec(authSpec(customer2Token))
                .when()
                .get("/api/v1/policies/POL-1001")
                .then()
                .statusCode(403)
                .body(matchesJsonSchemaInClasspath("schemas/error-response-schema.json"));

        RestAssured.given()
                .spec(authSpec(customer2Token))
                .body(new CreateClaimRequest(
                        "POL-1001",
                        "PHARMACY",
                        new BigDecimal("5000.00"),
                        "Apollo Pharmacy",
                        "Cross-customer policy spoofing attempt"
                ))
                .when()
                .post("/api/v1/claims")
                .then()
                .statusCode(403)
                .body(matchesJsonSchemaInClasspath("schemas/error-response-schema.json"));
    }

    @Test(priority = 5, description = "RBAC: Customer cannot approve own claim via PATCH /decision (403 Forbidden)")
    @Severity(SeverityLevel.CRITICAL)
    public void testRbacCustomerCannotDecideClaim() {
        RestAssured.given()
                .spec(authSpec(customer1Token))
                .body(new ClaimDecisionRequest("APPROVED", "Self-approval privilege escalation attempt"))
                .when()
                .patch("/api/v1/claims/{claimId}/decision", customer1ClaimId)
                .then()
                .statusCode(403)
                .body(matchesJsonSchemaInClasspath("schemas/error-response-schema.json"));
    }

    @Test(priority = 6, description = "RBAC: Admin can approve Customer 1's claim via PATCH /decision (200 OK)")
    @Severity(SeverityLevel.BLOCKER)
    public void testRbacAdminApprovesClaimSuccessfully() {
        ClaimDto approved = RestAssured.given()
                .spec(authSpec(adminToken))
                .body(new ClaimDecisionRequest("APPROVED", "Verified hospital discharge summary and bills"))
                .when()
                .patch("/api/v1/claims/{claimId}/decision", customer1ClaimId)
                .then()
                .statusCode(200)
                .body(matchesJsonSchemaInClasspath("schemas/claim-schema.json"))
                .extract()
                .as(ClaimDto.class);

        Assert.assertEquals(approved.getStatus(), "APPROVED");
        Assert.assertEquals(approved.getReviewerNotes(), "Verified hospital discharge summary and bills");
    }
}
