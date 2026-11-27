package com.brayanmonteiro.starter;

import com.brayanmonteiro.starter.domain.activity.ActivityFeedRepositoryPort;
import com.brayanmonteiro.starter.domain.bulk.BulkJobRepositoryPort;
import com.brayanmonteiro.starter.domain.bulk.BulkJobStatus;
import com.brayanmonteiro.starter.support.AbstractIntegrationTest;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.fail;

class MessagingFeaturesIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    ActivityFeedRepositoryPort activityFeed;

    @Autowired
    BulkJobRepositoryPort bulkJobs;

    @Test
    void kafkaEventMaterializesInActivityFeed() {
        String token = adminAccessToken();
        var headers = bearerHeaders(token);

        ResponseEntity<Map> create = post(
                "/api/admin/users",
                Map.of(
                        "name", "Kafka Feed User",
                        "email", "kafka-feed-" + System.nanoTime() + "@java-starter.test",
                        "password", "password123",
                        "roleIds", List.of()
                ),
                headers,
                Map.class
        );
        assertThat(create.getStatusCode()).isEqualTo(HttpStatus.CREATED);

        awaitUntil(() -> {
            ResponseEntity<Map<String, Object>> feed = get(
                    "/api/admin/activity-feed?limit=20",
                    headers,
                    new ParameterizedTypeReference<>() {}
            );
            if (!feed.getStatusCode().is2xxSuccessful() || feed.getBody() == null) {
                return false;
            }
            @SuppressWarnings("unchecked")
            List<Map<String, Object>> items = (List<Map<String, Object>>) feed.getBody().get("items");
            return items != null && items.stream().anyMatch(i ->
                    "user.created".equals(i.get("eventType"))
                            && String.valueOf(i.get("title")).contains("criado")
            );
        }, 30_000);

        assertThat(activityFeed.countUnread()).isGreaterThan(0);
    }

    @Test
    void rabbitBulkDeleteCompletesJob() {
        String token = adminAccessToken();
        var headers = bearerHeaders(token);

        ResponseEntity<Map> u1 = post(
                "/api/admin/users",
                Map.of(
                        "name", "Bulk One",
                        "email", "bulk-one-" + System.nanoTime() + "@java-starter.test",
                        "password", "password123",
                        "roleIds", List.of()
                ),
                headers,
                Map.class
        );
        ResponseEntity<Map> u2 = post(
                "/api/admin/users",
                Map.of(
                        "name", "Bulk Two",
                        "email", "bulk-two-" + System.nanoTime() + "@java-starter.test",
                        "password", "password123",
                        "roleIds", List.of()
                ),
                headers,
                Map.class
        );
        assertThat(u1.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(u2.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        Long id1 = ((Number) u1.getBody().get("id")).longValue();
        Long id2 = ((Number) u2.getBody().get("id")).longValue();

        ResponseEntity<Map> enqueue = post(
                "/api/admin/users/bulk-delete",
                Map.of("userIds", List.of(id1, id2)),
                headers,
                Map.class
        );
        assertThat(enqueue.getStatusCode()).isEqualTo(HttpStatus.ACCEPTED);
        Long jobId = ((Number) enqueue.getBody().get("jobId")).longValue();

        awaitUntil(() -> {
            ResponseEntity<Map> job = get("/api/admin/jobs/" + jobId, headers, Map.class);
            return job.getStatusCode().is2xxSuccessful()
                    && job.getBody() != null
                    && BulkJobStatus.COMPLETED.name().equals(job.getBody().get("status"))
                    && ((Number) job.getBody().get("processed")).intValue() == 2
                    && ((Number) job.getBody().get("failed")).intValue() == 0;
        }, 45_000);

        assertThat(get("/api/admin/users/" + id1, headers, Map.class).getStatusCode())
                .isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(get("/api/admin/users/" + id2, headers, Map.class).getStatusCode())
                .isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void rabbitBulkDeleteSelectAllHonorsExclusions() throws Exception {
        String token = adminAccessToken();
        var headers = bearerHeaders(token);

        ResponseEntity<Map> keep = post(
                "/api/admin/users",
                Map.of(
                        "name", "Keep Me",
                        "email", "bulk-keep-" + System.nanoTime() + "@java-starter.test",
                        "password", "password123",
                        "roleIds", List.of()
                ),
                headers,
                Map.class
        );
        ResponseEntity<Map> remove = post(
                "/api/admin/users",
                Map.of(
                        "name", "Remove Me",
                        "email", "bulk-remove-" + System.nanoTime() + "@java-starter.test",
                        "password", "password123",
                        "roleIds", List.of()
                ),
                headers,
                Map.class
        );
        assertThat(keep.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(remove.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        Long keepId = ((Number) keep.getBody().get("id")).longValue();
        Long removeId = ((Number) remove.getBody().get("id")).longValue();

        ResponseEntity<Map<String, Object>> listBefore = get(
                "/api/admin/users?page=0&size=1",
                headers,
                new ParameterizedTypeReference<>() {}
        );
        int totalBefore = ((Number) listBefore.getBody().get("total")).intValue();
        int expectedProcessed = totalBefore - 2; // admin seed/ator + keepId

        Map<String, Object> body = new HashMap<>();
        body.put("selectAll", true);
        body.put("excludeIds", List.of(keepId));

        ResponseEntity<Map> enqueue = post("/api/admin/users/bulk-delete", body, headers, Map.class);
        assertThat(enqueue.getStatusCode()).isEqualTo(HttpStatus.ACCEPTED);
        Long jobId = ((Number) enqueue.getBody().get("jobId")).longValue();

        var stored = bulkJobs.findById(jobId).orElseThrow();
        Map<String, Object> payload = new ObjectMapper().readValue(
                stored.getPayloadJson(),
                new TypeReference<>() {}
        );
        assertThat(payload.get("selectAll")).isEqualTo(true);
        assertThat(payload).doesNotContainKey("userIds");
        @SuppressWarnings("unchecked")
        List<Number> excluded = (List<Number>) payload.get("excludeIds");
        assertThat(excluded.stream().map(Number::longValue)).contains(keepId);

        awaitUntil(() -> {
            ResponseEntity<Map> job = get("/api/admin/jobs/" + jobId, headers, Map.class);
            return job.getStatusCode().is2xxSuccessful()
                    && job.getBody() != null
                    && BulkJobStatus.COMPLETED.name().equals(job.getBody().get("status"))
                    && ((Number) job.getBody().get("processed")).intValue() == expectedProcessed
                    && ((Number) job.getBody().get("failed")).intValue() == 0;
        }, 60_000);

        assertThat(get("/api/admin/users/" + removeId, headers, Map.class).getStatusCode())
                .isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(get("/api/admin/users/" + keepId, headers, Map.class).getStatusCode())
                .isEqualTo(HttpStatus.OK);
    }

    private static void awaitUntil(Supplier<Boolean> condition, long timeoutMs) {
        long deadline = System.currentTimeMillis() + timeoutMs;
        AssertionError last = null;
        while (System.currentTimeMillis() < deadline) {
            try {
                if (Boolean.TRUE.equals(condition.get())) {
                    return;
                }
            } catch (AssertionError | Exception ex) {
                last = ex instanceof AssertionError ae ? ae : new AssertionError(ex);
            }
            try {
                Thread.sleep(500);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                fail("Interrupted while waiting");
            }
        }
        if (last != null) {
            throw last;
        }
        fail("Condition not met within " + timeoutMs + "ms");
    }
}
