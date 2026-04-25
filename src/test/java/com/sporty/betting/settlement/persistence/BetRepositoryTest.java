package com.sporty.betting.settlement.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import com.sporty.betting.settlement.domain.Bet;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

@DataJpaTest
class BetRepositoryTest {

  @Autowired BetRepository repository;

  @Test
  void findsSeededPendingBetsForEvent001() {
    var bets = repository.findByEventIdAndStatus("evt-001", Bet.Status.PENDING);

    assertThat(bets).hasSize(3);
    assertThat(bets).allMatch(b -> b.getStatus() == Bet.Status.PENDING);
    assertThat(bets).extracting("id").containsExactlyInAnyOrder("bet-001", "bet-002", "bet-003");
  }

  @Test
  void findsNothingForUnknownEvent() {
    assertThat(repository.findByEventIdAndStatus("unknown-event", Bet.Status.PENDING)).isEmpty();
  }
}
