package com.sporty.betting.settlement.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Version;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

@Entity
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor
@Builder
@ToString
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
public class Bet {

  @Id @EqualsAndHashCode.Include private String id;

  private String userId;
  private String eventId;
  private String eventMarketId;
  private String eventWinnerId;
  private BigDecimal betAmount;

  @Enumerated(EnumType.STRING)
  private Status status;

  private Instant settledAt;

  private Instant createdAt;
  private Instant lastUpdatedAt;

  @Version private Long version;

  public enum Status {
    PENDING,
    WON,
    LOST
  }

  @PrePersist
  void onCreate() {
    this.createdAt = Instant.now();
  }

  @PreUpdate
  void onUpdate() {
    this.lastUpdatedAt = Instant.now();
  }

  public boolean isSettleableBy(String incomingEventId) {
    return status == Status.PENDING && Objects.equals(this.eventId, incomingEventId);
  }

  public void settle(String outcomeWinnerId) {
    if (status != Status.PENDING) {
      throw new IllegalStateException(
          "Bet " + id + " is not PENDING; cannot settle. Current status: " + status);
    }
    this.status = Objects.equals(this.eventWinnerId, outcomeWinnerId) ? Status.WON : Status.LOST;
    this.settledAt = Instant.now();
  }
}
