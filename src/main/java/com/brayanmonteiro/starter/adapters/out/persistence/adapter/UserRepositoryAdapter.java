package com.brayanmonteiro.starter.adapters.out.persistence.adapter;

import com.brayanmonteiro.starter.adapters.out.persistence.entity.UserEntity;
import com.brayanmonteiro.starter.adapters.out.persistence.repository.UserJpaRepository;
import com.brayanmonteiro.starter.domain.identity.User;
import com.brayanmonteiro.starter.domain.identity.UserRepositoryPort;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

@Component
public class UserRepositoryAdapter implements UserRepositoryPort {
    private final UserJpaRepository repo;

    public UserRepositoryAdapter(UserJpaRepository repo) {
        this.repo = repo;
    }

    @Override
    public User save(User user) {
        UserEntity entity = user.getId() == null ? new UserEntity() :
                repo.findById(user.getId()).orElseGet(UserEntity::new);
        entity.setName(user.getName());
        entity.setEmail(user.getEmail());
        entity.setPasswordHash(user.getPasswordHash());
        entity.setEmailVerifiedAt(user.getEmailVerifiedAt());
        entity.setCreatedAt(user.getCreatedAt());
        entity.setUpdatedAt(user.getUpdatedAt());
        entity.setRoleIds(new HashSet<>(user.getRoleIds()));
        entity = repo.save(entity);
        if (user.getId() == null) {
            user.assignId(entity.getId());
        }
        return toDomain(entity);
    }

    @Override
    public Optional<User> findById(Long id) {
        return repo.findById(id).map(this::toDomain);
    }

    @Override
    public Optional<User> findByEmail(String email) {
        return repo.findByEmailIgnoreCase(email).map(this::toDomain);
    }

    @Override
    public boolean existsByEmail(String email) {
        return repo.existsByEmailIgnoreCase(email);
    }

    @Override
    public boolean existsByEmailAndIdNot(String email, Long id) {
        return repo.existsByEmailIgnoreCaseAndIdNot(email, id);
    }

    @Override
    public List<User> findAll() {
        return repo.findAll().stream().map(this::toDomain).toList();
    }

    @Override
    public List<User> findAll(int page, int size) {
        return findAll(page, size, "id", true);
    }

    @Override
    public List<User> findAll(int page, int size, String sortBy, boolean ascending) {
        String key = sortBy == null ? "id" : sortBy.trim().toLowerCase(Locale.ROOT);
        var pageableUnsorted = PageRequest.of(Math.max(page, 0), Math.max(size, 1));
        if ("roles".equals(key)) {
            var result = ascending
                    ? repo.findAllOrderByMinRoleIdAsc(pageableUnsorted)
                    : repo.findAllOrderByMinRoleIdDesc(pageableUnsorted);
            return result.stream().map(this::toDomain).toList();
        }
        String property = switch (key) {
            case "name" -> "name";
            case "email" -> "email";
            default -> "id";
        };
        Sort.Direction direction = ascending ? Sort.Direction.ASC : Sort.Direction.DESC;
        var pageable = PageRequest.of(
                Math.max(page, 0),
                Math.max(size, 1),
                Sort.by(direction, property).and(Sort.by(direction, "id"))
        );
        return repo.findAll(pageable).stream().map(this::toDomain).toList();
    }

    @Override
    public List<User> findCreatedSince(Instant fromInclusive) {
        return repo.findByCreatedAtGreaterThanEqualOrderByCreatedAtAsc(fromInclusive).stream().map(this::toDomain).toList();
    }

    @Override
    public long count() {
        return repo.count();
    }

    @Override
    public Map<Long, Long> countUsersByRole() {
        Map<Long, Long> counts = new HashMap<>();
        for (Object[] row : repo.countUsersGroupedByRoleId()) {
            if (row == null || row.length < 2 || row[0] == null || row[1] == null) {
                continue;
            }
            counts.put(((Number) row[0]).longValue(), ((Number) row[1]).longValue());
        }
        return counts;
    }

    @Override
    public long countEligibleForBulkDelete(Set<Long> excludedIds) {
        if (excludedIds == null || excludedIds.isEmpty()) {
            return repo.count();
        }
        return repo.countExcluding(excludedIds);
    }

    @Override
    public List<Long> findIdsForBulkDelete(long afterId, int limit, Set<Long> excludedIds) {
        var page = PageRequest.of(0, Math.max(1, limit));
        if (excludedIds == null || excludedIds.isEmpty()) {
            return repo.findIdsAfter(afterId, page);
        }
        return repo.findIdsAfterExcluding(afterId, excludedIds, page);
    }

    @Override
    public void deleteById(Long id) {
        repo.deleteById(id);
    }

    private User toDomain(UserEntity e) {
        return new User(e.getId(), e.getName(), e.getEmail(), e.getPasswordHash(), e.getEmailVerifiedAt(),
                e.getCreatedAt(), e.getUpdatedAt(), e.getRoleIds());
    }
}
