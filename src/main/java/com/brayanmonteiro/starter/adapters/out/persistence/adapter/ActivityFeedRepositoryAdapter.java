package com.brayanmonteiro.starter.adapters.out.persistence.adapter;

import com.brayanmonteiro.starter.adapters.out.persistence.entity.ActivityFeedEntity;
import com.brayanmonteiro.starter.adapters.out.persistence.repository.ActivityFeedJpaRepository;
import com.brayanmonteiro.starter.domain.activity.ActivityFeedItem;
import com.brayanmonteiro.starter.domain.activity.ActivityFeedRepositoryPort;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Component
public class ActivityFeedRepositoryAdapter implements ActivityFeedRepositoryPort {
    private final ActivityFeedJpaRepository repo;

    public ActivityFeedRepositoryAdapter(ActivityFeedJpaRepository repo) {
        this.repo = repo;
    }

    @Override
    public ActivityFeedItem save(ActivityFeedItem item) {
        ActivityFeedEntity entity = toEntity(item);
        return toDomain(repo.save(entity));
    }

    @Override
    @Transactional(readOnly = true)
    public List<ActivityFeedItem> findRecent(int limit) {
        return repo.findAllByOrderByOccurredAtDesc(PageRequest.of(0, Math.max(1, limit)))
                .stream()
                .map(this::toDomain)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public long countUnread() {
        return repo.countByReadAtIsNull();
    }

    @Override
    @Transactional
    public int markAllRead(Instant readAt) {
        return repo.markAllUnreadAsRead(readAt);
    }

    private ActivityFeedEntity toEntity(ActivityFeedItem item) {
        ActivityFeedEntity e = new ActivityFeedEntity();
        e.setId(item.getId());
        e.setEventType(item.getEventType());
        e.setTitle(item.getTitle());
        e.setBody(item.getBody());
        e.setActorEmail(item.getActorEmail());
        e.setOccurredAt(item.getOccurredAt());
        e.setReadAt(item.getReadAt());
        e.setCreatedAt(item.getCreatedAt() != null ? item.getCreatedAt() : item.getOccurredAt());
        return e;
    }

    private ActivityFeedItem toDomain(ActivityFeedEntity e) {
        return new ActivityFeedItem(
                e.getId(), e.getEventType(), e.getTitle(), e.getBody(), e.getActorEmail(),
                e.getOccurredAt(), e.getReadAt(), e.getCreatedAt()
        );
    }
}
