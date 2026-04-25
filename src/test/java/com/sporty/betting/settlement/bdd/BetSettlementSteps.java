package com.sporty.betting.settlement.bdd;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import com.sporty.betting.settlement.api.EventOutcomeRequest;
import com.sporty.betting.settlement.domain.Bet;
import com.sporty.betting.settlement.observability.CorrelationIdFilter;
import com.sporty.betting.settlement.persistence.BetRepository;
import io.cucumber.java.en.And;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

public class BetSettlementSteps {

  @Autowired TestRestTemplate restTemplate;
  @Autowired BetRepository betRepository;

  private String correlationId;
  private ResponseEntity<Void> response;

  @Given("pending bets exist for event {string}")
  public void pendingBetsExistForEvent(String eventId) {
    List<Bet> pending = betRepository.findByEventIdAndStatus(eventId, Bet.Status.PENDING);
    assertThat(pending).as("seeded pending bets for %s", eventId).isNotEmpty();
  }

  @When("an event outcome is published for event {string} with winner {string}")
  public void publishOutcome(String eventId, String winnerId) {
    correlationId = "cid-" + UUID.randomUUID();
    HttpHeaders headers = new HttpHeaders();
    headers.setContentType(MediaType.APPLICATION_JSON);
    headers.set(CorrelationIdFilter.HEADER, correlationId);
    EventOutcomeRequest body = new EventOutcomeRequest(eventId, "Test Event " + eventId, winnerId);

    response =
        restTemplate.postForEntity(
            "/api/event-outcomes", new HttpEntity<>(body, headers), Void.class);
  }

  @Then("the response is 202 Accepted with the submitted correlation id echoed")
  public void responseAccepted() {
    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.ACCEPTED);
    assertThat(response.getHeaders().getFirst(CorrelationIdFilter.HEADER)).isEqualTo(correlationId);
  }

  @And(
      "within {int} seconds all bets for event {string} are settled with WON for winner {string}"
          + " and LOST otherwise")
  public void allBetsSettled(int seconds, String eventId, String winnerId) {
    await()
        .atMost(Duration.ofSeconds(seconds))
        .untilAsserted(
            () -> {
              List<Bet> bets = betsForEvent(eventId);
              assertThat(bets).isNotEmpty();
              assertThat(bets)
                  .allSatisfy(
                      bet -> {
                        assertThat(bet.getStatus()).isIn(Bet.Status.WON, Bet.Status.LOST);
                        assertThat(bet.getSettledAt()).isNotNull();
                        Bet.Status expected =
                            bet.getEventWinnerId().equals(winnerId)
                                ? Bet.Status.WON
                                : Bet.Status.LOST;
                        assertThat(bet.getStatus()).isEqualTo(expected);
                      });
            });
  }

  @And("bets for other events remain PENDING")
  public void otherEventsPending() {
    List<Bet> others =
        betRepository.findAll().stream().filter(b -> !b.getEventId().equals("evt-001")).toList();
    assertThat(others).isNotEmpty();
    assertThat(others).allMatch(b -> b.getStatus() == Bet.Status.PENDING);
  }

  private List<Bet> betsForEvent(String eventId) {
    return betRepository.findAll().stream().filter(b -> b.getEventId().equals(eventId)).toList();
  }
}
