package com.rentvideo;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.rentvideo.dto.VideoRequest;
import com.rentvideo.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class VideoControllerTest {

    @Autowired MockMvc mockMvc;
    @Autowired ObjectMapper objectMapper;
    @Autowired UserRepository userRepository;
    @Autowired PasswordEncoder passwordEncoder;

    private String customerToken;
    private String adminToken;

    @BeforeEach
    void setup() throws Exception {
        customerToken = TestHelper.registerAndGetToken(mockMvc, objectMapper, "customer@test.com", "pass123");
        TestHelper.createAdminUser(userRepository, passwordEncoder);
        adminToken = TestHelper.loginAndGetToken(mockMvc, objectMapper, "admin@test.com", "adminpass");
    }

    // ── GET /videos ──────────────────────────────────────────────────────────

    @Test
    void getAll_authenticated_returns200() throws Exception {
        mockMvc.perform(get("/videos")
                .header("Authorization", "Bearer " + customerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());
    }

    @Test
    void getAll_unauthenticated_returns401() throws Exception {
        mockMvc.perform(get("/videos"))
                .andExpect(status().isUnauthorized());
    }

    // ── GET /videos/{id} ─────────────────────────────────────────────────────

    @Test
    void getById_exists_returns200() throws Exception {
        Long id = createVideo(adminToken, "Inception", "Nolan", "Sci-Fi");

        mockMvc.perform(get("/videos/" + id)
                .header("Authorization", "Bearer " + customerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Inception"));
    }

    @Test
    void getById_notFound_returns404() throws Exception {
        mockMvc.perform(get("/videos/9999")
                .header("Authorization", "Bearer " + customerToken))
                .andExpect(status().isNotFound());
    }

    // ── POST /videos (ADMIN) ─────────────────────────────────────────────────

    @Test
    void create_asAdmin_returns201() throws Exception {
        VideoRequest req = videoRequest("The Matrix", "Wachowski", "Action");

        mockMvc.perform(post("/videos")
                .header("Authorization", "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.available").value(true));
    }

    @Test
    void create_asCustomer_returns403() throws Exception {
        VideoRequest req = videoRequest("Forbidden", "Dir", "Genre");

        mockMvc.perform(post("/videos")
                .header("Authorization", "Bearer " + customerToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isForbidden());
    }

    @Test
    void create_missingTitle_returns400() throws Exception {
        VideoRequest req = new VideoRequest();  // no title

        mockMvc.perform(post("/videos")
                .header("Authorization", "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isBadRequest());
    }

    // ── PUT /videos/{id} (ADMIN) ──────────────────────────────────────────────

    @Test
    void update_asAdmin_returns200() throws Exception {
        Long id = createVideo(adminToken, "Old Title", "Dir", "Genre");
        VideoRequest req = videoRequest("New Title", "Dir", "Genre");

        mockMvc.perform(put("/videos/" + id)
                .header("Authorization", "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("New Title"));
    }

    @Test
    void update_asCustomer_returns403() throws Exception {
        Long id = createVideo(adminToken, "Title", "Dir", "Genre");
        VideoRequest req = videoRequest("Hacked", "Dir", "Genre");

        mockMvc.perform(put("/videos/" + id)
                .header("Authorization", "Bearer " + customerToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isForbidden());
    }

    @Test
    void update_notFound_returns404() throws Exception {
        VideoRequest req = videoRequest("Title", "Dir", "Genre");

        mockMvc.perform(put("/videos/9999")
                .header("Authorization", "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isNotFound());
    }

    // ── DELETE /videos/{id} (ADMIN) ───────────────────────────────────────────

    @Test
    void delete_asAdmin_returns204() throws Exception {
        Long id = createVideo(adminToken, "ToDelete", "Dir", "Genre");

        mockMvc.perform(delete("/videos/" + id)
                .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNoContent());
    }

    @Test
    void delete_asCustomer_returns403() throws Exception {
        Long id = createVideo(adminToken, "Protected", "Dir", "Genre");

        mockMvc.perform(delete("/videos/" + id)
                .header("Authorization", "Bearer " + customerToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void delete_notFound_returns404() throws Exception {
        mockMvc.perform(delete("/videos/9999")
                .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNotFound());
    }

    // ── helpers ───────────────────────────────────────────────────────────────

    private Long createVideo(String token, String title, String director, String genre) throws Exception {
        VideoRequest req = videoRequest(title, director, genre);
        MvcResult result = mockMvc.perform(post("/videos")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("id").asLong();
    }

    private VideoRequest videoRequest(String title, String director, String genre) {
        VideoRequest req = new VideoRequest();
        req.setTitle(title);
        req.setDirector(director);
        req.setGenre(genre);
        return req;
    }
}
