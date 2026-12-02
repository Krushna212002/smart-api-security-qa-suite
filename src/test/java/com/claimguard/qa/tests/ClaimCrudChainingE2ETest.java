package com.claimguard.qa.tests;

import com.claimguard.qa.framework.BaseApiTest;
import com.claimguard.qa.models.ClaimDto;
import com.claimguard.qa.models.CreateClaimRequest;
import com.claimguard.qa.models.LoginResponse;
import com.claimguard.qa.models.PolicyDto;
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
import java.util.Arrays;

import static io.restassured.module.jsv.JsonSchemaValidator.matchesJsonSchemaInClasspath;

@Epic("ClaimGuard Core Business Flows")
@Feature("End-to-End Claim CRUD Chaining")
public class ClaimCrudChainingE2ETest extends BaseApiTest {

    @BeforeClass(alwaysRun = true)
    public void resetBaseline() {
        resetServerData();
    }

    @Test(description = "E2E API Chaining: Login -> Fetch Policy -> Create Claim -> Read -> Update -> Delete -> Verify 404")
    @Severity(SeverityLevel.BLOCKER)
    @Description("Validates full Claim CRUD lifecycle using Jackson POJOs and JSON Schema contracts")
    public void testFullClaimLifecycleChaining() {
        // 1. Login as Customer 1
        LoginResponse loginResponse = loginAsCustomer1();
        String token = loginResponse.getToken();
        Assert.assertNotNull(token);

        // 2. Fetch own policies and select ACTIVE policy
        PolicyDto[] policies = RestAssured.given()
                .spec(authSpec(token))
                .when()
                .get("/api/v1/policies")
                .then()
                .statusCode(200)
                .extract()
                .as(PolicyDto[].class);

        PolicyDto activePolicy = Arrays.stream(policies)
                .filter(p -> "ACTIVE".equals(p.getStatus()))
                .findFirst()
                .orElseThrow(() -> new AssertionError("No ACTIVE policy found for customer"));

        RestAssured.given()
                .spec(authSpec(token))
                .when()
                .get("/api/v1/policies/{policyId}", activePolicy.getPolicyId())
                .then()
                .statusCode(200)
                .body(matchesJsonSchemaInClasspath("schemas/policy-schema.json"));

        // 3. Create Claim -> extract claimId and validate schema
        ClaimDto createdClaim = RestAssured.given()
                .spec(authSpec(token))
                .body(new CreateClaimRequest(
                        activePolicy.getPolicyId(),
                        "DAYCARE_SURGERY",
                        new BigDecimal("64000.00"),
                        "Ruby Hall Clinic, Pune",
                        "Cataract phacoemulsification daycare procedure"
                ))
                .when()
                .post("/api/v1/claims")
                .then()
                .statusCode(201)
                .body(matchesJsonSchemaInClasspath("schemas/claim-schema.json"))
                .extract()
                .as(ClaimDto.class);

        String claimId = createdClaim.getClaimId();
        Assert.assertEquals(createdClaim.getStatus(), "SUBMITTED");
        Assert.assertEquals(createdClaim.getCurrency(), "INR");

        // 4. Read Claim
        ClaimDto fetchedClaim = RestAssured.given()
                .spec(authSpec(token))
                .when()
                .get("/api/v1/claims/{claimId}", claimId)
                .then()
                .statusCode(200)
                .body(matchesJsonSchemaInClasspath("schemas/claim-schema.json"))
                .extract()
                .as(ClaimDto.class);

        Assert.assertEquals(fetchedClaim.getClaimId(), claimId);
        Assert.assertEquals(fetchedClaim.getAmountInr().compareTo(new BigDecimal("64000.00")), 0);

        // 5. Update Claim amount and description
        ClaimDto updatedClaim = RestAssured.given()
                .spec(authSpec(token))
                .body(new UpdateClaimRequest(
                        new BigDecimal("72500.00"),
                        "Cataract procedure plus post-op lens package"
                ))
                .when()
                .put("/api/v1/claims/{claimId}", claimId)
                .then()
                .statusCode(200)
                .body(matchesJsonSchemaInClasspath("schemas/claim-schema.json"))
                .extract()
                .as(ClaimDto.class);

        Assert.assertEquals(updatedClaim.getAmountInr().compareTo(new BigDecimal("72500.00")), 0);
        Assert.assertEquals(updatedClaim.getDescription(), "Cataract procedure plus post-op lens package");

        // 6. Delete / Withdraw Claim
        String withdrawalStatus = RestAssured.given()
                .spec(authSpec(token))
                .when()
                .delete("/api/v1/claims/{claimId}", claimId)
                .then()
                .statusCode(200)
                .extract()
                .path("status");

        Assert.assertEquals(withdrawalStatus, "WITHDRAWN");

        // 7. Verify subsequent GET returns 404 matching error-response-schema.json
        RestAssured.given()
                .spec(authSpec(token))
                .when()
                .get("/api/v1/claims/{claimId}", claimId)
                .then()
                .statusCode(404)
                .body(matchesJsonSchemaInClasspath("schemas/error-response-schema.json"));
    }
}
