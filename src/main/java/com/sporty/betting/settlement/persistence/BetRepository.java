package com.sporty.betting.settlement.persistence;

import com.sporty.betting.settlement.domain.Bet;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BetRepository extends JpaRepository<Bet, String> {

  List<Bet> findByEventIdAndStatus(String eventId, Bet.Status status);
}
