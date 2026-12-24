package com.bigid.service;

import com.bigid.event.DomainEvent;
import com.bigid.event.EventPublisher;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

@Component
@ConditionalOnProperty(name = "bigid.kafka.enabled", havingValue = "true")
public class EventConsumer {

    private final JsonMapper jsonMapper;
    private final LiveUpdateService live;
    private final NearbyAlertService nearby;

    public EventConsumer(JsonMapper jsonMapper, LiveUpdateService live, NearbyAlertService nearby) {
        this.jsonMapper = jsonMapper;
        this.live = live;
        this.nearby = nearby;
    }

    @KafkaListener(topics = {
            EventPublisher.USERS,
            EventPublisher.POSTS,
            EventPublisher.SOCIAL,
            EventPublisher.MESSAGES,
            EventPublisher.NOTIFICATIONS
    })
    public void onEvent(String payload) {
        DomainEvent event = jsonMapper.readValue(payload, DomainEvent.class);
        live.broadcast(event.type(), event.message(), event.postId());
        if ("POST_CREATED".equals(event.type())) {
            nearby.onPostCreated(event.postId(), event.actorId());
        }
    }
}
