package com.sporty.betting.settlement.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class BetTest {

  @Test
  void settle_setsWon_whenOutcomeWinnerMatches() {
    Bet bet = pendingBet("team-a");

    bet.settle("team-a");

    assertThat(bet.getStatus()).isEqualTo(Bet.Status.WON);
    assertThat(bet.getSettledAt()).isNotNull();
  }

  @Test
  void settle_setsLost_whenOutcomeWinnerDiffers() {
    Bet bet = pendingBet("team-a");

    bet.settle("team-b");

    assertThat(bet.getStatus()).isEqualTo(Bet.Status.LOST);
    assertThat(bet.getSettledAt()).isNotNull();
  }

  @Test
  void settle_rejects_whenBetAlreadySettled() {
    Bet bet = pendingBet("team-a");
    bet.settle("team-a");

    assertThatThrownBy(() -> bet.settle("team-a"))
        .isInstanceOf(IllegalStateException.class)
        .hasMessageContaining("PENDING");
  }

  @Test
  void isSettleableBy_trueForPendingMatchingEvent() {
    Bet bet = pendingBet("team-a");

    assertThat(bet.isSettleableBy("evt-1")).isTrue();
  }

  @Test
  void isSettleableBy_falseForDifferentEvent() {
    Bet bet = pendingBet("team-a");

    assertThat(bet.isSettleableBy("other-event")).isFalse();
  }

  @Test
  void isSettleableBy_falseWhenAlreadySettled() {
    Bet bet = pendingBet("team-a");
    bet.settle("team-a");

    assertThat(bet.isSettleableBy("evt-1")).isFalse();
  }

  private static Bet pendingBet(String winnerPick) {
    return Bet.builder()
        .id("bet-1")
        .userId("user-1")
        .eventId("evt-1")
        .eventMarketId("mkt-winner")
        .eventWinnerId(winnerPick)
        .betAmount(new BigDecimal("10.00"))
        .status(Bet.Status.PENDING)
        .build();
  }
}
