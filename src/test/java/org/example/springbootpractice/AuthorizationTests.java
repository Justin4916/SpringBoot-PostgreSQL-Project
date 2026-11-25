package org.example.springbootpractice;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * End-to-end checks that users can only change their own posts and accounts.
 * Runs against an in-memory H2 database (see src/test/resources/application.properties).
 */
@SpringBootTest
@AutoConfigureMockMvc
class AuthorizationTests {

    @Autowired
    private MockMvc mockMvc;

    // Two fresh users per test: alice owns things, bob tries to touch them
    private TestUser alice;
    private TestUser bob;

    private record TestUser(Long id, String username, String email, String token) {}

    @BeforeEach
    void registerUsers() throws Exception {
        alice = register("alice");
        bob = register("bob");
    }

    // ---------- posts ----------

    @Test
    void createPost_requiresLogin() throws Exception {
        mockMvc.perform(post("/posts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(postJson("Hi", "No token")))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.message").value("Authentication required"));
    }

    @Test
    void createPost_isAuthoredByLoggedInUser() throws Exception {
        mockMvc.perform(post("/posts")
                        .header("Authorization", bearer(alice))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(postJson("Hello", "World")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userId").value(alice.id()))
                .andExpect(jsonPath("$.username").value(alice.username()));
    }

    @Test
    void oldPostAsAnyUserRoute_isGone() throws Exception {
        // Bob used to be able to post as Alice via /users/{aliceId}/posts
        mockMvc.perform(post("/users/" + alice.id() + "/posts")
                        .header("Authorization", bearer(bob))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(postJson("Fake", "Pretending to be alice")))
                .andExpect(status().is4xxClientError());

        mockMvc.perform(get("/users/" + alice.id() + "/posts")
                        .header("Authorization", bearer(alice)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void author_canUpdateAndDeleteOwnPost() throws Exception {
        long postId = createPost(alice);

        mockMvc.perform(put("/posts/" + postId)
                        .header("Authorization", bearer(alice))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(postJson("Edited", "New content")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Edited"));

        mockMvc.perform(delete("/posts/" + postId)
                        .header("Authorization", bearer(alice)))
                .andExpect(status().isNoContent());
    }

    @Test
    void otherUser_cannotUpdatePost() throws Exception {
        long postId = createPost(alice);

        mockMvc.perform(put("/posts/" + postId)
                        .header("Authorization", bearer(bob))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(postJson("Hacked", "By bob")))
                .andExpect(status().isForbidden());

        // Post is unchanged
        mockMvc.perform(get("/posts/" + postId).header("Authorization", bearer(alice)))
                .andExpect(jsonPath("$.title").value("Original"));
    }

    @Test
    void otherUser_cannotDeletePost() throws Exception {
        long postId = createPost(alice);

        mockMvc.perform(delete("/posts/" + postId)
                        .header("Authorization", bearer(bob)))
                .andExpect(status().isForbidden());

        // Post still exists
        mockMvc.perform(get("/posts/" + postId).header("Authorization", bearer(alice)))
                .andExpect(status().isOk());
    }

    @Test
    void updatingMissingPost_returns404() throws Exception {
        mockMvc.perform(put("/posts/999999")
                        .header("Authorization", bearer(alice))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(postJson("x", "y")))
                .andExpect(status().isNotFound());
    }

    // ---------- users ----------

    @Test
    void user_canUpdateOwnAccount() throws Exception {
        mockMvc.perform(put("/users/" + alice.id())
                        .header("Authorization", bearer(alice))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(userJson(alice.username(), alice.email(), 30)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.age").value(30));
    }

    @Test
    void otherUser_cannotUpdateAccount() throws Exception {
        mockMvc.perform(put("/users/" + alice.id())
                        .header("Authorization", bearer(bob))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(userJson("hacked", "hacked@example.com", 99)))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/users/" + alice.id()).header("Authorization", bearer(alice)))
                .andExpect(jsonPath("$.username").value(alice.username()));
    }

    @Test
    void otherUser_cannotDeleteAccount() throws Exception {
        mockMvc.perform(delete("/users/" + alice.id())
                        .header("Authorization", bearer(bob)))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/users/" + alice.id()).header("Authorization", bearer(alice)))
                .andExpect(status().isOk());
    }

    @Test
    void user_canDeleteOwnAccount() throws Exception {
        mockMvc.perform(delete("/users/" + bob.id())
                        .header("Authorization", bearer(bob)))
                .andExpect(status().isNoContent());
    }

    @Test
    void updatingToTakenUsername_returns409() throws Exception {
        mockMvc.perform(put("/users/" + alice.id())
                        .header("Authorization", bearer(alice))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(userJson(bob.username(), alice.email(), 20)))
                .andExpect(status().isConflict());
    }

    @Test
    void passwordlessCreateUser_isGone() throws Exception {
        mockMvc.perform(post("/users")
                        .header("Authorization", bearer(alice))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(userJson("nopass", "nopass@example.com", 20)))
                .andExpect(status().is4xxClientError());
    }

    // ---------- helpers ----------

    private TestUser register(String name) throws Exception {
        String username = name + "-" + UUID.randomUUID().toString().substring(0, 8);
        String email = username + "@example.com";

        MvcResult result = mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"%s","email":"%s","age":20,"password":"password123"}
                                """.formatted(username, email)))
                .andExpect(status().isOk())
                .andReturn();

        String body = result.getResponse().getContentAsString();
        Number id = JsonPath.read(body, "$.userId");
        String token = JsonPath.read(body, "$.token");
        return new TestUser(id.longValue(), username, email, token);
    }

    private long createPost(TestUser author) throws Exception {
        MvcResult result = mockMvc.perform(post("/posts")
                        .header("Authorization", bearer(author))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(postJson("Original", "Content")))
                .andExpect(status().isOk())
                .andReturn();

        Number id = JsonPath.read(result.getResponse().getContentAsString(), "$.id");
        return id.longValue();
    }

    private static String bearer(TestUser user) {
        return "Bearer " + user.token();
    }

    private static String postJson(String title, String content) {
        return """
                {"title":"%s","content":"%s"}
                """.formatted(title, content);
    }

    private static String userJson(String username, String email, int age) {
        return """
                {"username":"%s","email":"%s","age":%d}
                """.formatted(username, email, age);
    }
}
