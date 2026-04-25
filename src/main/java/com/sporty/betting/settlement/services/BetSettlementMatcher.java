package com.sporty.betting.settlement.services;

import com.sporty.betting.settlement.domain.Bet;
import com.sporty.betting.settlement.messaging.event.BetSettlementRequested;
import com.sporty.betting.settlement.messaging.event.EventOutcomePublished;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class BetSettlementMatcher {

  public List<BetSettlementRequested> match(EventOutcomePublished outcome, List<Bet> candidates) {
    return candidates.stream()
        .filter(bet -> bet.isSettleableBy(outcome.eventId()))
        .map(
            bet ->
                BetSettlementRequested.of(bet.getId(), outcome.eventId(), outcome.eventWinnerId()))
        .toList();
  }
}
