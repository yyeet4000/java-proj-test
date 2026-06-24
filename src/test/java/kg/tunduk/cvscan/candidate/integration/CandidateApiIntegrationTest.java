package kg.tunduk.cvscan.candidate.integration;

import kg.tunduk.cvscan.candidate.testsupport.CandidateIntegrationTest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.UUID;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@CandidateIntegrationTest
class CandidateApiIntegrationTest {

    @Autowired
    MockMvc mockMvc;

    @Autowired
    JdbcTemplate jdbcTemplate;

    @AfterEach
    void cleanUp() {
        jdbcTemplate.update("DELETE FROM outbox_events WHERE aggregate_id LIKE 'it-api-%'");
        jdbcTemplate.update("DELETE FROM candidates WHERE id LIKE 'it-api-%'");
    }

    @Test
    void listCandidatesSupportsCombinedFiltersAndStablePagination() throws Exception {
        mockMvc.perform(get("/api/v1/candidates")
                        .param("verdict", "FIT")
                        .param("status", "IN_REVIEW")
                        .param("position", "java-middle")
                        .param("page", "0")
                        .param("size", "10")
                        .param("sort", "createdAt,desc"))
                .andExpect(status().isOk())
                .andExpect(header().exists("X-Correlation-ID"))
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.content", hasSize(2)))
                .andExpect(jsonPath("$.content[0].verdict").value("FIT"))
                .andExpect(jsonPath("$.content[0].status").value("IN_REVIEW"));
    }

    @Test
    void totalExperienceSortUsesNumericValue() throws Exception {
        mockMvc.perform(get("/api/v1/candidates")
                        .param("page", "0")
                        .param("size", "1")
                        .param("sort", "totalExp,desc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value("omarov"))
                .andExpect(jsonPath("$.content[0].totalExp").value("7 г."));
    }

    @Test
    void duplicateEmailIsCaseInsensitiveAndReturnsStableError() throws Exception {
        mockMvc.perform(post("/api/v1/candidates")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validBody("IVANOV@EMAIL.COM")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.error").value("DUPLICATE_EMAIL"))
                .andExpect(jsonPath("$.path").value("/api/v1/candidates"));
    }

    @Test
    void completeCrudFlowPreservesStatusOnPut() throws Exception {
        String response = mockMvc.perform(post("/api/v1/candidates")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validBody("it-api-" + UUID.randomUUID() + "@example.com")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("NEW"))
                .andReturn().getResponse().getContentAsString();

        String id = new com.fasterxml.jackson.databind.ObjectMapper()
                .readTree(response).get("id").asText();

        mockMvc.perform(put("/api/v1/candidates/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validBody("updated-" + id + "@example.com")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("NEW"));

        mockMvc.perform(delete("/api/v1/candidates/{id}", id))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/v1/candidates/{id}", id))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("CANDIDATE_NOT_FOUND"));
    }

    @Test
    void validStatusTransitionsCreateOrderedHistoryAndOutbox() throws Exception {
        String id = "it-api-status-" + UUID.randomUUID();
        insertCandidate(id, "NEW");

        mockMvc.perform(patch("/api/v1/candidates/{id}/status", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"status":"IN_REVIEW","comment":"Передан на проверку"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("IN_REVIEW"));

        Thread.sleep(5);

        mockMvc.perform(patch("/api/v1/candidates/{id}/status", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"status":"INVITED","comment":"Назначено интервью"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("INVITED"));

        mockMvc.perform(get("/api/v1/candidates/{id}/status-history", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].fromStatus").value("IN_REVIEW"))
                .andExpect(jsonPath("$[0].toStatus").value("INVITED"))
                .andExpect(jsonPath("$[1].fromStatus").value("NEW"))
                .andExpect(jsonPath("$[1].toStatus").value("IN_REVIEW"));

        Integer outboxCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM outbox_events WHERE aggregate_id = ?",
                Integer.class,
                id
        );
        org.assertj.core.api.Assertions.assertThat(outboxCount).isEqualTo(2);
    }

    @Test
    void invalidStatusTransitionReturnsUnprocessableEntity() throws Exception {
        String id = "it-api-invalid-" + UUID.randomUUID();
        insertCandidate(id, "NEW");

        mockMvc.perform(patch("/api/v1/candidates/{id}/status", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"REJECTED\"}"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.error").value("INVALID_STATUS_TRANSITION"));
    }

    @Test
    void malformedEnumReturnsContractValidationError() throws Exception {
        mockMvc.perform(post("/api/v1/candidates")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name":"Test User",
                                  "email":"test-user@example.com",
                                  "position":"java-middle",
                                  "verdict":"UNKNOWN"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.details[0].field").value("request"));
    }

    private String validBody(String email) {
        return """
                {
                  "name":"Integration Candidate",
                  "email":"%s",
                  "phone":"+996 700 123456",
                  "position":"java-middle",
                  "verdict":"FIT",
                  "criteria":[],
                  "experience":[],
                  "questions":[]
                }
                """.formatted(email);
    }

    private void insertCandidate(String id, String status) {
        Instant now = Instant.now();
        jdbcTemplate.update("""
                INSERT INTO candidates (
                    id, name, email, position, verdict, criteria,
                    experience, questions, status, created_at, updated_at
                ) VALUES (?, ?, ?, 'java-middle', 'FIT', '[]'::jsonb,
                          '[]'::jsonb, '[]'::jsonb, ?, ?, ?)
                """,
                id,
                "Integration Candidate",
                id + "@example.com",
                status,
                java.sql.Timestamp.from(now),
                java.sql.Timestamp.from(now)
        );
    }
}
