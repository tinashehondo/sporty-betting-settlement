package com.sporty.betting.settlement.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.sporty.betting.settlement.messaging.event.EventOutcomePublished;
import com.sporty.betting.settlement.messaging.kafka.EventOutcomeProducer;
import com.sporty.betting.settlement.observability.CorrelationIdFilter;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(controllers = EventOutcomeController.class)
@org.springframework.context.annotation.Import(CorrelationIdFilter.class)
class EventOutcomeControllerTest {

  @Autowired MockMvc mockMvc;
  @MockitoBean EventOutcomeProducer producer;

  @Test
  void accepts_validRequest_publishesEventAndEchoesCorrelationId() throws Exception {
    mockMvc
        .perform(
            post("/api/event-outcomes")
                .contentType(MediaType.APPLICATION_JSON)
                .header(CorrelationIdFilter.HEADER, "cid-abc")
                .content(
                    """
                    {"eventId":"evt-001","eventName":"Liverpool vs Arsenal","eventWinnerId":"team-a"}
                    """))
        .andExpect(status().isAccepted())
        .andExpect(header().string(CorrelationIdFilter.HEADER, "cid-abc"));

    var captor = ArgumentCaptor.forClass(EventOutcomePublished.class);
    verify(producer).publish(captor.capture());
    EventOutcomePublished published = captor.getValue();
    assertThat(published.eventId()).isEqualTo("evt-001");
    assertThat(published.eventName()).isEqualTo("Liverpool vs Arsenal");
    assertThat(published.eventWinnerId()).isEqualTo("team-a");
    assertThat(published.schemaVersion()).isEqualTo(EventOutcomePublished.CURRENT_SCHEMA_VERSION);
    assertThat(published.messageId()).isNotNull();
    assertThat(published.occurredAt()).isNotNull();
  }

  @Test
  void rejects_blankFields_returnsBadRequest() throws Exception {
    mockMvc
        .perform(
            post("/api/event-outcomes")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"eventId\":\"\",\"eventName\":\"\",\"eventWinnerId\":\"\"}"))
        .andExpect(status().isBadRequest());
  }
}
