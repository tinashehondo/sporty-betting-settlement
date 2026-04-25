package com.sporty.betting.settlement.messaging.rocketmq;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sporty.betting.settlement.messaging.event.BetSettlementRequested;
import com.sporty.betting.settlement.observability.CorrelationIdFilter;
import com.sporty.betting.settlement.services.BetSettlementProcessor;
import java.io.IOException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.common.message.MessageExt;
import org.apache.rocketmq.spring.annotation.ConsumeMode;
import org.apache.rocketmq.spring.annotation.MessageModel;
import org.apache.rocketmq.spring.annotation.RocketMQMessageListener;
import org.apache.rocketmq.spring.core.RocketMQListener;
import org.slf4j.MDC;
import org.springframework.stereotype.Component;

@Component
@RocketMQMessageListener(
    topic = BetSettlementProducer.TOPIC,
    consumerGroup = "bet-settlement-consumer",
    messageModel = MessageModel.CLUSTERING,
    consumeMode = ConsumeMode.CONCURRENTLY)
@RequiredArgsConstructor
@Slf4j
public class BetSettlementConsumer implements RocketMQListener<MessageExt> {

  private final BetSettlementProcessor processor;
  private final ObjectMapper objectMapper;

  @Override
  public void onMessage(MessageExt messageExt) {
    String correlationId = messageExt.getUserProperty(BetSettlementProducer.CORRELATION_ID_HEADER);
    if (correlationId != null && !correlationId.isBlank()) {
      MDC.put(CorrelationIdFilter.MDC_KEY, correlationId);
    }
    try {
      BetSettlementRequested settlement =
          objectMapper.readValue(messageExt.getBody(), BetSettlementRequested.class);
      log.info(
          "Consumed BetSettlementRequested betId={} messageId={}",
          settlement.betId(),
          settlement.messageId());
      processor.process(settlement);
    } catch (IOException e) {
      throw new IllegalStateException("Failed to deserialize BetSettlementRequested payload", e);
    } finally {
      MDC.remove(CorrelationIdFilter.MDC_KEY);
    }
  }
}
