Feature: Bet settlement from event outcome

  End-to-end: HTTP publish → Kafka → matcher → RocketMQ → settle in DB.

  Scenario: Settle all pending bets when the event outcome is received
    Given pending bets exist for event "evt-001"
    When an event outcome is published for event "evt-001" with winner "team-a"
    Then the response is 202 Accepted with the submitted correlation id echoed
    And within 30 seconds all bets for event "evt-001" are settled with WON for winner "team-a" and LOST otherwise
    And bets for other events remain PENDING
