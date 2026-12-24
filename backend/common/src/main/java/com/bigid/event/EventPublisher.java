package com.bigid.event;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import tools.jackson.databind.json.JsonMapper;

@Service
public class EventPublisher {

    public static final String USERS = "bigid.users";
    public static final String POSTS = "bigid.posts";
    public static final String SOCIAL = "bigid.social";
    public static final String MESSAGES = "bigid.messages";
    public static final String NOTIFICATIONS = "bigid.notifications";

    private static final Logger log = LoggerFactory.getLogger(EventPublisher.class);

    private final ObjectProvider<KafkaTemplate<String, String>> kafka;
    private final JsonMapper jsonMapper;
    private final boolean enabled;

    public EventPublisher(
            ObjectProvider<KafkaTemplate<String, String>> kafka,
            JsonMapper jsonMapper,
            @Value("${bigid.kafka.enabled:false}") boolean enabled) {
        this.kafka = kafka;
        this.jsonMapper = jsonMapper;
        this.enabled = enabled;
    }

    public void publish(String topic, DomainEvent event) {
        if (!enabled) {
            return;
        }
        KafkaTemplate<String, String> template = kafka.getIfAvailable();
        if (template == null) {
            return;
        }
        try {
            String key = event.postId() != null ? String.valueOf(event.postId())
                    : event.actorId() != null ? String.valueOf(event.actorId()) : event.type();
            template.send(topic, key, jsonMapper.writeValueAsString(event));
        } catch (Exception ex) {
            log.warn("Could not publish {} to {}: {}", event.type(), topic, ex.getMessage());
        }
    }
}
