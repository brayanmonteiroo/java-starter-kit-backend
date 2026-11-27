package com.brayanmonteiro.starter.application.admin;

import com.brayanmonteiro.starter.application.shared.AuditContext;
import com.brayanmonteiro.starter.domain.bulk.BulkJob;
import com.brayanmonteiro.starter.domain.bulk.BulkJobRepositoryPort;
import com.brayanmonteiro.starter.domain.bulk.BulkJobStatus;
import com.brayanmonteiro.starter.domain.identity.UserRepositoryPort;
import com.brayanmonteiro.starter.domain.shared.ClockPort;
import com.brayanmonteiro.starter.domain.shared.NotFoundException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class ProcessBulkUserDeleteUseCase {
    private static final Logger log = LoggerFactory.getLogger(ProcessBulkUserDeleteUseCase.class);
    private static final ObjectMapper MAPPER = new ObjectMapper();

    private final BulkJobRepositoryPort jobs;
    private final UserAdminUseCases userAdminUseCases;
    private final UserRepositoryPort users;
    private final ClockPort clock;
    private final int chunkSize;

    public ProcessBulkUserDeleteUseCase(
            BulkJobRepositoryPort jobs,
            UserAdminUseCases userAdminUseCases,
            UserRepositoryPort users,
            ClockPort clock,
            @Value("${app.bulk.chunk-size:50}") int chunkSize
    ) {
        this.jobs = jobs;
        this.userAdminUseCases = userAdminUseCases;
        this.users = users;
        this.clock = clock;
        this.chunkSize = chunkSize;
    }

    public void execute(Long jobId) {
        BulkJob job = jobs.findById(jobId)
                .orElseThrow(() -> new NotFoundException("Job não encontrado: " + jobId));
        if (job.getStatus() != BulkJobStatus.PENDING && job.getStatus() != BulkJobStatus.RUNNING) {
            log.info("Job {} já finalizado com status {}", jobId, job.getStatus());
            return;
        }

        job.markRunning(clock.now());
        jobs.save(job);

        Payload payload = readPayload(job.getPayloadJson());
        AuditContext ctx = buildActorContext(job);
        List<String> errors = new ArrayList<>();

        if (payload.selectAll()) {
            processSelectAll(jobId, payload.excludeIds(), ctx, errors);
        } else {
            processExplicitIds(jobId, payload.userIds(), ctx, errors);
        }

        job = jobs.findById(jobId).orElseThrow();
        String summary = errors.isEmpty() ? null : String.join("; ", errors.stream().limit(20).toList());
        job.finish(summary, clock.now());
        jobs.save(job);
        log.info("Job {} finalizado: status={} processed={} failed={}",
                jobId, job.getStatus(), job.getProcessed(), job.getFailed());
    }

    private void processExplicitIds(Long jobId, List<Long> userIds, AuditContext ctx, List<String> errors) {
        for (int i = 0; i < userIds.size(); i += chunkSize) {
            List<Long> chunk = userIds.subList(i, Math.min(i + chunkSize, userIds.size()));
            deleteChunk(jobId, chunk, ctx, errors);
        }
    }

    private void processSelectAll(Long jobId, Set<Long> excludeIds, AuditContext ctx, List<String> errors) {
        long cursor = 0L;
        while (true) {
            List<Long> chunk = users.findIdsForBulkDelete(cursor, chunkSize, excludeIds);
            if (chunk.isEmpty()) {
                break;
            }
            deleteChunk(jobId, chunk, ctx, errors);
            cursor = chunk.get(chunk.size() - 1);
            if (chunk.size() < chunkSize) {
                break;
            }
        }
    }

    private void deleteChunk(Long jobId, List<Long> chunk, AuditContext ctx, List<String> errors) {
        int ok = 0;
        int fail = 0;
        for (Long userId : chunk) {
            try {
                userAdminUseCases.delete(userId, ctx);
                ok++;
            } catch (Exception ex) {
                fail++;
                errors.add("id=" + userId + ": " + ex.getMessage());
                log.warn("Falha ao excluir usuário {} no job {}: {}", userId, jobId, ex.getMessage());
            }
        }
        BulkJob job = jobs.findById(jobId).orElseThrow();
        job.progress(ok, fail, clock.now());
        jobs.save(job);
    }

    private Payload readPayload(String payloadJson) {
        try {
            Map<String, Object> map = MAPPER.readValue(payloadJson, new TypeReference<>() {});
            boolean selectAll = Boolean.TRUE.equals(map.get("selectAll"));
            if (selectAll) {
                return new Payload(true, List.of(), toLongSet(map.get("excludeIds")));
            }
            return new Payload(false, toLongList(map.get("userIds")), Set.of());
        } catch (Exception e) {
            throw new IllegalStateException("Payload inválido do job: " + e.getMessage(), e);
        }
    }

    private static List<Long> toLongList(Object raw) {
        if (!(raw instanceof List<?> list)) {
            return List.of();
        }
        List<Long> ids = new ArrayList<>();
        for (Object item : list) {
            if (item instanceof Number n) {
                ids.add(n.longValue());
            }
        }
        return ids;
    }

    private static Set<Long> toLongSet(Object raw) {
        return new HashSet<>(toLongList(raw));
    }

    private AuditContext buildActorContext(BulkJob job) {
        String email = null;
        if (job.getRequestedBy() != null) {
            email = users.findById(job.getRequestedBy()).map(u -> u.getEmail()).orElse(null);
        }
        return new AuditContext(job.getRequestedBy(), email, "bulk-job", "BulkUserDeleteWorker");
    }

    private record Payload(boolean selectAll, List<Long> userIds, Set<Long> excludeIds) {}
}
