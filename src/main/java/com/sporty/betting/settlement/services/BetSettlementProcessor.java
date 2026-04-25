package com.sporty.betting.settlement.services;

import com.sporty.betting.settlement.domain.Bet;
import com.sporty.betting.settlement.messaging.event.BetSettlementRequested;
import com.sporty.betting.settlement.persistence.BetRepository;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Slf4j
public class BetSettlementProcessor {

  private final BetRepository betRepository;

  @Transactional
  public void process(BetSettlementRequested settlement) {
    Optional<Bet> maybeBet = betRepository.findById(settlement.betId());
    if (maybeBet.isEmpty()) {
      log.warn("No bet found for betId={}; skipping", settlement.betId());
      return;
    }
    Bet bet = maybeBet.get();
    if (!bet.isSettleableBy(settlement.eventId())) {
      log.info(
          "Bet {} not settleable for event {} (status={}); idempotent no-op",
          bet.getId(),
          settlement.eventId(),
          bet.getStatus());
      return;
    }
    bet.settle(settlement.outcomeWinnerId());
    betRepository.save(bet);
    log.info("Settled bet {} as {} at {}", bet.getId(), bet.getStatus(), bet.getSettledAt());
  }
}
