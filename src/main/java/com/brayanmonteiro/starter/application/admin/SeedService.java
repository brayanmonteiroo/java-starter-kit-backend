package com.brayanmonteiro.starter.application.admin;

import com.brayanmonteiro.starter.domain.access.Permission;
import com.brayanmonteiro.starter.domain.access.PermissionNames;
import com.brayanmonteiro.starter.domain.access.PermissionRepositoryPort;
import com.brayanmonteiro.starter.domain.access.Role;
import com.brayanmonteiro.starter.domain.access.RoleRepositoryPort;
import com.brayanmonteiro.starter.domain.identity.PasswordHasherPort;
import com.brayanmonteiro.starter.domain.identity.User;
import com.brayanmonteiro.starter.domain.identity.UserRepositoryPort;
import com.brayanmonteiro.starter.domain.shared.ClockPort;
import com.brayanmonteiro.starter.domain.shared.DomainException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Seed sob demanda (estilo {@code artisan db:seed}) e no boot via {@code DataSeeder}.
 */
@Service
public class SeedService {
    private static final Logger log = LoggerFactory.getLogger(SeedService.class);
    private static final int BATCH_SIZE = 100;
    private static final int MAX_DEMO_USERS = 50_000;

    private final boolean enabled;
    private final String adminEmail;
    private final String adminPassword;
    private final String adminName;
    private final int defaultDemoUserTarget;
    private final PermissionRepositoryPort permissions;
    private final RoleRepositoryPort roles;
    private final UserRepositoryPort users;
    private final PasswordHasherPort passwordHasher;
    private final ClockPort clock;
    private final TransactionTemplate tx;

    public SeedService(
            @Value("${app.seed.enabled}") boolean enabled,
            @Value("${app.seed.admin-email}") String adminEmail,
            @Value("${app.seed.admin-password}") String adminPassword,
            @Value("${app.seed.admin-name}") String adminName,
            @Value("${app.seed.demo-users:3000}") int defaultDemoUserTarget,
            PermissionRepositoryPort permissions,
            RoleRepositoryPort roles,
            UserRepositoryPort users,
            PasswordHasherPort passwordHasher,
            ClockPort clock,
            PlatformTransactionManager transactionManager
    ) {
        this.enabled = enabled;
        this.adminEmail = adminEmail;
        this.adminPassword = adminPassword;
        this.adminName = adminName;
        this.defaultDemoUserTarget = Math.max(defaultDemoUserTarget, 0);
        this.permissions = permissions;
        this.roles = roles;
        this.users = users;
        this.passwordHasher = passwordHasher;
        this.clock = clock;
        this.tx = new TransactionTemplate(transactionManager);
    }

    public boolean isEnabled() {
        return enabled;
    }

    public int defaultDemoUserTarget() {
        return defaultDemoUserTarget;
    }

    /** Permissões, roles e admin. */
    public void seedBasics() {
        ensureEnabled();
        tx.executeWithoutResult(status -> seedRolesAndAdmin());
    }

    /**
     * Garante pelo menos {@code target} usuários no total (admin + demos).
     * Idempotente: só cria o que faltar.
     */
    public SeedDemoResult seedDemoUsers(int target) {
        ensureEnabled();
        int safeTarget = Math.min(Math.max(target, 0), MAX_DEMO_USERS);
        Long userRoleId = tx.execute(status -> {
            seedRolesAndAdmin();
            return roles.findByName(PermissionNames.ROLE_USER)
                    .map(Role::getId)
                    .orElseThrow(() -> new DomainException("SEED_ROLE", "Role user não encontrada"));
        });
        return fillDemoUsers(userRoleId, safeTarget, clock.now());
    }

    public SeedDemoResult seedDemoUsersToDefault() {
        return seedDemoUsers(defaultDemoUserTarget);
    }

    private void ensureEnabled() {
        if (!enabled) {
            throw new DomainException("SEED_DISABLED", "Seed desabilitado (app.seed.enabled=false)");
        }
    }

    /**
     * Ordem importa: permissions → roles → <strong>admin primeiro</strong> (id 1 em banco limpo)
     * → só depois os demos em {@link #fillDemoUsers}.
     */
    private void seedRolesAndAdmin() {
        var now = clock.now();
        for (String name : PermissionNames.all()) {
            if (permissions.findByName(name).isEmpty()) {
                permissions.save(Permission.create(name, now));
            }
        }
        var allPermissionIds = permissions.findAll().stream().map(Permission::getId).collect(Collectors.toCollection(LinkedHashSet::new));
        var userPermissionIds = permissions.findAll().stream()
                .filter(p -> PermissionNames.userDefaults().contains(p.getName()))
                .map(Permission::getId)
                .collect(Collectors.toCollection(LinkedHashSet::new));

        Role adminRole = roles.findByName(PermissionNames.ROLE_ADMIN).orElseGet(() -> Role.create(PermissionNames.ROLE_ADMIN, now));
        adminRole.syncPermissions(allPermissionIds);
        adminRole.touch(now);
        adminRole = roles.save(adminRole);

        Role userRole = roles.findByName(PermissionNames.ROLE_USER).orElseGet(() -> Role.create(PermissionNames.ROLE_USER, now));
        userRole.syncPermissions(userPermissionIds);
        userRole.touch(now);
        roles.save(userRole);

        // Admin sempre antes de qualquer demo — em DB zerado fica com id = 1
        if (users.findByEmail(adminEmail).isEmpty()) {
            if (users.count() > 0) {
                log.warn("Seed: criando admin com usuários já existentes — id pode não ser 1");
            }
            User admin = User.create(adminName, adminEmail, passwordHasher.hash(adminPassword), now);
            admin.syncRoles(Set.of(adminRole.getId()));
            admin = users.save(admin);
            log.info("Usuário admin seed criado: {} (id={})", adminEmail, admin.getId());
        }
    }

    private SeedDemoResult fillDemoUsers(Long userRoleId, int target, Instant now) {
        long existing = users.count();
        if (existing >= target) {
            log.info("Seed demo: já existem {} usuários (alvo {})", existing, target);
            return new SeedDemoResult(0, existing, target);
        }
        long needed = target - existing;
        String hash = passwordHasher.hash("password");
        List<String> firstNames = List.of(
                "Ana", "Bruno", "Carla", "Diego", "Elena", "Felipe", "Gabi", "Hugo",
                "Iris", "João", "Karen", "Leo", "Marina", "Nico", "Olívia", "Paulo",
                "Queila", "Rafa", "Sofia", "Tiago", "Úrsula", "Vitor", "Wendy", "Yuri", "Zeca"
        );

        log.info("Seed demo: criando {} usuários (total atual {}, alvo {})", needed, existing, target);
        int created = 0;
        int[] cursor = {1};
        while (created < needed) {
            final int already = created;
            Integer batchCreated = tx.execute(status -> {
                int n = 0;
                while (n < BATCH_SIZE && (already + n) < needed) {
                    int i = cursor[0]++;
                    String email = "demo%04d@java-starter.test".formatted(i);
                    if (users.existsByEmail(email)) {
                        continue;
                    }
                    String name = firstNames.get((i - 1) % firstNames.size()) + " Demo " + i;
                    Instant createdAt = now.minus(Duration.ofDays((i - 1) % 30)).minus(Duration.ofHours(i % 20));
                    User demo = User.createAt(name, email, hash, createdAt);
                    demo.syncRoles(Set.of(userRoleId));
                    users.save(demo);
                    n++;
                }
                return n;
            });
            created += batchCreated == null ? 0 : batchCreated;
            if (created % 500 == 0 || created >= needed) {
                log.info("Seed demo: {}/{} criados…", created, needed);
            }
        }
        long total = users.count();
        log.info("Seed demo: concluído — {} novos (total {})", created, total);
        return new SeedDemoResult(created, total, target);
    }

    public record SeedDemoResult(int created, long totalUsers, int target) {}
}
