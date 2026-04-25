package com.sporty.betting.settlement.messaging.kafka;

import com.sporty.betting.settlement.domain.Bet;
import com.sporty.betting.settlement.messaging.event.EventOutcomePublished;
import com.sporty.betting.settlement.messaging.rocketmq.BetSettlementProducer;
import com.sporty.betting.settlement.observability.CorrelationIdFilter;
import com.sporty.betting.settlement.persistence.BetRepository;
import com.sporty.betting.settlement.services.BetSettlementMatcher;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class EventOutcomeConsumer {

  private final BetRepository betRepository;
  private final BetSettlementMatcher matcher;
  private final BetSettlementProducer betSettlementProducer;

  @KafkaListener(topics = EventOutcomeProducer.TOPIC, groupId = "${spring.kafka.consumer.group-id}")
  public void onEventOutcome(
      @Payload EventOutcomePublished outcome,
      @Header(name = EventOutcomeProducer.CORRELATION_ID_HEADER, required = false)
          String correlationId) {
    if (correlationId != null && !correlationId.isBlank()) {
      MDC.put(CorrelationIdFilter.MDC_KEY, correlationId);
    }
    try {
      log.info(
          "Consumed event outcome eventId={} messageId={}", outcome.eventId(), outcome.messageId());
      var pending = betRepository.findByEventIdAndStatus(outcome.eventId(), Bet.Status.PENDING);
      var settlements = matcher.match(outcome, pending);
      log.info(
          "Matched {} pending bet(s) for event {}; publishing settlement requests",
          settlements.size(),
          outcome.eventId());
      settlements.forEach(betSettlementProducer::send);
    } finally {
      MDC.remove(CorrelationIdFilter.MDC_KEY);
    }
  }
}
