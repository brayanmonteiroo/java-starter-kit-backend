package com.brayanmonteiro.starter.domain.identity;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

public interface UserRepositoryPort {
    User save(User user);
    Optional<User> findById(Long id);
    Optional<User> findByEmail(String email);
    boolean existsByEmail(String email);
    boolean existsByEmailAndIdNot(String email, Long id);
    List<User> findAll();
    List<User> findAll(int page, int size);
    /** Listagem paginada com ordenação server-side ({@code id}, {@code name}, {@code email}, {@code roles}). */
    List<User> findAll(int page, int size, String sortBy, boolean ascending);
    List<User> findCreatedSince(Instant fromInclusive);
    long count();
    /** Contagem agregada de usuários por role ({@code role_id → count}) — 1 query. */
    Map<Long, Long> countUsersByRole();
    /** Contagem de IDs elegíveis para bulk delete (exclui o conjunto informado). */
    long countEligibleForBulkDelete(Set<Long> excludedIds);
    /** Keyset: próximos IDs após {@code afterId}, ordenados, sem carregar entidade. */
    List<Long> findIdsForBulkDelete(long afterId, int limit, Set<Long> excludedIds);
    void deleteById(Long id);
}
