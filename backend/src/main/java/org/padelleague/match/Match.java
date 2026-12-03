package org.padelleague.match;

import io.quarkus.hibernate.orm.panache.PanacheEntityBase;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

/** Players are plain ids: the API only exposes ids and the database enforces the foreign keys. */
@Entity
@Table(name = "matches")
public class Match extends PanacheEntityBase {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    @Column(name = "scheduled_at", nullable = false)
    public Instant scheduledAt;

    @Column(nullable = false, length = 100)
    public String location;

    @Column(name = "team1_player1_id", nullable = false)
    public Long team1Player1Id;

    @Column(name = "team1_player2_id", nullable = false)
    public Long team1Player2Id;

    @Column(name = "team2_player1_id", nullable = false)
    public Long team2Player1Id;

    @Column(name = "team2_player2_id", nullable = false)
    public Long team2Player2Id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    public MatchStatus status;

    @Column(length = 50)
    public String score;

    public static boolean involves(long userId) {
        return count("team1Player1Id = ?1 or team1Player2Id = ?1 or team2Player1Id = ?1 or team2Player2Id = ?1",
                userId) > 0;
    }
}
