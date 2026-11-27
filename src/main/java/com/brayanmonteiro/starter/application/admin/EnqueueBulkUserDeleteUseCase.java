package com.brayanmonteiro.starter.application.admin;

import com.brayanmonteiro.starter.adapters.out.messaging.RabbitConfig;
import com.brayanmonteiro.starter.application.shared.AuditContext;
import com.brayanmonteiro.starter.domain.bulk.BulkJob;
import com.brayanmonteiro.starter.domain.bulk.BulkJobRepositoryPort;
import com.brayanmonteiro.starter.domain.bulk.BulkJobType;
import com.brayanmonteiro.starter.domain.bulk.BulkUserDeleteMessage;
import com.brayanmonteiro.starter.domain.identity.UserRepositoryPort;
import com.brayanmonteiro.starter.domain.notification.DomainEventPublisherPort;
import com.brayanmonteiro.starter.domain.shared.ClockPort;
import com.brayanmonteiro.starter.domain.shared.DomainException;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class EnqueueBulkUserDeleteUseCase {
    private static final ObjectMapper MAPPER = new ObjectMapper();

    private final BulkJobRepositoryPort jobs;
    private final UserRepositoryPort users;
    private final DomainEventPublisherPort publisher;
    private final ClockPort clock;
    private final int maxIds;
    private final int maxExcludeIds;
    private final String seedAdminEmail;

    public EnqueueBulkUserDeleteUseCase(
            BulkJobRepositoryPort jobs,
            UserRepositoryPort users,
            DomainEventPublisherPort publisher,
            ClockPort clock,
            @Value("${app.bulk.max-ids:50000}") int maxIds,
            @Value("${app.bulk.max-exclude-ids:1000}") int maxExcludeIds,
            @Value("${app.seed.admin-email}") String seedAdminEmail
    ) {
        this.jobs = jobs;
        this.users = users;
        this.publisher = publisher;
        this.clock = clock;
        this.maxIds = maxIds;
        this.maxExcludeIds = maxExcludeIds;
        this.seedAdminEmail = seedAdminEmail;
    }

    @Transactional
    public Long execute(
            List<Long> userIds,
            boolean selectAll,
            List<Long> excludeIds,
            AuditContext ctx
    ) {
        if (selectAll) {
            return enqueueSelectAll(excludeIds, ctx);
        }
        return enqueueExplicitIds(userIds, ctx);
    }

    private Long enqueueSelectAll(List<Long> excludeIds, AuditContext ctx) {
        Set<Long> excluded = normalizeIds(excludeIds);
        if (excluded.size() > maxExcludeIds) {
            throw new DomainException(
                    "BULK_EXCLUDE_TOO_MANY",
                    "Máximo de " + maxExcludeIds + " exclusões na seleção em massa"
            );
        }
        addProtectedIds(excluded, ctx);

        long total = users.countEligibleForBulkDelete(excluded);
        if (total <= 0) {
            throw new DomainException("BULK_EMPTY", "Nenhum usuário elegível para exclusão");
        }
        if (total > maxIds) {
            throw new DomainException("BULK_TOO_MANY", "Máximo de " + maxIds + " usuários por exclusão em massa");
        }

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("selectAll", true);
        payload.put("excludeIds", new ArrayList<>(excluded));
        return saveAndPublish(total, payload, ctx);
    }

    private Long enqueueExplicitIds(List<Long> userIds, AuditContext ctx) {
        if (userIds == null || userIds.isEmpty()) {
            throw new DomainException("BULK_EMPTY", "Selecione ao menos um usuário");
        }
        Set<Long> unique = new LinkedHashSet<>(userIds);
        if (unique.size() > maxIds) {
            throw new DomainException("BULK_TOO_MANY", "Máximo de " + maxIds + " usuários por exclusão em massa");
        }
        if (ctx.actorUserId() != null && unique.contains(ctx.actorUserId())) {
            throw new DomainException("BULK_SELF", "Não é permitido excluir a si mesmo na exclusão em massa");
        }
        Long seedAdminId = seedAdminId();
        if (seedAdminId != null && unique.contains(seedAdminId)) {
            throw new DomainException("BULK_SEED_ADMIN", "Não é permitido excluir o usuário admin seed");
        }

        Map<String, Object> payload = Map.of("userIds", new ArrayList<>(unique));
        return saveAndPublish(unique.size(), payload, ctx);
    }

    private Long saveAndPublish(long total, Map<String, Object> payload, AuditContext ctx) {
        String payloadJson;
        try {
            payloadJson = MAPPER.writeValueAsString(payload);
        } catch (JsonProcessingException e) {
            throw new DomainException("BULK_PAYLOAD", "Falha ao serializar payload do job");
        }

        BulkJob job = jobs.save(BulkJob.create(
                BulkJobType.USER_DELETE,
                (int) Math.min(total, Integer.MAX_VALUE),
                ctx.actorUserId(),
                payloadJson,
                clock.now()
        ));
        publisher.publish(RabbitConfig.BULK_DELETE_ROUTING_KEY, new BulkUserDeleteMessage(job.getId()));
        return job.getId();
    }

    private void addProtectedIds(Set<Long> excluded, AuditContext ctx) {
        if (ctx.actorUserId() != null) {
            excluded.add(ctx.actorUserId());
        }
        Long seedAdminId = seedAdminId();
        if (seedAdminId != null) {
            excluded.add(seedAdminId);
        }
    }

    private Long seedAdminId() {
        return users.findByEmail(seedAdminEmail.toLowerCase()).map(u -> u.getId()).orElse(null);
    }

    private static Set<Long> normalizeIds(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return new LinkedHashSet<>();
        }
        Set<Long> unique = new LinkedHashSet<>();
        for (Long id : ids) {
            if (id != null) {
                unique.add(id);
            }
        }
        return unique;
    }
}
