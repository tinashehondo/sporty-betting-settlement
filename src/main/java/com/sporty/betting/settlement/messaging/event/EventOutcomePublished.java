package com.sporty.betting.settlement.messaging.event;

import java.time.Instant;
import java.util.UUID;

public record EventOutcomePublished(
    UUID messageId,
    Instant occurredAt,
    int schemaVersion,
    String eventId,
    String eventName,
    String eventWinnerId) {

  public static final int CURRENT_SCHEMA_VERSION = 1;

  public static EventOutcomePublished of(String eventId, String eventName, String eventWinnerId) {
    return new EventOutcomePublished(
        UUID.randomUUID(),
        Instant.now(),
        CURRENT_SCHEMA_VERSION,
        eventId,
        eventName,
        eventWinnerId);
  }
}
