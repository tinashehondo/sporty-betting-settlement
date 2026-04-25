package com.sporty.betting.settlement.api;

import com.sporty.betting.settlement.messaging.event.EventOutcomePublished;
import com.sporty.betting.settlement.messaging.kafka.EventOutcomeProducer;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/event-outcomes")
@RequiredArgsConstructor
@Slf4j
public class EventOutcomeController {

  private final EventOutcomeProducer producer;

  @PostMapping
  public ResponseEntity<Void> publish(@Valid @RequestBody EventOutcomeRequest request) {
    var event =
        EventOutcomePublished.of(request.eventId(), request.eventName(), request.eventWinnerId());
    log.info("Received event outcome for eventId={}", event.eventId());
    producer.publish(event);
    return ResponseEntity.accepted().build();
  }
}
