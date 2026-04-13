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
class RentalControllerTest {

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

    // ── POST /videos/{videoId}/rent ───────────────────────────────────────────

    @Test
    void rent_available_returns200() throws Exception {
        Long videoId = createVideo("Inception");

        mockMvc.perform(post("/videos/" + videoId + "/rent")
                .header("Authorization", "Bearer " + customerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(true))
                .andExpect(jsonPath("$.videoId").value(videoId));
    }

    @Test
    void rent_unauthenticated_returns401() throws Exception {
        Long videoId = createVideo("Matrix");

        mockMvc.perform(post("/videos/" + videoId + "/rent"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void rent_videoNotFound_returns404() throws Exception {
        mockMvc.perform(post("/videos/9999/rent")
                .header("Authorization", "Bearer " + customerToken))
                .andExpect(status().isNotFound());
    }

    @Test
    void rent_unavailableVideo_returns409() throws Exception {
        Long videoId = createVideo("Interstellar");

        // first rental
        mockMvc.perform(post("/videos/" + videoId + "/rent")
                .header("Authorization", "Bearer " + customerToken))
                .andExpect(status().isOk());

        // second customer tries to rent same video
        String customer2Token = TestHelper.registerAndGetToken(mockMvc, objectMapper, "c2@test.com", "pass");
        mockMvc.perform(post("/videos/" + videoId + "/rent")
                .header("Authorization", "Bearer " + customer2Token))
                .andExpect(status().isConflict());
    }

    @Test
    void rent_exceedsMaxActiveRentals_returns409() throws Exception {
        Long v1 = createVideo("Video1");
        Long v2 = createVideo("Video2");
        Long v3 = createVideo("Video3");

        mockMvc.perform(post("/videos/" + v1 + "/rent")
                .header("Authorization", "Bearer " + customerToken))
                .andExpect(status().isOk());
        mockMvc.perform(post("/videos/" + v2 + "/rent")
                .header("Authorization", "Bearer " + customerToken))
                .andExpect(status().isOk());

        // 3rd rental should fail
        mockMvc.perform(post("/videos/" + v3 + "/rent")
                .header("Authorization", "Bearer " + customerToken))
                .andExpect(status().isConflict());
    }

    // ── POST /videos/{videoId}/return ─────────────────────────────────────────

    @Test
    void returnVideo_success_returns200() throws Exception {
        Long videoId = createVideo("Dunkirk");

        mockMvc.perform(post("/videos/" + videoId + "/rent")
                .header("Authorization", "Bearer " + customerToken))
                .andExpect(status().isOk());

        mockMvc.perform(post("/videos/" + videoId + "/return")
                .header("Authorization", "Bearer " + customerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(false))
                .andExpect(jsonPath("$.returnedAt").isNotEmpty());
    }

    @Test
    void returnVideo_noActiveRental_returns404() throws Exception {
        Long videoId = createVideo("Tenet");

        mockMvc.perform(post("/videos/" + videoId + "/return")
                .header("Authorization", "Bearer " + customerToken))
                .andExpect(status().isNotFound());
    }

    @Test
    void returnVideo_makesVideoAvailableAgain() throws Exception {
        Long videoId = createVideo("Oppenheimer");

        mockMvc.perform(post("/videos/" + videoId + "/rent")
                .header("Authorization", "Bearer " + customerToken));

        mockMvc.perform(post("/videos/" + videoId + "/return")
                .header("Authorization", "Bearer " + customerToken));

        // video should be available again
        mockMvc.perform(get("/videos/" + videoId)
                .header("Authorization", "Bearer " + customerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.available").value(true));
    }

    // ── GET /rentals/my ───────────────────────────────────────────────────────

    @Test
    void myRentals_returnsOnlyCurrentUserRentals() throws Exception {
        Long v1 = createVideo("Film1");
        Long v2 = createVideo("Film2");

        mockMvc.perform(post("/videos/" + v1 + "/rent")
                .header("Authorization", "Bearer " + customerToken));
        mockMvc.perform(post("/videos/" + v2 + "/rent")
                .header("Authorization", "Bearer " + customerToken));

        mockMvc.perform(get("/rentals/my")
                .header("Authorization", "Bearer " + customerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));
    }

    @Test
    void myRentals_unauthenticated_returns401() throws Exception {
        mockMvc.perform(get("/rentals/my"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void myRentals_emptyForNewUser() throws Exception {
        mockMvc.perform(get("/rentals/my")
                .header("Authorization", "Bearer " + customerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    // ── helpers ───────────────────────────────────────────────────────────────

    private Long createVideo(String title) throws Exception {
        VideoRequest req = new VideoRequest();
        req.setTitle(title);
        req.setDirector("Director");
        req.setGenre("Drama");

        MvcResult result = mockMvc.perform(post("/videos")
                .header("Authorization", "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("id").asLong();
    }
}
