package com.bigid.event;

import java.time.Instant;
import java.util.Map;

public record DomainEvent(
        String type,
        Long actorId,
        Long targetId,
        Long postId,
        String message,
        Instant at,
        Map<String, String> data
) {
    public static DomainEvent of(String type, Long actorId, Long targetId, Long postId, String message) {
        return new DomainEvent(type, actorId, targetId, postId, message, Instant.now(), Map.of());
    }
}
