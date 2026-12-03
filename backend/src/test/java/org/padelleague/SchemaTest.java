package org.padelleague;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import io.quarkus.test.junit.QuarkusTest;
import java.sql.SQLException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** The application starting at all proves that Hibernate accepts the migrated schema. */
@QuarkusTest
class SchemaTest extends ApiTest {

    private static final String CHECK_VIOLATION = "23514";

    @BeforeEach
    void addUsers() throws SQLException {
        for (int id = 1; id <= 4; id++) {
            sql("insert into users (id, name, level) values (%d, 'User', 'BEGINNER')".formatted(id));
        }
    }

    @Test
    void acceptsValidMatch() throws SQLException {
        sql(match("1, 2, 3, 4", "'COMPLETED'", "'6-4 6-3'"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"1, 1, 3, 4", "1, 2, 1, 4", "1, 2, 3, 1", "1, 2, 2, 4", "1, 2, 3, 2", "1, 2, 3, 3"})
    void rejectsRepeatedPlayers(String players) {
        assertCheckViolation(match(players, "'SCHEDULED'", "null"));
    }

    @Test
    void rejectsInvalidStatus() {
        assertCheckViolation(match("1, 2, 3, 4", "'UNKNOWN'", "null"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"'SCHEDULED'", "'CANCELLED'"})
    void rejectsScoreOnUnfinishedMatch(String status) {
        assertCheckViolation(match("1, 2, 3, 4", status, "'6-4'"));
    }

    @Test
    void rejectsInvalidLevel() {
        assertCheckViolation("insert into users (name, level) values ('User', 'UNKNOWN')");
    }

    private void assertCheckViolation(String statement) {
        assertEquals(CHECK_VIOLATION, assertThrows(SQLException.class, () -> sql(statement)).getSQLState());
    }

    private static String match(String players, String status, String score) {
        return """
                insert into matches (scheduled_at, location, team1_player1_id, team1_player2_id,
                    team2_player1_id, team2_player2_id, status, score)
                values (now(), 'Court 1', %s, %s, %s)""".formatted(players, status, score);
    }
}
