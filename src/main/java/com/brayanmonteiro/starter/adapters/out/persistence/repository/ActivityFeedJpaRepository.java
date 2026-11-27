package com.brayanmonteiro.starter.adapters.out.persistence.repository;

import com.brayanmonteiro.starter.adapters.out.persistence.entity.ActivityFeedEntity;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;

public interface ActivityFeedJpaRepository extends JpaRepository<ActivityFeedEntity, Long> {
    List<ActivityFeedEntity> findAllByOrderByOccurredAtDesc(Pageable pageable);

    long countByReadAtIsNull();

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update ActivityFeedEntity a set a.readAt = :readAt where a.readAt is null")
    int markAllUnreadAsRead(@Param("readAt") Instant readAt);
}
