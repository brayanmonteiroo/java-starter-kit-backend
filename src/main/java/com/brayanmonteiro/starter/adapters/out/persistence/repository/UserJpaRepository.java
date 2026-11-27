package com.brayanmonteiro.starter.adapters.out.persistence.repository;

import com.brayanmonteiro.starter.adapters.out.persistence.entity.UserEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface UserJpaRepository extends JpaRepository<UserEntity, Long> {
    Optional<UserEntity> findByEmailIgnoreCase(String email);
    boolean existsByEmailIgnoreCase(String email);
    boolean existsByEmailIgnoreCaseAndIdNot(String email, Long id);
    Page<UserEntity> findAllByOrderByIdAsc(Pageable pageable);
    List<UserEntity> findByCreatedAtGreaterThanEqualOrderByCreatedAtAsc(Instant from);

    @Query(
            value = "select u from UserEntity u left join u.roleIds rid group by u order by min(rid) asc, u.id asc",
            countQuery = "select count(u) from UserEntity u"
    )
    Page<UserEntity> findAllOrderByMinRoleIdAsc(Pageable pageable);

    @Query(
            value = "select u from UserEntity u left join u.roleIds rid group by u order by min(rid) desc, u.id desc",
            countQuery = "select count(u) from UserEntity u"
    )
    Page<UserEntity> findAllOrderByMinRoleIdDesc(Pageable pageable);

    @Query(value = "select role_id, count(*) from user_roles group by role_id", nativeQuery = true)
    List<Object[]> countUsersGroupedByRoleId();

    @Query("select count(u.id) from UserEntity u where u.id not in :excluded")
    long countExcluding(@Param("excluded") Collection<Long> excluded);

    @Query("select u.id from UserEntity u where u.id > :afterId order by u.id asc")
    List<Long> findIdsAfter(@Param("afterId") long afterId, Pageable pageable);

    @Query("select u.id from UserEntity u where u.id > :afterId and u.id not in :excluded order by u.id asc")
    List<Long> findIdsAfterExcluding(
            @Param("afterId") long afterId,
            @Param("excluded") Collection<Long> excluded,
            Pageable pageable
    );
}
