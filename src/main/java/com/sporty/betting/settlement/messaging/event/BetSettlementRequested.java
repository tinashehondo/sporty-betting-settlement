package com.sporty.betting.settlement.messaging.event;

import java.time.Instant;
import java.util.UUID;

public record BetSettlementRequested(
    UUID messageId,
    Instant occurredAt,
    int schemaVersion,
    String betId,
    String eventId,
    String outcomeWinnerId) {

  public static final int CURRENT_SCHEMA_VERSION = 1;

  public static BetSettlementRequested of(String betId, String eventId, String outcomeWinnerId) {
    return new BetSettlementRequested(
        UUID.randomUUID(), Instant.now(), CURRENT_SCHEMA_VERSION, betId, eventId, outcomeWinnerId);
  }
}
