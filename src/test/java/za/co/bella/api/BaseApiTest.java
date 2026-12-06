package za.co.bella.api;

import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.TestInstance;

import java.util.Map;

import static io.restassured.RestAssured.given;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

/** Shared set-up and helpers for the API tests. */
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
public abstract class BaseApiTest {

    private String adminToken;

    @BeforeAll
    void configureRestAssured() {
        RestAssured.baseURI = "https://www.ndosiautomation.co.za";
        RestAssured.basePath = "/APIDEV";
    }

    /** POST /login with the given credentials (does not check the result). */
    protected Response login(String email, String password) {
        return given()
                .contentType(ContentType.JSON)
                .body(Map.of("email", email, "password", password))
                .post("/login");
    }

    /** A request that carries the login token, as the admin endpoints require. */
    protected RequestSpecification withToken(String token) {
        return given().header("Authorization", "Bearer " + token);
    }

    /** Logs in as the admin once and reuses the token. */
    protected String adminToken() {
        if (adminToken == null) {
            Response response = login(env("ADMIN_EMAIL"), env("ADMIN_PASSWORD"));
            expectStatus(response, 200, "Admin login");
            adminToken = response.jsonPath().getString("data.token");
            assertFalse(adminToken == null || adminToken.isBlank(), "Admin login returned no token");
        }
        return adminToken;
    }

    protected static void expectStatus(Response response, int expected, String what) {
        assertEquals(expected, response.statusCode(), () -> what + " failed. Response: " + response.asString());
    }

    // Admin login details come from environment variables (GitHub Secrets in the pipeline),
    // never from the source code.
    protected static String env(String name) {
        String value = System.getenv(name);
        if (value == null || value.isBlank()) {
            throw new IllegalStateException("Set the " + name + " environment variable before running the tests.");
        }
        return value;
    }
}
