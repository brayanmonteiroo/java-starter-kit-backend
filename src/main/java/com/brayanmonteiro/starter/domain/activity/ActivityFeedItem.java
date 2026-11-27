package com.brayanmonteiro.starter.domain.activity;

import java.time.Instant;

public class ActivityFeedItem {
    private final Long id;
    private final String eventType;
    private final String title;
    private final String body;
    private final String actorEmail;
    private final Instant occurredAt;
    private final Instant readAt;
    private final Instant createdAt;

    public ActivityFeedItem(Long id, String eventType, String title, String body, String actorEmail,
                            Instant occurredAt, Instant readAt, Instant createdAt) {
        this.id = id;
        this.eventType = eventType;
        this.title = title;
        this.body = body;
        this.actorEmail = actorEmail;
        this.occurredAt = occurredAt;
        this.readAt = readAt;
        this.createdAt = createdAt;
    }

    public static ActivityFeedItem create(String eventType, String title, String body, String actorEmail, Instant occurredAt) {
        return new ActivityFeedItem(null, eventType, title, body, actorEmail, occurredAt, null, occurredAt);
    }

    public Long getId() { return id; }
    public String getEventType() { return eventType; }
    public String getTitle() { return title; }
    public String getBody() { return body; }
    public String getActorEmail() { return actorEmail; }
    public Instant getOccurredAt() { return occurredAt; }
    public Instant getReadAt() { return readAt; }
    public Instant getCreatedAt() { return createdAt; }
}
