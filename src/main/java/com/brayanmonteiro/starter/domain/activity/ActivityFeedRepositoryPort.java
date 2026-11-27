package com.brayanmonteiro.starter.domain.activity;

import java.time.Instant;
import java.util.List;

public interface ActivityFeedRepositoryPort {
    ActivityFeedItem save(ActivityFeedItem item);

    List<ActivityFeedItem> findRecent(int limit);

    long countUnread();

    int markAllRead(Instant readAt);
}
