package com.sporty.betting.settlement.messaging.kafka;

import com.sporty.betting.settlement.messaging.event.EventOutcomePublished;
import com.sporty.betting.settlement.observability.CorrelationIdFilter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.messaging.Message;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class EventOutcomeProducer {

  public static final String TOPIC = "event-outcomes";
  public static final String CORRELATION_ID_HEADER = "correlation-id";

  private final KafkaTemplate<String, EventOutcomePublished> kafkaTemplate;

  public void publish(EventOutcomePublished event) {
    String correlationId = MDC.get(CorrelationIdFilter.MDC_KEY);
    Message<EventOutcomePublished> message =
        MessageBuilder.withPayload(event)
            .setHeader(KafkaHeaders.TOPIC, TOPIC)
            .setHeader(KafkaHeaders.KEY, event.eventId())
            .setHeader(CORRELATION_ID_HEADER, correlationId == null ? "" : correlationId)
            .build();
    log.info(
        "Publishing EventOutcomePublished messageId={} eventId={}",
        event.messageId(),
        event.eventId());
    kafkaTemplate.send(message);
  }
}
