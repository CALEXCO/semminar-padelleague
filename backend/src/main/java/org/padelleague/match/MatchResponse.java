package org.padelleague.match;

import java.time.Instant;
import java.util.List;

public record MatchResponse(Long id, Instant scheduledAt, String location, List<Long> team1, List<Long> team2,
        MatchStatus status, String score) {

    static MatchResponse from(Match match) {
        return new MatchResponse(match.id, match.scheduledAt, match.location,
                List.of(match.team1Player1Id, match.team1Player2Id),
                List.of(match.team2Player1Id, match.team2Player2Id),
                match.status, match.score);
    }
}
