package za.co.bella.api;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import org.junit.jupiter.api.*;

import java.io.IOException;
import java.util.List;
import java.util.Map;

import static io.restassured.RestAssured.given;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Final Assessment - API Project.
 * Register -> admin approves -> admin makes the user an admin -> log in -> verify.
 * The tests run in order and share one generated user.
 */
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class UserLifecycleApiTest extends BaseApiTest {

    private TestUser user;
    private String userId;
    private String newUserToken;
    private String newUserRole;

    @BeforeAll
    void generateUser() {
        user = TestUser.generate();
        System.out.println("Test user for this run: " + user.email);
    }

    @Test
    @Order(1)
    @DisplayName("1. POST /register - register a new user (group: Do Not Use)")
    void registerNewUser() throws IOException {
        Response groups = given().get("/groups");
        expectStatus(groups, 200, "GET /groups");
        String groupId = findIdByName(new ObjectMapper().readTree(groups.asString()), "Do Not Use");
        assertNotNull(groupId, "Could not find the 'Do Not Use' group in: " + groups.asString());

        Response response = given()
                .contentType(ContentType.JSON)
                .body(Map.of(
                        "firstName", user.firstName,
                        "lastName", user.lastName,
                        "email", user.email,
                        "password", user.password,
                        "confirmPassword", user.password,
                        "groupId", groupId))
                .post("/register");
        expectStatus(response, 201, "POST /register");
    }

    @Test
    @Order(2)
    @DisplayName("2. POST /login - a user that is still pending cannot log in")
    void pendingUserCannotLogIn() {
        Response response = login(user.email, user.password);
        assertNotEquals(200, response.statusCode(),
                "A user waiting for approval should not be able to log in");
    }

    @Test
    @Order(3)
    @DisplayName("3. PUT /admin/users/{id}/approve - admin approves the new user")
    void adminApprovesUser() {
        String token = adminToken();

        // Find the new user's id (the id is needed for the approve and role calls)
        Response users = withToken(token)
                .queryParam("search", user.email)
                .queryParam("limit", 50)
                .get("/admin/users");
        expectStatus(users, 200, "GET /admin/users");
        userId = users.jsonPath().getString("data.users.find { it.Email == '" + user.email + "' }.Id");
        assertNotNull(userId, "The new user was not found in the admin user list: " + users.asString());

        Response response = withToken(token).put("/admin/users/{id}/approve", userId);
        expectStatus(response, 200, "PUT /admin/users/{id}/approve");
    }

    @Test
    @Order(4)
    @DisplayName("4. PUT /admin/users/{id}/role - admin makes the new user an admin")
    void adminMakesUserAdmin() {
        assertNotNull(userId, "The user id is missing - the approve step must pass first");
        Response response = withToken(adminToken())
                .contentType(ContentType.JSON)
                .body(Map.of("role", "admin"))
                .put("/admin/users/{id}/role", userId);
        expectStatus(response, 200, "PUT /admin/users/{id}/role");
    }

    @Test
    @Order(5)
    @DisplayName("5. POST /login - the new user logs in and receives a token")
    void newUserCanLogIn() {
        Response response = login(user.email, user.password);
        expectStatus(response, 200, "New user login");

        newUserToken = response.jsonPath().getString("data.token");
        newUserRole = response.jsonPath().getString("data.user.role");
        assertFalse(newUserToken == null || newUserToken.isBlank(), "Login returned no token");
        assertEquals(user.email, response.jsonPath().getString("data.user.email"));
    }

    @Test
    @Order(6)
    @DisplayName("6. Verify the new user has the admin role")
    void newUserHasAdminRole() {
        assertEquals("admin", newUserRole, "The login response should show the admin role");

        // Only admins may list users, so this proves the new token really has admin rights
        Response response = withToken(newUserToken).queryParam("limit", 1).get("/admin/users");
        expectStatus(response, 200, "GET /admin/users as the new admin");
    }

    /** Finds an object whose text values contain the given name and returns its id. */
    private static String findIdByName(JsonNode node, String name) {
        if (node.isObject()) {
            boolean nameMatches = false;
            for (JsonNode value : node) {
                if (value.isTextual() && value.asText().contains(name)) {
                    nameMatches = true;
                }
            }
            if (nameMatches) {
                for (String key : List.of("Id", "id", "ID")) {
                    if (node.hasNonNull(key)) {
                        return node.get(key).asText();
                    }
                }
            }
        }
        for (JsonNode child : node) {
            String found = findIdByName(child, name);
            if (found != null) {
                return found;
            }
        }
        return null;
    }
}
