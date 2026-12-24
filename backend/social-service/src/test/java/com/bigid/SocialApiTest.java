package com.bigid;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.bigid.domain.UserAccount;
import com.bigid.repo.UserAccountRepository;
import com.bigid.security.JwtService;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import tools.jackson.databind.json.JsonMapper;

@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
@ActiveProfiles("test")
class SocialApiTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:18-alpine");

    @Autowired MockMvc mvc;
    @Autowired JsonMapper jsonMapper;
    @Autowired UserAccountRepository users;
    @Autowired PasswordEncoder encoder;
    @Autowired JwtService jwtService;

    @Test
    void membersCanConnectAndMessage() throws Exception {
        String tokenA = token("connecta");
        String tokenB = token("connectb");

        mvc.perform(post("/api/v1/conversations")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"connectb"}
                                """))
                .andExpect(status().isForbidden());

        mvc.perform(post("/api/v1/users/connectb/connect")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.connectionStatus").value("PENDING_OUT"));

        mvc.perform(post("/api/v1/users/connecta/connect/accept")
                        .header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.connectionStatus").value("CONNECTED"));

        MvcResult opened = mvc.perform(post("/api/v1/conversations")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"connectb"}
                                """))
                .andExpect(status().isOk())
                .andReturn();
        long conversationId = jsonMapper.readTree(opened.getResponse().getContentAsString()).get("id").asLong();

        mvc.perform(post("/api/v1/conversations/" + conversationId + "/messages")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"body":"Shall we meet at the market?"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.body").value("Shall we meet at the market?"));

        mvc.perform(get("/api/v1/conversations/" + conversationId + "/messages")
                        .header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].senderUsername").value("connecta"));
    }

    private String token(String username) {
        UserAccount user = new UserAccount();
        user.setUsername(username);
        user.setPasswordHash(encoder.encode("password1"));
        user.setEmail(username + "@example.com");
        user.setDateOfBirth(LocalDate.of(1994, 4, 12));
        user.setLocation("Paris");
        user.setCountry("France");
        users.save(user);
        return jwtService.issue(user);
    }
}
