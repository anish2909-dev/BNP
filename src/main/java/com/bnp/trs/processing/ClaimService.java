package com.bnp.trs.processing;

import java.util.List;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ClaimService {

  private final JdbcTemplate jdbc;

  public ClaimService(JdbcTemplate jdbc) {
    this.jdbc = jdbc;
  }

  @Transactional
  public List<UUID> claimTransactions(String worker, int limit) {

    String sql =
        """
        WITH picked AS (
            SELECT id
            FROM transactions
            WHERE status IN ('RECEIVED', 'RETRY_PENDING', 'PROCESSING')
              AND (next_attempt_at IS NULL OR next_attempt_at <= now())
              AND (locked_until IS NULL OR locked_until < now())
            ORDER BY created_at
            LIMIT ?
            FOR UPDATE SKIP LOCKED
        )
        UPDATE transactions t
        SET status = 'PROCESSING',
            lock_owner = ?,
            locked_until = now() + interval '60 seconds',
            updated_at = now(),
            version = version + 1
        FROM picked p
        WHERE t.id = p.id
        RETURNING t.id
        """;

    return jdbc.query(sql, (rs, rowNum) -> rs.getObject(1, UUID.class), limit, worker);
  }

  @Transactional
  public List<UUID> claimOutbox(String worker, int limit) {

    String sql =
        """
        WITH picked AS (
            SELECT id
            FROM outbox_events
            WHERE status IN ('PENDING', 'PROCESSING')
              AND (next_attempt_at IS NULL OR next_attempt_at <= now())
              AND (locked_until IS NULL OR locked_until < now())
            ORDER BY created_at
            LIMIT ?
            FOR UPDATE SKIP LOCKED
        )
        UPDATE outbox_events o
        SET status = 'PROCESSING',
            lock_owner = ?,
            locked_until = now() + interval '60 seconds'
        FROM picked p
        WHERE o.id = p.id
        RETURNING o.id
        """;

    return jdbc.query(sql, (rs, rowNum) -> rs.getObject(1, UUID.class), limit, worker);
  }
}
