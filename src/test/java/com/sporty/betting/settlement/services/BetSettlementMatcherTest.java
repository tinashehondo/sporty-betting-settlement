package com.sporty.betting.settlement.services;

import static org.assertj.core.api.Assertions.assertThat;

import com.sporty.betting.settlement.domain.Bet;
import com.sporty.betting.settlement.messaging.event.BetSettlementRequested;
import com.sporty.betting.settlement.messaging.event.EventOutcomePublished;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;

class BetSettlementMatcherTest {

  private final BetSettlementMatcher matcher = new BetSettlementMatcher();

  @Test
  void producesSettlementRequests_onlyForPendingBetsMatchingEvent() {
    var outcome = EventOutcomePublished.of("evt-1", "Liverpool vs Arsenal", "team-a");
    List<Bet> candidates =
        List.of(
            bet("b1", "evt-1", "team-a", Bet.Status.PENDING),
            bet("b2", "evt-1", "team-b", Bet.Status.PENDING),
            bet("b3", "evt-2", "team-a", Bet.Status.PENDING),
            bet("b4", "evt-1", "team-a", Bet.Status.WON));

    List<BetSettlementRequested> settlements = matcher.match(outcome, candidates);

    assertThat(settlements).hasSize(2);
    assertThat(settlements)
        .extracting(BetSettlementRequested::betId)
        .containsExactlyInAnyOrder("b1", "b2");
    assertThat(settlements).allMatch(s -> s.eventId().equals("evt-1"));
    assertThat(settlements).allMatch(s -> s.outcomeWinnerId().equals("team-a"));
    assertThat(settlements)
        .allMatch(s -> s.schemaVersion() == BetSettlementRequested.CURRENT_SCHEMA_VERSION);
  }

  @Test
  void returnsEmpty_whenNoCandidates() {
    var outcome = EventOutcomePublished.of("evt-1", "name", "team-a");

    assertThat(matcher.match(outcome, List.of())).isEmpty();
  }

  @Test
  void returnsEmpty_whenAllCandidatesAreAlreadySettled() {
    var outcome = EventOutcomePublished.of("evt-1", "name", "team-a");
    var bets =
        List.of(
            bet("b1", "evt-1", "team-a", Bet.Status.WON),
            bet("b2", "evt-1", "team-b", Bet.Status.LOST));

    assertThat(matcher.match(outcome, bets)).isEmpty();
  }

  private static Bet bet(String id, String eventId, String pickedWinner, Bet.Status status) {
    return Bet.builder()
        .id(id)
        .userId("user-" + id)
        .eventId(eventId)
        .eventMarketId("mkt-winner")
        .eventWinnerId(pickedWinner)
        .betAmount(new BigDecimal("10.00"))
        .status(status)
        .build();
  }
}
