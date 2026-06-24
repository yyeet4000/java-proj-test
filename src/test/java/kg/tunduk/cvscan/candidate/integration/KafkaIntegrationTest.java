package kg.tunduk.cvscan.candidate.integration;

import kg.tunduk.cvscan.candidate.testsupport.CandidateIntegrationTest;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import kg.tunduk.cvscan.candidate.configuration.KafkaProperties;
import kg.tunduk.cvscan.candidate.domain.Verdict;
import kg.tunduk.cvscan.candidate.infrastructure.messaging.event.CvParsedEvent;
import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.test.utils.KafkaTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.kafka.ConfluentKafkaContainer;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@CandidateIntegrationTest
class KafkaIntegrationTest {

    @Autowired
    KafkaTemplate<Object, Object> kafkaTemplate;
    @Autowired
    KafkaProperties kafkaProperties;
    @Autowired
    ConfluentKafkaContainer kafkaContainer;
    @Autowired
    JdbcTemplate jdbcTemplate;
    @Autowired
    MockMvc mockMvc;
    @Autowired
    ObjectMapper objectMapper;

    @AfterEach
    void cleanUp() {
        jdbcTemplate.update("DELETE FROM outbox_events WHERE aggregate_id LIKE 'it-kafka-%'");
        jdbcTemplate.update("DELETE FROM processed_cv_events WHERE candidate_id LIKE 'it-kafka-%'");
        jdbcTemplate.update("DELETE FROM candidates WHERE id LIKE 'it-kafka-%'");
    }

    @Test
    void duplicateEventIsIgnoredAndConsumerContinuesWithNextRecord() throws Exception {
        String firstId = "it-kafka-first-" + UUID.randomUUID();
        Instant parsedAt = Instant.parse("2026-06-24T10:00:00Z");
        CvParsedEvent first = event(firstId, parsedAt, firstId + "@example.com");

        kafkaTemplate.send(
                kafkaProperties.topics().cvParsed(), firstId, first).get();

        await().atMost(Duration.ofSeconds(20)).untilAsserted(() -> {
            assertThat(countCandidates(firstId)).isEqualTo(1);
            assertThat(countProcessed(firstId, parsedAt)).isEqualTo(1);
        });

        CvParsedEvent duplicateWithAnotherEventId = new CvParsedEvent(
                UUID.randomUUID(),
                first.candidateId(),
                first.parsedAt(),
                first.name(),
                first.position(),
                first.posLabel(),
                first.email(),
                first.phone(),
                first.city(),
                first.telegram(),
                first.totalExp(),
                first.stack(),
                first.education(),
                first.verdict(),
                first.summary(),
                first.criteria(),
                first.experience(),
                first.questions());
        String nextId = "it-kafka-next-" + UUID.randomUUID();

        kafkaTemplate.send(
                kafkaProperties.topics().cvParsed(), firstId,
                duplicateWithAnotherEventId).get();
        kafkaTemplate.send(
                kafkaProperties.topics().cvParsed(), nextId,
                event(nextId, parsedAt.plusSeconds(1), nextId + "@example.com")).get();

        await().atMost(Duration.ofSeconds(20)).untilAsserted(() -> {
            assertThat(countCandidates(firstId)).isEqualTo(1);
            assertThat(countProcessed(firstId, parsedAt)).isEqualTo(1);
            assertThat(countCandidates(nextId)).isEqualTo(1);
        });
    }

    @Test
    void invalidEventIsPublishedToDlt() throws Exception {
        try (Consumer<String, String> consumer = stringConsumer(
                kafkaProperties.topics().cvParsedDlt(), "dlt-" + UUID.randomUUID())) {
            String id = "it-kafka-invalid-" + UUID.randomUUID();
            CvParsedEvent invalid = event(id, Instant.now(), "not-an-email");
            kafkaTemplate.send(
                    kafkaProperties.topics().cvParsed(), id, invalid).get();

            ConsumerRecord<String, String> record = awaitRecord(
                    consumer, kafkaProperties.topics().cvParsedDlt(), id);
            assertThat(record).isNotNull();
        }
    }

    @Test
    void statusChangeIsEventuallyPublishedFromTransactionalOutbox() throws Exception {
        String id = "it-kafka-status-" + UUID.randomUUID();
        insertCandidate(id);

        try (Consumer<String, String> consumer = stringConsumer(
                kafkaProperties.topics().statusChanged(), "status-" + UUID.randomUUID())) {
            mockMvc.perform(patch("/api/v1/candidates/{id}/status", id)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"status\":\"IN_REVIEW\"}"))
                    .andExpect(status().isOk());

            ConsumerRecord<String, String> record = awaitRecord(
                    consumer, kafkaProperties.topics().statusChanged(), id);
            JsonNode event = objectMapper.readTree(record.value());
            assertThat(record.key()).isEqualTo(id);
            assertThat(event.get("candidateId").asText()).isEqualTo(id);
            assertThat(event.get("fromStatus").asText()).isEqualTo("NEW");
            assertThat(event.get("toStatus").asText()).isEqualTo("IN_REVIEW");
            assertThat(event.get("eventId").asText()).isNotBlank();

            await().atMost(Duration.ofSeconds(10)).untilAsserted(() -> {
                String outboxStatus = jdbcTemplate.queryForObject(
                        "SELECT status FROM outbox_events WHERE aggregate_id = ?",
                        String.class,
                        id);
                assertThat(outboxStatus).isEqualTo("PUBLISHED");
            });
        }
    }

    private CvParsedEvent event(String id, Instant parsedAt, String email) {
        return new CvParsedEvent(
                UUID.randomUUID(),
                id,
                parsedAt,
                "Kafka Candidate",
                "java-middle",
                "Java — ведущий программист",
                email,
                "+996 700 123456",
                "Бишкек",
                null,
                "3 года",
                "Java, Kafka",
                "КНУ",
                Verdict.FIT,
                "Kafka integration test",
                List.of(),
                List.of(),
                List.of());
    }

    private Consumer<String, String> stringConsumer(String topic, String group) {
        Map<String, Object> properties = KafkaTestUtils.consumerProps(
                kafkaContainer.getBootstrapServers(), group, "false");
        properties.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "latest");
        Consumer<String, String> consumer = new KafkaConsumer<>(
                properties,
                new StringDeserializer(),
                new StringDeserializer());
        consumer.subscribe(List.of(topic));
        await().atMost(Duration.ofSeconds(10))
                .until(() -> {
                    consumer.poll(Duration.ofMillis(200));
                    return !consumer.assignment().isEmpty();
                });
        return consumer;
    }

    private ConsumerRecord<String, String> awaitRecord(
            Consumer<String, String> consumer,
            String topic,
            String key) {
        AtomicReference<ConsumerRecord<String, String>> found = new AtomicReference<>();

        await()
                .atMost(Duration.ofSeconds(20))
                .until(() -> {
                    for (ConsumerRecord<String, String> record : consumer.poll(Duration.ofMillis(500))) {

                        if (topic.equals(record.topic())
                                && key.equals(record.key())) {
                            found.set(record);
                            return true;
                        }
                    }

                    return false;
                });

        return found.get();
    }

    private long countCandidates(String id) {
        return jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM candidates WHERE id = ?", Long.class, id);
    }

    private long countProcessed(String id, Instant parsedAt) {
        return jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM processed_cv_events WHERE candidate_id = ? AND parsed_at = ?",
                Long.class,
                id,
                java.sql.Timestamp.from(parsedAt));
    }

    private void insertCandidate(String id) {
        Instant now = Instant.now();
        jdbcTemplate.update("""
                INSERT INTO candidates (
                    id, name, email, position, verdict, criteria,
                    experience, questions, status, created_at, updated_at
                ) VALUES (?, ?, ?, 'java-middle', 'FIT', '[]'::jsonb,
                          '[]'::jsonb, '[]'::jsonb, 'NEW', ?, ?)
                """,
                id,
                "Kafka Status Candidate",
                id + "@example.com",
                java.sql.Timestamp.from(now),
                java.sql.Timestamp.from(now));
    }
}
