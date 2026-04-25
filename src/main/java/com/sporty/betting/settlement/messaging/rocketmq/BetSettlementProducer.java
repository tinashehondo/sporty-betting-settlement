package com.sporty.betting.settlement.messaging.rocketmq;

import com.sporty.betting.settlement.messaging.event.BetSettlementRequested;
import com.sporty.betting.settlement.observability.CorrelationIdFilter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.spring.core.RocketMQTemplate;
import org.slf4j.MDC;
import org.springframework.messaging.Message;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class BetSettlementProducer {

  public static final String TOPIC = "bet-settlements";
  public static final String CORRELATION_ID_HEADER = "correlationId";

  private final RocketMQTemplate rocketMQTemplate;

  public void send(BetSettlementRequested settlement) {
    String correlationId = MDC.get(CorrelationIdFilter.MDC_KEY);
    Message<BetSettlementRequested> message =
        MessageBuilder.withPayload(settlement)
            .setHeader(CORRELATION_ID_HEADER, correlationId == null ? "" : correlationId)
            .build();
    log.info(
        "Publishing BetSettlementRequested betId={} outcomeWinnerId={}",
        settlement.betId(),
        settlement.outcomeWinnerId());
    rocketMQTemplate.syncSend(TOPIC, message);
  }
}
