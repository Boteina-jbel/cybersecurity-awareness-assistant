package com.project.cyberassistant.integration;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.project.cyberassistant.rag.model.RetrievedChunk;
import com.project.cyberassistant.rag.retrieval.VectorStoreAdapter;
import com.project.cyberassistant.rag.service.RagLlmClient;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ApiSecurityAndChatIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private VectorStoreAdapter vectorStoreAdapter;

    @MockitoBean
    private RagLlmClient ragLlmClient;

    @BeforeEach
    void setUpMocks() {
        when(vectorStoreAdapter.similaritySearch(anyString(), anyInt(), anyDouble(), any()))
                .thenReturn(List.of(new RetrievedChunk(
                        "WEB-001_0000",
                        "Use parameterized queries (prepared statements) to prevent SQL Injection.",
                        "WEB-001",
                        "OWASP SQL Injection Prevention Cheat Sheet",
                        "OWASP Foundation",
                        "https://cheatsheetseries.owasp.org/cheatsheets/SQL_Injection_Prevention_Cheat_Sheet.html",
                        "WEB_APPLICATION_SECURITY",
                        "en",
                        "2019-01-01",
                        "Defense Option 1: Prepared Statements",
                        0.91
                )));
        when(ragLlmClient.generate(anyString(), anyString()))
                .thenReturn("Prepared statements separate SQL structure from untrusted input, preventing SQL Injection [Source 1].");
    }

    @Test
    void fullAuthChatConversationFeedbackAndIdorProtectionFlow() throws Exception {
        // 1. Unauthenticated request is rejected with 401
        mockMvc.perform(get("/api/v1/conversations"))
                .andExpect(status().isUnauthorized());

        // 2. Register User A
        MvcResult regA = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "fullName", "Alice Cyber",
                                "email", "alice.test@example.edu",
                                "password", "SecurePassphrase!2026",
                                "preferredLanguage", "en"
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.refreshToken").isNotEmpty())
                .andExpect(jsonPath("$.user.role").value("ROLE_USER"))
                .andReturn();

        JsonNode authA = objectMapper.readTree(regA.getResponse().getContentAsString());
        String tokenA = authA.get("accessToken").asText();
        String refreshA = authA.get("refreshToken").asText();

        // 3. Duplicate registration returns 409 Conflict
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "fullName", "Alice Dup",
                                "email", "alice.test@example.edu",
                                "password", "SecurePassphrase!2026"
                        ))))
                .andExpect(status().isConflict());

        // 4. Refresh token rotation: first refresh succeeds, replaying old token fails (401)
        mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("refreshToken", refreshA))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty());

        mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("refreshToken", refreshA))))
                .andExpect(status().isUnauthorized());

        // 5. RBAC: ROLE_USER blocked from Admin API (403 Forbidden)
        mockMvc.perform(get("/api/v1/admin/stats")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isForbidden());

        // 6. Ask RAG Cybersecurity Question
        MvcResult chatRes = mockMvc.perform(post("/api/v1/chat/ask")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "question", "How do prepared statements prevent SQL injection?",
                                "category", "WEB_APPLICATION_SECURITY"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.grounded").value(true))
                .andExpect(jsonPath("$.status").value("GROUNDED"))
                .andExpect(jsonPath("$.citations[0].documentCode").value("WEB-001"))
                .andReturn();

        JsonNode chatJson = objectMapper.readTree(chatRes.getResponse().getContentAsString());
        String conversationId = chatJson.get("conversationId").asText();
        String assistantMsgId = chatJson.get("assistantMessageId").asText();

        // 7. Submit Feedback on Assistant Message
        mockMvc.perform(post("/api/v1/feedback")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "messageId", assistantMsgId,
                                "rating", "HELPFUL",
                                "comment", "Great OWASP reference!"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rating").value("HELPFUL"));

        // 8. Register User B and verify BOLA/IDOR protection (User B cannot view/delete User A's conversation)
        MvcResult regB = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "fullName", "Bob Intruder",
                                "email", "bob.test@example.edu",
                                "password", "AnotherStrongPass!2026"
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        String tokenB = objectMapper.readTree(regB.getResponse().getContentAsString()).get("accessToken").asText();

        mockMvc.perform(get("/api/v1/conversations/" + conversationId + "/messages")
                        .header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isNotFound());

        mockMvc.perform(delete("/api/v1/conversations/" + conversationId)
                        .header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isNotFound());

        // 9. Knowledge Explorer endpoints work for authenticated users
        mockMvc.perform(get("/api/v1/knowledge/categories?lang=fr")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(6));

        // 10. Seeded Admin can log in and access /api/v1/admin/stats
        MvcResult adminLogin = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", "admin@cyberassistant.local",
                                "password", "ChangeMe!Admin2026"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.user.role").value("ROLE_ADMIN"))
                .andReturn();
        String adminToken = objectMapper.readTree(adminLogin.getResponse().getContentAsString()).get("accessToken").asText();

        mockMvc.perform(get("/api/v1/admin/stats")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalUsers").isNumber())
                .andExpect(jsonPath("$.helpfulFeedbackCount").value(1));

        // 11. User A deletes own conversation cleanly
        mockMvc.perform(delete("/api/v1/conversations/" + conversationId)
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isNoContent());

        assertThat(conversationId).isNotBlank();
    }
}
