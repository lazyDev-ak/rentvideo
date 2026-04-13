package com.rentvideo;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.rentvideo.dto.LoginRequest;
import com.rentvideo.dto.RegisterRequest;
import com.rentvideo.entity.Role;
import com.rentvideo.entity.User;
import com.rentvideo.repository.UserRepository;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

public class TestHelper {

    public static String registerAndGetToken(MockMvc mockMvc, ObjectMapper mapper,
                                              String email, String password) throws Exception {
        RegisterRequest req = new RegisterRequest();
        req.setEmail(email);
        req.setPassword(password);
        req.setFirstName("Test");
        req.setLastName("User");

        MvcResult result = mockMvc.perform(post("/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsString(req)))
                .andReturn();

        return mapper.readTree(result.getResponse().getContentAsString()).get("token").asText();
    }

    public static String loginAndGetToken(MockMvc mockMvc, ObjectMapper mapper,
                                           String email, String password) throws Exception {
        LoginRequest req = new LoginRequest();
        req.setEmail(email);
        req.setPassword(password);

        MvcResult result = mockMvc.perform(post("/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsString(req)))
                .andReturn();

        return mapper.readTree(result.getResponse().getContentAsString()).get("token").asText();
    }

    public static User createAdminUser(UserRepository userRepository, PasswordEncoder encoder) {
        User admin = User.builder()
                .email("admin@test.com")
                .password(encoder.encode("adminpass"))
                .firstName("Admin")
                .lastName("User")
                .role(Role.ADMIN)
                .build();
        return userRepository.save(admin);
    }
}
