package com.sporty.betting.settlement.kafka;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import com.sporty.betting.settlement.messaging.event.EventOutcomePublished;
import com.sporty.betting.settlement.messaging.kafka.EventOutcomeProducer;
import com.sporty.betting.settlement.observability.CorrelationIdFilter;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.slf4j.MDC;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.messaging.Message;

class EventOutcomeProducerTest {

  @SuppressWarnings("unchecked")
  private final KafkaTemplate<String, EventOutcomePublished> kafkaTemplate =
      mock(KafkaTemplate.class);

  private final EventOutcomeProducer producer = new EventOutcomeProducer(kafkaTemplate);

  @AfterEach
  void clearMdc() {
    MDC.clear();
  }

  @Test
  void publishes_withEventIdAsKey_andCorrelationIdHeaderFromMdc() {
    MDC.put(CorrelationIdFilter.MDC_KEY, "cid-xyz");
    var event = EventOutcomePublished.of("evt-001", "Liverpool vs Arsenal", "team-a");

    producer.publish(event);

    @SuppressWarnings("unchecked")
    ArgumentCaptor<Message<EventOutcomePublished>> captor = ArgumentCaptor.forClass(Message.class);
    verify(kafkaTemplate).send(captor.capture());
    Message<EventOutcomePublished> sent = captor.getValue();
    assertThat(sent.getHeaders().get(KafkaHeaders.TOPIC)).isEqualTo(EventOutcomeProducer.TOPIC);
    assertThat(sent.getHeaders().get(KafkaHeaders.KEY)).isEqualTo("evt-001");
    assertThat(sent.getHeaders().get(EventOutcomeProducer.CORRELATION_ID_HEADER))
        .isEqualTo("cid-xyz");
    assertThat(sent.getPayload()).isEqualTo(event);
  }

  @Test
  void publishes_emptyCorrelationId_whenMdcAbsent() {
    var event = EventOutcomePublished.of("evt-002", "Other", "team-b");

    producer.publish(event);

    verify(kafkaTemplate).send(any(Message.class));
  }
}
