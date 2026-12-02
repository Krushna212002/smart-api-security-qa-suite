package com.claimguard.qa.tests;

import com.claimguard.api.JwtUtil;
import com.claimguard.qa.framework.BaseApiTest;
import com.claimguard.qa.models.LoginRequest;
import com.claimguard.qa.models.LoginResponse;
import io.qameta.allure.Description;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Severity;
import io.qameta.allure.SeverityLevel;
import io.restassured.RestAssured;
import org.testng.Assert;
import org.testng.annotations.Test;

import static io.restassured.module.jsv.JsonSchemaValidator.matchesJsonSchemaInClasspath;

@Epic("ClaimGuard API Security")
@Feature("Authentication & JWT Token Integrity")
public class AuthAndTokenSecurityTest extends BaseApiTest {

    @Test(description = "Valid Admin login issues Bearer JWT and matches login-response-schema.json")
    @Severity(SeverityLevel.BLOCKER)
    @Description("Verifies Admin authentication, JWT structure, and JSON schema compliance")
    public void testValidAdminLoginAndSchema() {
        LoginResponse response = RestAssured.given()
                .spec(apiSpec())
                .body(new LoginRequest(ADMIN_EMAIL, ADMIN_PASS))
                .when()
                .post("/api/v1/auth/login")
                .then()
                .statusCode(200)
                .body(matchesJsonSchemaInClasspath("schemas/login-response-schema.json"))
                .extract()
                .as(LoginResponse.class);

        Assert.assertNotNull(response.getToken(), "JWT token should not be null");
        Assert.assertEquals(response.getTokenType(), "Bearer");
        Assert.assertEquals(response.getUser().getRole(), "ADMIN");
        Assert.assertEquals(response.getUser().getName(), "Omkar Pendharkar");
    }

    @Test(description = "Valid Customer login issues Bearer JWT and matches login-response-schema.json")
    @Severity(SeverityLevel.BLOCKER)
    public void testValidCustomerLoginAndSchema() {
        LoginResponse response = RestAssured.given()
                .spec(apiSpec())
                .body(new LoginRequest(CUSTOMER1_EMAIL, CUSTOMER_PASS))
                .when()
                .post("/api/v1/auth/login")
                .then()
                .statusCode(200)
                .body(matchesJsonSchemaInClasspath("schemas/login-response-schema.json"))
                .extract()
                .as(LoginResponse.class);

        Assert.assertEquals(response.getUser().getRole(), "CUSTOMER");
        Assert.assertEquals(response.getUser().getName(), "Atharva Kulkarni");
    }

    @Test(description = "Invalid password returns 401 Unauthorized matching error schema")
    @Severity(SeverityLevel.CRITICAL)
    public void testInvalidPasswordReturns401() {
        RestAssured.given()
                .spec(apiSpec())
                .body(new LoginRequest(CUSTOMER1_EMAIL, "WrongPass@999"))
                .when()
                .post("/api/v1/auth/login")
                .then()
                .statusCode(401)
                .body(matchesJsonSchemaInClasspath("schemas/error-response-schema.json"));
    }

    @Test(description = "Missing Authorization header returns 401 Unauthorized")
    @Severity(SeverityLevel.CRITICAL)
    public void testMissingAuthorizationHeaderReturns401() {
        RestAssured.given()
                .spec(apiSpec())
                .when()
                .get("/api/v1/policies")
                .then()
                .statusCode(401)
                .body(matchesJsonSchemaInClasspath("schemas/error-response-schema.json"));
    }

    @Test(description = "Malformed JWT returns 401 Unauthorized")
    @Severity(SeverityLevel.CRITICAL)
    public void testMalformedJwtReturns401() {
        RestAssured.given()
                .spec(authSpec("malformed.jwt.payload.extra"))
                .when()
                .get("/api/v1/claims")
                .then()
                .statusCode(401)
                .body(matchesJsonSchemaInClasspath("schemas/error-response-schema.json"));
    }

    @Test(description = "Tampered JWT signature returns 401 Unauthorized")
    @Severity(SeverityLevel.CRITICAL)
    public void testTamperedJwtSignatureReturns401() {
        String validToken = loginAsCustomer1().getToken();
        char lastChar = validToken.charAt(validToken.length() - 1);
        char flipped = (lastChar == 'A') ? 'B' : 'A';
        String tamperedToken = validToken.substring(0, validToken.length() - 1) + flipped;

        RestAssured.given()
                .spec(authSpec(tamperedToken))
                .when()
                .get("/api/v1/policies")
                .then()
                .statusCode(401)
                .body(matchesJsonSchemaInClasspath("schemas/error-response-schema.json"));
    }

    @Test(description = "Expired JWT token returns 401 Unauthorized")
    @Severity(SeverityLevel.CRITICAL)
    public void testExpiredJwtTokenReturns401() {
        String expiredToken = JwtUtil.generateToken(
                "USR-CUST-01",
                "Atharva Kulkarni",
                CUSTOMER1_EMAIL,
                "CUSTOMER",
                -120L
        );

        String message = RestAssured.given()
                .spec(authSpec(expiredToken))
                .when()
                .get("/api/v1/claims")
                .then()
                .statusCode(401)
                .body(matchesJsonSchemaInClasspath("schemas/error-response-schema.json"))
                .extract()
                .path("message");

        Assert.assertTrue(message.toLowerCase().contains("expired"),
                "Expected expiration message, got: " + message);
    }
}
