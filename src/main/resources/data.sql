INSERT INTO bet (id, user_id, event_id, event_market_id, event_winner_id, bet_amount, status, version, created_at) VALUES
  ('bet-001', 'user-001', 'evt-001', 'mkt-winner', 'team-a', 10.00, 'PENDING', 0, CURRENT_TIMESTAMP),
  ('bet-002', 'user-002', 'evt-001', 'mkt-winner', 'team-b', 20.00, 'PENDING', 0, CURRENT_TIMESTAMP),
  ('bet-003', 'user-003', 'evt-001', 'mkt-winner', 'team-a', 15.00, 'PENDING', 0, CURRENT_TIMESTAMP),
  ('bet-004', 'user-004', 'evt-002', 'mkt-winner', 'team-x', 25.00, 'PENDING', 0, CURRENT_TIMESTAMP);
