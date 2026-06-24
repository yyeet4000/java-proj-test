package kg.tunduk.cvscan.candidate.integration;

import kg.tunduk.cvscan.candidate.configuration.KafkaProperties;
import kg.tunduk.cvscan.candidate.domain.Verdict;
import kg.tunduk.cvscan.candidate.infrastructure.messaging.event.CvParsedEvent;
import kg.tunduk.cvscan.candidate.testsupport.FailureInjectionTestConfiguration;
import kg.tunduk.cvscan.candidate.testsupport.FailureSwitches;
import kg.tunduk.cvscan.candidate.testsupport.CandidateIntegrationTest;
import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.test.utils.KafkaTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.kafka.ConfluentKafkaContainer;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@CandidateIntegrationTest
@Import(FailureInjectionTestConfiguration.class)
class FailureScenarioIntegrationTest {

    private static final String ID_PREFIX = "it-failure-";

    @Autowired
    MockMvc mockMvc;
    @Autowired
    JdbcTemplate jdbcTemplate;
    @Autowired
    KafkaTemplate<Object, Object> kafkaTemplate;
    @Autowired
    KafkaProperties kafkaProperties;
    @Autowired
    ConfluentKafkaContainer kafkaContainer;
    @Autowired
    FailureSwitches failureSwitches;

    @AfterEach
    void cleanUp() {
        failureSwitches.reset();
        jdbcTemplate.update(
                "DELETE FROM candidate_status_history WHERE candidate_id LIKE ?",
                ID_PREFIX + "%"
        );
        jdbcTemplate.update(
                "DELETE FROM outbox_events WHERE aggregate_id LIKE ?",
                ID_PREFIX + "%"
        );
        jdbcTemplate.update(
                "DELETE FROM processed_cv_events WHERE candidate_id LIKE ?",
                ID_PREFIX + "%"
        );
        jdbcTemplate.update(
                "DELETE FROM candidates WHERE id LIKE ?",
                ID_PREFIX + "%"
        );
    }

    @Test
    void historyPersistenceFailureRollsBackCandidateAndOutbox() throws Exception {
        String id = ID_PREFIX + "history-rollback-" + UUID.randomUUID();
        insertCandidate(id);
        failureSwitches.failHistorySave(true);

        mockMvc.perform(patch("/api/v1/candidates/{id}/status", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"IN_REVIEW\"}"))
                .andExpect(status().isInternalServerError());

        assertThat(candidateStatus(id)).isEqualTo("NEW");
        assertThat(countHistory(id)).isZero();
        assertThat(countOutbox(id)).isZero();
    }

    @Test
    void concurrentStatusChangesAreSerializedWithoutDuplicateHistoryOrOutbox() throws Exception {
        String id = ID_PREFIX + "concurrent-" + UUID.randomUUID();
        insertCandidate(id);

        CountDownLatch start = new CountDownLatch(1);
        ExecutorService executor = Executors.newFixedThreadPool(2);
        try {
            CompletableFuture<Integer> first = CompletableFuture.supplyAsync(
                    () -> performStatusPatchAfterSignal(id, start),
                    executor
            );
            CompletableFuture<Integer> second = CompletableFuture.supplyAsync(
                    () -> performStatusPatchAfterSignal(id, start),
                    executor
            );

            start.countDown();
            List<Integer> statuses = new ArrayList<>(List.of(
                    first.get(20, TimeUnit.SECONDS),
                    second.get(20, TimeUnit.SECONDS)
            ));
            Collections.sort(statuses);

            assertThat(statuses).containsExactly(200, 422);
            assertThat(candidateStatus(id)).isEqualTo("IN_REVIEW");
            assertThat(countHistory(id)).isEqualTo(1);
            assertThat(countOutbox(id)).isEqualTo(1);
        } finally {
            executor.shutdownNow();
        }
    }

    @Test
    void malformedJsonIsPublishedToDlt() throws Exception {
        String id = ID_PREFIX + "malformed-" + UUID.randomUUID();
        byte[] malformedJson = "{\"eventId\":\"broken\"".getBytes(StandardCharsets.UTF_8);

        try (Consumer<String, String> consumer = stringConsumer(
                kafkaProperties.topics().cvParsedDlt(),
                "malformed-dlt-" + UUID.randomUUID()
        )) {
            kafkaTemplate.send(
                    kafkaProperties.topics().cvParsed(),
                    id,
                    malformedJson
            ).get(10, TimeUnit.SECONDS);

            ConsumerRecord<String, String> record = awaitRecord(
                    consumer,
                    kafkaProperties.topics().cvParsedDlt(),
                    id
            );

            assertThat(record.value()).contains("broken");
            assertThat(countCandidates(id)).isZero();
            assertThat(countProcessed(id)).isZero();
        }
    }

    @Test
    void transientDatabaseFailureIsRetriedAndEventuallyImportsCandidate() throws Exception {
        String id = ID_PREFIX + "db-retry-" + UUID.randomUUID();
        failureSwitches.failNextImports(1);

        kafkaTemplate.send(
                kafkaProperties.topics().cvParsed(),
                id,
                validEvent(id)
        ).get(10, TimeUnit.SECONDS);

        await().atMost(Duration.ofSeconds(20)).untilAsserted(() -> {
            assertThat(failureSwitches.importAttempts()).isEqualTo(2);
            assertThat(countCandidates(id)).isEqualTo(1);
            assertThat(countProcessed(id)).isEqualTo(1);
        });
    }

    private int performStatusPatchAfterSignal(String id, CountDownLatch start) {
        try {
            start.await(5, TimeUnit.SECONDS);
            return mockMvc.perform(patch("/api/v1/candidates/{id}/status", id)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"status\":\"IN_REVIEW\"}"))
                    .andReturn()
                    .getResponse()
                    .getStatus();
        } catch (Exception exception) {
            throw new CompletionException(exception);
        }
    }

    private CvParsedEvent validEvent(String id) {
        return new CvParsedEvent(
                UUID.randomUUID(),
                id,
                Instant.now(),
                "Failure Retry Candidate",
                "java-middle",
                "Java — ведущий программист",
                id + "@example.com",
                "+996 700 123456",
                "Бишкек",
                null,
                "3 года",
                "Java, Kafka",
                "КНУ",
                Verdict.FIT,
                "Transient database retry integration test",
                List.of(),
                List.of(),
                List.of()
        );
    }

    private Consumer<String, String> stringConsumer(String topic, String group) {
        Map<String, Object> properties = KafkaTestUtils.consumerProps(
                kafkaContainer.getBootstrapServers(),
                group,
                "false"
        );
        properties.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "latest");
        Consumer<String, String> consumer = new KafkaConsumer<>(
                properties,
                new StringDeserializer(),
                new StringDeserializer()
        );
        consumer.subscribe(List.of(topic));
        await().atMost(Duration.ofSeconds(10)).until(() -> {
            consumer.poll(Duration.ofMillis(200));
            return !consumer.assignment().isEmpty();
        });
        return consumer;
    }

    private ConsumerRecord<String, String> awaitRecord(
            Consumer<String, String> consumer,
            String topic,
            String key
    ) {
        AtomicReference<ConsumerRecord<String, String>> found = new AtomicReference<>();
        await().atMost(Duration.ofSeconds(20)).until(() -> {
            for (ConsumerRecord<String, String> record
                    : consumer.poll(Duration.ofMillis(500)).records(topic)) {
                if (key.equals(record.key())) {
                    found.set(record);
                    return true;
                }
            }
            return false;
        });
        return found.get();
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
                "Failure Scenario Candidate",
                id + "@example.com",
                java.sql.Timestamp.from(now),
                java.sql.Timestamp.from(now)
        );
    }

    private String candidateStatus(String id) {
        return jdbcTemplate.queryForObject(
                "SELECT status FROM candidates WHERE id = ?",
                String.class,
                id
        );
    }

    private long countCandidates(String id) {
        return jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM candidates WHERE id = ?",
                Long.class,
                id
        );
    }

    private long countProcessed(String id) {
        return jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM processed_cv_events WHERE candidate_id = ?",
                Long.class,
                id
        );
    }

    private long countHistory(String id) {
        return jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM candidate_status_history WHERE candidate_id = ?",
                Long.class,
                id
        );
    }

    private long countOutbox(String id) {
        return jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM outbox_events WHERE aggregate_id = ?",
                Long.class,
                id
        );
    }

}
