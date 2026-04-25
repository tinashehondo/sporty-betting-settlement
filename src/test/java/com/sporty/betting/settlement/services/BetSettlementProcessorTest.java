package com.sporty.betting.settlement.services;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.sporty.betting.settlement.domain.Bet;
import com.sporty.betting.settlement.messaging.event.BetSettlementRequested;
import com.sporty.betting.settlement.persistence.BetRepository;
import java.math.BigDecimal;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class BetSettlementProcessorTest {

  private final BetRepository repository = mock(BetRepository.class);
  private final BetSettlementProcessor processor = new BetSettlementProcessor(repository);

  @Test
  void settles_pendingBet_asWon_whenWinnersMatch() {
    Bet bet = pendingBet("bet-1", "evt-1", "team-a");
    when(repository.findById("bet-1")).thenReturn(Optional.of(bet));
    var request = BetSettlementRequested.of("bet-1", "evt-1", "team-a");

    processor.process(request);

    assertThat(bet.getStatus()).isEqualTo(Bet.Status.WON);
    assertThat(bet.getSettledAt()).isNotNull();
    verify(repository).save(bet);
  }

  @Test
  void settles_pendingBet_asLost_whenWinnersDiffer() {
    Bet bet = pendingBet("bet-2", "evt-1", "team-a");
    when(repository.findById("bet-2")).thenReturn(Optional.of(bet));
    var request = BetSettlementRequested.of("bet-2", "evt-1", "team-b");

    processor.process(request);

    assertThat(bet.getStatus()).isEqualTo(Bet.Status.LOST);
    verify(repository).save(bet);
  }

  @Test
  void idempotent_noOp_whenBetAlreadySettled() {
    Bet bet = pendingBet("bet-3", "evt-1", "team-a");
    bet.settle("team-a");
    when(repository.findById("bet-3")).thenReturn(Optional.of(bet));
    var request = BetSettlementRequested.of("bet-3", "evt-1", "team-a");

    processor.process(request);

    verify(repository, never()).save(any());
  }

  @Test
  void skips_whenBetMissing() {
    when(repository.findById("nope")).thenReturn(Optional.empty());
    var request = BetSettlementRequested.of("nope", "evt-1", "team-a");

    processor.process(request);

    verify(repository, never()).save(any());
  }

  @Test
  void skips_whenSettlementEventIdDiffersFromBetEventId() {
    Bet bet = pendingBet("bet-5", "evt-1", "team-a");
    when(repository.findById("bet-5")).thenReturn(Optional.of(bet));
    var request = BetSettlementRequested.of("bet-5", "evt-other", "team-a");

    processor.process(request);

    assertThat(bet.getStatus()).isEqualTo(Bet.Status.PENDING);
    verify(repository, never()).save(any());
  }

  private static Bet pendingBet(String id, String eventId, String pickedWinner) {
    return Bet.builder()
        .id(id)
        .userId("user-" + id)
        .eventId(eventId)
        .eventMarketId("mkt-winner")
        .eventWinnerId(pickedWinner)
        .betAmount(new BigDecimal("10.00"))
        .status(Bet.Status.PENDING)
        .build();
  }
}
