package org.padelleague.match;

import io.quarkus.panache.common.Sort;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.LockModeType;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.BadRequestException;
import jakarta.ws.rs.NotFoundException;
import java.time.DateTimeException;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.temporal.ChronoUnit;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.padelleague.user.User;

@ApplicationScoped
public class MatchService {

    @Transactional
    public List<MatchResponse> list() {
        return Match.<Match>listAll(Sort.by("id")).stream().map(MatchResponse::from).toList();
    }

    @Transactional
    public MatchResponse get(long id) {
        Match match = Match.findById(id);
        return MatchResponse.from(found(match, id));
    }

    @Transactional
    public MatchResponse create(MatchRequest request) {
        Match match = new Match();
        apply(request, request.status() == null ? MatchStatus.SCHEDULED : request.status(), match);
        match.persistAndFlush();
        return MatchResponse.from(match);
    }

    @Transactional
    public MatchResponse update(long id, MatchRequest request) {
        if (request.status() == null) {
            throw new BadRequestException("status is required");
        }
        Match match = findLocked(id);
        apply(request, request.status(), match);
        Match.flush();
        return MatchResponse.from(match);
    }

    @Transactional
    public void delete(long id) {
        findLocked(id).delete();
    }

    private static void apply(MatchRequest request, MatchStatus status, Match match) {
        if (request.score() != null && status != MatchStatus.COMPLETED) {
            throw new BadRequestException("score is only allowed for a COMPLETED match");
        }
        Instant scheduledAt = parse(request.scheduledAt());
        checkPlayers(request);

        match.scheduledAt = scheduledAt;
        match.location = request.location();
        match.team1Player1Id = request.team1().get(0);
        match.team1Player2Id = request.team1().get(1);
        match.team2Player1Id = request.team2().get(0);
        match.team2Player2Id = request.team2().get(1);
        match.status = status;
        match.score = request.score();
    }

    private static Instant parse(String text) {
        try {
            OffsetDateTime value = OffsetDateTime.parse(text);
            if (value.getYear() >= 1 && value.getYear() <= 9999) {
                // PostgreSQL stores microseconds.
                return value.toInstant().truncatedTo(ChronoUnit.MICROS);
            }
        } catch (DateTimeException e) {
            // Reported below.
        }
        throw new BadRequestException("scheduledAt must be an ISO 8601 date and time with an offset");
    }

    private static void checkPlayers(MatchRequest request) {
        Set<Long> players = new HashSet<>(request.team1());
        players.addAll(request.team2());
        if (players.size() != 4) {
            throw new BadRequestException("A match needs four different users");
        }
        if (User.count("id in ?1", players) != 4) {
            throw new BadRequestException("A match can only include existing users");
        }
    }

    /** Locks the row so that concurrent updates and deletes see a clean 404. */
    private static Match findLocked(long id) {
        Match match = Match.findById(id, LockModeType.PESSIMISTIC_WRITE);
        return found(match, id);
    }

    private static Match found(Match match, long id) {
        if (match == null) {
            throw new NotFoundException("Match " + id + " not found");
        }
        return match;
    }
}
