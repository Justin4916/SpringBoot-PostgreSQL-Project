package org.example.springbootpractice;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Checks that bad input gets a clear 400 and errors come back as consistent JSON.
 */
@SpringBootTest
@AutoConfigureMockMvc
class ValidationAndErrorTests {

    @Autowired
    private MockMvc mockMvc;

    // ---------- register ----------

    @Test
    void register_withValidData_succeeds() throws Exception {
        String username = uniqueName();
        mockMvc.perform(register(username, username + "@example.com", 20, "password123"))
                .andExpect(status().isOk());
    }

    @Test
    void register_withBlankFields_returns400WithEachField() throws Exception {
        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Validation failed"))
                .andExpect(jsonPath("$.fieldErrors.username").value("Username is required"))
                .andExpect(jsonPath("$.fieldErrors.email").value("Email is required"))
                .andExpect(jsonPath("$.fieldErrors.age").value("Age is required"))
                .andExpect(jsonPath("$.fieldErrors.password").value("Password is required"));
    }

    @Test
    void register_withBadEmail_returns400() throws Exception {
        mockMvc.perform(register(uniqueName(), "not-an-email", 20, "password123"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.email").value("Email must be valid"));
    }

    @Test
    void register_withShortPassword_returns400() throws Exception {
        mockMvc.perform(register(uniqueName(), "short@example.com", 20, "abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.password").value("Password must be 8-100 characters"));
    }

    @Test
    void register_withAgeOutOfRange_returns400() throws Exception {
        mockMvc.perform(register(uniqueName(), "young@example.com", 5, "password123"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.age").value("Age must be at least 13"));
    }

    @Test
    void register_withMalformedJson_returns400() throws Exception {
        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{not json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Request body is missing or malformed"));
    }

    // ---------- login ----------

    @Test
    void login_withWrongPassword_returns401() throws Exception {
        String username = uniqueName();
        mockMvc.perform(register(username, username + "@example.com", 20, "password123"))
                .andExpect(status().isOk());

        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"%s","password":"wrong-password"}
                                """.formatted(username)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Invalid username or password"));
    }

    @Test
    void login_withUnknownUser_returns401() throws Exception {
        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"nobody-%s","password":"password123"}
                                """.formatted(UUID.randomUUID())))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void login_withBlankFields_returns400() throws Exception {
        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"\",\"password\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.username").exists())
                .andExpect(jsonPath("$.fieldErrors.password").exists());
    }

    // ---------- posts and users ----------

    @Test
    void createPost_withBlankTitle_returns400() throws Exception {
        String token = registerAndGetToken();

        mockMvc.perform(post("/posts")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"\",\"content\":\"Body\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.title").value("Title is required"));
    }

    @Test
    void forbiddenError_hasJsonBodyWithMessage() throws Exception {
        String aliceToken = registerAndGetToken();
        String bobToken = registerAndGetToken();

        String created = mockMvc.perform(post("/posts")
                        .header("Authorization", "Bearer " + aliceToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Mine\",\"content\":\"Body\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        Number postId = JsonPath.read(created, "$.id");

        mockMvc.perform(delete("/posts/" + postId)
                        .header("Authorization", "Bearer " + bobToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.message").value("You can only modify your own posts"));
    }

    // ---------- conflicts, not found, bad ids ----------

    @Test
    void register_withTakenUsername_returns409Json() throws Exception {
        String username = uniqueName();
        mockMvc.perform(register(username, username + "@example.com", 20, "password123"))
                .andExpect(status().isOk());

        mockMvc.perform(register(username, "different-" + username + "@example.com", 20, "password123"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.error").value("Conflict"))
                .andExpect(jsonPath("$.message").value("Username already exists"));
    }

    @Test
    void register_withTakenEmail_returns409Json() throws Exception {
        String username = uniqueName();
        String email = username + "@example.com";
        mockMvc.perform(register(username, email, 20, "password123"))
                .andExpect(status().isOk());

        mockMvc.perform(register(uniqueName(), email, 20, "password123"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Email already exists"));
    }

    @Test
    void missingPost_returns404Json() throws Exception {
        String token = registerAndGetToken();

        mockMvc.perform(get("/posts/999999").header("Authorization", "Bearer " + token))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("Post not found"));

        mockMvc.perform(delete("/posts/999999").header("Authorization", "Bearer " + token))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Post not found"));
    }

    @Test
    void missingUser_returns404Json() throws Exception {
        String token = registerAndGetToken();

        mockMvc.perform(get("/users/999999").header("Authorization", "Bearer " + token))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("User not found"));

        mockMvc.perform(get("/users/999999/posts").header("Authorization", "Bearer " + token))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("User not found"));
    }

    @Test
    void nonNumericId_returns400Json() throws Exception {
        String token = registerAndGetToken();

        mockMvc.perform(get("/posts/abc").header("Authorization", "Bearer " + token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Invalid value for 'id'"));
    }

    @Test
    void noToken_returns401Json() throws Exception {
        mockMvc.perform(get("/posts"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.message").value("Authentication required"));
    }

    @Test
    void invalidToken_returns401Json() throws Exception {
        mockMvc.perform(get("/posts").header("Authorization", "Bearer not.a.real.token"))
                .andExpect(status().isUnauthorized());
    }

    // ---------- helpers ----------

    private static String uniqueName() {
        return "user-" + UUID.randomUUID().toString().substring(0, 8);
    }

    private static org.springframework.test.web.servlet.RequestBuilder register(
            String username, String email, int age, String password) {
        return post("/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"username":"%s","email":"%s","age":%d,"password":"%s"}
                        """.formatted(username, email, age, password));
    }

    private String registerAndGetToken() throws Exception {
        String username = uniqueName();
        String body = mockMvc.perform(register(username, username + "@example.com", 20, "password123"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.token");
    }
}
