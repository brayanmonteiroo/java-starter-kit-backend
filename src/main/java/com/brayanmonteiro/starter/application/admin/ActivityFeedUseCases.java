package com.brayanmonteiro.starter.application.admin;

import com.brayanmonteiro.starter.domain.activity.ActivityFeedItem;
import com.brayanmonteiro.starter.domain.activity.ActivityFeedRepositoryPort;
import com.brayanmonteiro.starter.domain.shared.ClockPort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
public class ActivityFeedUseCases {
    private final ActivityFeedRepositoryPort feed;
    private final ClockPort clock;

    public ActivityFeedUseCases(ActivityFeedRepositoryPort feed, ClockPort clock) {
        this.feed = feed;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public ActivityFeedPage list(int limit) {
        int safeLimit = Math.min(Math.max(limit, 1), 100);
        List<ActivityFeedView> items = feed.findRecent(safeLimit).stream().map(this::toView).toList();
        return new ActivityFeedPage(items, feed.countUnread());
    }

    @Transactional
    public int markAllRead() {
        return feed.markAllRead(clock.now());
    }

    private ActivityFeedView toView(ActivityFeedItem item) {
        return new ActivityFeedView(
                item.getId(),
                item.getEventType(),
                item.getTitle(),
                item.getBody(),
                item.getActorEmail(),
                item.getOccurredAt(),
                item.getReadAt()
        );
    }

    public record ActivityFeedView(
            Long id,
            String eventType,
            String title,
            String body,
            String actorEmail,
            Instant occurredAt,
            Instant readAt
    ) {}

    public record ActivityFeedPage(List<ActivityFeedView> items, long unreadCount) {}
}
