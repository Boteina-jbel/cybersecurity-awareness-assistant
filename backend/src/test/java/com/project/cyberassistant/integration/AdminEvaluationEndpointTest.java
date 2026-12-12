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

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AdminEvaluationEndpointTest {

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
                        "AWARE-007_0000",
                        "RFC 9116 defines the security.txt file format placed under /.well-known/security.txt.",
                        "AWARE-007",
                        "IETF RFC 9116: A File Format to Aid in Security Vulnerability Disclosure (security.txt)",
                        "IETF",
                        "https://www.rfc-editor.org/rfc/rfc9116.txt",
                        "CYBERSECURITY_AWARENESS_BEST_PRACTICES",
                        "en",
                        "2022-04-01",
                        "Section 3",
                        0.89
                )));
        when(ragLlmClient.generate(anyString(), anyString()))
                .thenReturn("RFC 9116 defines security.txt at /.well-known/security.txt for vulnerability disclosure [Source 1].");
    }

    @Test
    void evaluationEndpointEnforcesAdminRbacAndReturnsRetrievedContexts() throws Exception {
        String payload = objectMapper.writeValueAsString(Map.of(
                "question", "Where should a security.txt file be placed according to RFC 9116?",
                "language", "en"
        ));

        // 1. Unauthenticated request -> 401
        mockMvc.perform(post("/api/v1/admin/evaluation/query")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isUnauthorized());

        // 2. ROLE_USER request -> 403
        MvcResult userReg = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "fullName", "Eval NonAdmin",
                                "email", "eval.user@example.edu",
                                "password", "SecurePassphrase!2026",
                                "preferredLanguage", "en"
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        String userToken = objectMapper.readTree(userReg.getResponse().getContentAsString())
                .get("accessToken").asText();

        mockMvc.perform(post("/api/v1/admin/evaluation/query")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isForbidden());

        // 3. ROLE_ADMIN request -> 200 with answer, retrievedContexts, retrievedChunks, citations
        MvcResult adminLogin = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", "admin@cyberassistant.local",
                                "password", "ChangeMe!Admin2026"
                        ))))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode adminAuth = objectMapper.readTree(adminLogin.getResponse().getContentAsString());
        String adminToken = adminAuth.get("accessToken").asText();

        mockMvc.perform(post("/api/v1/admin/evaluation/query")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("GROUNDED"))
                .andExpect(jsonPath("$.grounded").value(true))
                .andExpect(jsonPath("$.answer").value(org.hamcrest.Matchers.containsString("security.txt")))
                .andExpect(jsonPath("$.retrievedContexts[0]").value(org.hamcrest.Matchers.containsString("RFC 9116")))
                .andExpect(jsonPath("$.retrievedChunks[0].documentCode").value("AWARE-007"))
                .andExpect(jsonPath("$.citations[0].documentCode").value("AWARE-007"));
    }
}
