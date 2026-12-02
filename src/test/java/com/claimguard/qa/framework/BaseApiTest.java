package com.claimguard.qa.framework;

import com.claimguard.api.ClaimGuardApiServer;
import com.claimguard.qa.framework.ApiContextHolder.ApiSnapshot;
import com.claimguard.qa.models.LoginRequest;
import com.claimguard.qa.models.LoginResponse;
import io.qameta.allure.restassured.AllureRestAssured;
import io.restassured.RestAssured;
import io.restassured.builder.RequestSpecBuilder;
import io.restassured.config.ObjectMapperConfig;
import io.restassured.config.RestAssuredConfig;
import io.restassured.filter.Filter;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;
import org.testng.annotations.AfterSuite;
import org.testng.annotations.BeforeSuite;

import java.io.IOException;
import java.util.Objects;

/**
 * Base TestNG fixture managing the embedded ClaimGuard API server lifecycle,
 * REST Assured specifications, Allure payload capture, and authentication helpers.
 */
public abstract class BaseApiTest {

    protected static final String ADMIN_EMAIL = "admin@claimguard.test";
    protected static final String ADMIN_PASS = "Admin@123";
    protected static final String CUSTOMER1_EMAIL = "atharva@claimguard.test";
    protected static final String CUSTOMER2_EMAIL = "snehal@claimguard.test";
    protected static final String CUSTOMER_PASS = "Policy@123";

    private static ClaimGuardApiServer apiServer;
    private static String baseUri;

    private static final Filter CONTEXT_CAPTURE_FILTER = (requestSpec, responseSpec, ctx) -> {
        Response response = ctx.next(requestSpec, responseSpec);
        Object rawBody = requestSpec.getBody();
        String reqBody = rawBody != null ? rawBody.toString() : "";
        String resBody = response.getBody() != null ? response.getBody().asString() : "";
        ApiContextHolder.set(ApiSnapshot.of(
                requestSpec.getMethod(),
                requestSpec.getURI(),
                response.getStatusCode(),
                reqBody,
                resBody
        ));
        return response;
    };

    @BeforeSuite(alwaysRun = true)
    public synchronized void startEmbeddedServer() throws IOException {
        if (apiServer == null) {
            int port = Integer.parseInt(System.getProperty("claimguard.port", String.valueOf(ClaimGuardApiServer.DEFAULT_PORT)));
            apiServer = new ClaimGuardApiServer(port);
            apiServer.start();
            baseUri = "http://localhost:" + apiServer.getPort();
            RestAssured.baseURI = baseUri;
            RestAssured.config = RestAssuredConfig.config()
                    .objectMapperConfig(ObjectMapperConfig.objectMapperConfig());
        }
    }

    @AfterSuite(alwaysRun = true)
    public synchronized void stopEmbeddedServer() {
        if (apiServer != null) {
            apiServer.stop();
            apiServer = null;
        }
        ApiContextHolder.clear();
    }

    protected static void resetServerData() {
        if (apiServer != null) {
            apiServer.resetStore();
        }
    }

    protected static String getBaseUri() {
        return baseUri;
    }

    protected RequestSpecification apiSpec() {
        return new RequestSpecBuilder()
                .setBaseUri(Objects.requireNonNull(baseUri, "API server not started"))
                .setContentType(ContentType.JSON)
                .setAccept(ContentType.JSON)
                .addFilter(new AllureRestAssured())
                .addFilter(CONTEXT_CAPTURE_FILTER)
                .build();
    }

    protected RequestSpecification authSpec(String bearerToken) {
        return apiSpec().header("Authorization", "Bearer " + bearerToken);
    }

    protected LoginResponse login(String email, String password) {
        return RestAssured.given()
                .spec(apiSpec())
                .body(new LoginRequest(email, password))
                .when()
                .post("/api/v1/auth/login")
                .then()
                .statusCode(200)
                .extract()
                .as(LoginResponse.class);
    }

    protected LoginResponse loginAsAdmin() {
        return login(ADMIN_EMAIL, ADMIN_PASS);
    }

    protected LoginResponse loginAsCustomer1() {
        return login(CUSTOMER1_EMAIL, CUSTOMER_PASS);
    }

    protected LoginResponse loginAsCustomer2() {
        return login(CUSTOMER2_EMAIL, CUSTOMER_PASS);
    }
}
