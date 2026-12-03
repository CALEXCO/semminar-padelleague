package org.padelleague;

import static io.restassured.RestAssured.when;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.endsWith;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;

import io.quarkus.test.junit.QuarkusTest;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

@QuarkusTest
class MatchApiTest extends ApiTest {

    private static final String DATE = "\"2026-06-01T18:00:00Z\"";

    private final List<Long> users = new ArrayList<>();

    @BeforeEach
    void addUsers() {
        users.clear();
        for (String name : new String[] {"Ana", "Eva", "Leo", "Max"}) {
            users.add(createUser(name));
        }
    }

    @Test
    void createsAndGets() {
        String body = body(DATE, "\" Court 1 \"", team(3, 0), team(2, 1), "\"COMPLETED\"", "\" 6-4 6-3 \"");
        var response = post("/api/matches", body).statusCode(201);
        long id = response.extract().jsonPath().getLong("id");
        response.header("Location", endsWith("/api/matches/" + id));
        when().get("/api/matches/" + id).then().statusCode(200)
                .body("id", equalTo((int) id))
                .body("scheduledAt", equalTo("2026-06-01T18:00:00Z"))
                .body("location", equalTo("Court 1"))
                .body("team1", contains(id(3), id(0)))
                .body("team2", contains(id(2), id(1)))
                .body("status", equalTo("COMPLETED"))
                .body("score", equalTo("6-4 6-3"));
    }

    @Test
    void statusDefaultsToScheduled() {
        post("/api/matches", body(DATE, "\"Court 1\"", team(0, 1), team(2, 3), "null", "null"))
                .statusCode(201).body("status", equalTo("SCHEDULED")).body("score", nullValue());
    }

    @Test
    void completedWithoutScore() {
        post("/api/matches", body(DATE, "\"Court 1\"", team(0, 1), team(2, 3), "\"COMPLETED\"", "null")).statusCode(201);
    }

    @Test
    void keepsTheInstant() {
        String date = "\"2020-06-01T20:00:00.123456789+02:00\"";
        long id = post("/api/matches", body(date, "\"Court 1\"", team(0, 1), team(2, 3), "null", "null"))
                .statusCode(201).body("scheduledAt", equalTo("2020-06-01T18:00:00.123456Z"))
                .extract().jsonPath().getLong("id");
        when().get("/api/matches/" + id).then().body("scheduledAt", equalTo("2020-06-01T18:00:00.123456Z"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"null", "\"\"", "\"tomorrow\"", "\"2026-06-01\"", "\"2026-06-01T18:00:00\"",
            "1780336800", "\"2026-02-30T18:00:00Z\"", "\"+99999-01-01T00:00:00Z\""})
    void rejectsInvalidDate(String date) {
        rejected(body(date, "\"Court 1\"", team(0, 1), team(2, 3), "\"SCHEDULED\"", "null"));
    }

    @Test
    void rejectsInvalidLocation() {
        for (String location : new String[] {"null", "\"  \"", "\"" + "a".repeat(101) + "\"", "\"a\\u0000\""}) {
            rejected(body(DATE, location, team(0, 1), team(2, 3), "\"SCHEDULED\"", "null"));
        }
    }

    @Test
    void rejectsInvalidPlayers() {
        String one = "[" + users.get(2) + "]";
        String three = "[" + users.get(1) + "," + users.get(2) + "," + users.get(3) + "]";
        String unknown = "[" + users.get(2) + ",999999]";
        String withNull = "[" + users.get(2) + ",null]";
        String fraction = "[" + users.get(2) + "," + users.get(3) + ".5]";
        for (String team2 : new String[] {"null", "[]", one, three, unknown, withNull, fraction, team(2, 2), team(0, 2)}) {
            rejected(body(DATE, "\"Court 1\"", team(0, 1), team2, "\"SCHEDULED\"", "null"));
        }
        rejected(body(DATE, "\"Court 1\"", "null", team(2, 3), "\"SCHEDULED\"", "null"));
        rejected(body(DATE, "\"Court 1\"", one, team(2, 3), "\"SCHEDULED\"", "null"));
    }

    @Test
    void rejectsInvalidStatusOrScore() {
        rejected(body(DATE, "\"Court 1\"", team(0, 1), team(2, 3), "\"UNKNOWN\"", "null"));
        rejected(body(DATE, "\"Court 1\"", team(0, 1), team(2, 3), "\"COMPLETED\"", "\"  \""));
        rejected(body(DATE, "\"Court 1\"", team(0, 1), team(2, 3), "\"COMPLETED\"", "\"" + "6".repeat(51) + "\""));
        for (String status : new String[] {"null", "\"SCHEDULED\"", "\"CANCELLED\""}) {
            rejected(body(DATE, "\"Court 1\"", team(0, 1), team(2, 3), status, "\"6-4\""));
        }
    }

    @Test
    void listsInIdOrder() {
        when().get("/api/matches").then().statusCode(200).body("$", empty());
        int first = (int) createMatch();
        int second = (int) createMatch();
        put("/api/matches/" + first, valid()).statusCode(200);
        when().get("/api/matches").then().statusCode(200).body("id", contains(first, second));
    }

    @Test
    void updatesEveryField() {
        long id = createMatch();
        String completed = body("\"2027-01-02T10:00:00Z\"", "\"Court 2\"", team(3, 2), team(1, 0), "\"COMPLETED\"", "\"6-0 6-0\"");
        put("/api/matches/" + id, completed).statusCode(200).body("id", equalTo((int) id));
        when().get("/api/matches/" + id).then()
                .body("scheduledAt", equalTo("2027-01-02T10:00:00Z")).body("location", equalTo("Court 2"))
                .body("team1", contains(id(3), id(2))).body("team2", contains(id(1), id(0)))
                .body("status", equalTo("COMPLETED")).body("score", equalTo("6-0 6-0"));
        // Any status change is allowed, and the omitted score is cleared.
        put("/api/matches/" + id, valid()).statusCode(200).body("status", equalTo("SCHEDULED")).body("score", nullValue());
    }

    @Test
    void updateNeedsStatus() {
        long id = createMatch();
        isError(put("/api/matches/" + id, body(DATE, "\"Court 9\"", team(0, 1), team(2, 3), "null", "null")), 400);
        when().get("/api/matches/" + id).then().body("location", equalTo("Court 1"));
    }

    @Test
    void deletesAndKeepsUsers() {
        long id = createMatch();
        when().delete("/api/matches/" + id).then().statusCode(204);
        isError(when().get("/api/matches/" + id).then(), 404);
        when().get("/api/users").then().body("$", hasSize(4));
    }

    @ParameterizedTest
    @ValueSource(strings = {"999999", "abc"})
    void unknownId(String id) {
        isError(when().get("/api/matches/" + id).then(), 404);
        isError(when().delete("/api/matches/" + id).then(), 404);
        isError(put("/api/matches/" + id, valid()), 404);
        when().get("/api/matches").then().body("$", empty());
    }

    @ParameterizedTest
    @CsvSource({"0, SCHEDULED", "1, SCHEDULED", "2, COMPLETED", "3, CANCELLED"})
    void protectsUsersInMatches(int player, String status) {
        long match = post("/api/matches", body(DATE, "\"Court 1\"", team(0, 1), team(2, 3), "\"" + status + "\"", "null"))
                .statusCode(201).extract().jsonPath().getLong("id");
        long user = users.get(player);
        isError(when().delete("/api/users/" + user).then(), 409);
        when().get("/api/users/" + user).then().statusCode(200);
        when().get("/api/matches/" + match).then().statusCode(200);

        when().delete("/api/matches/" + match).then().statusCode(204);
        when().delete("/api/users/" + user).then().statusCode(204);
    }

    @Test
    void databaseViolationIsAConflict() {
        createMatch();
        isError(when().delete("/test-faults/users/" + users.get(0)).then(), 409);
        when().get("/api/users/" + users.get(0)).then().statusCode(200);
    }

    /** Checks that both create and update refuse the body and store nothing. */
    private void rejected(String body) {
        isError(post("/api/matches", body), 400);
        when().get("/api/matches").then().body("$", empty());

        long id = createMatch();
        isError(put("/api/matches/" + id, body), 400);
        when().get("/api/matches/" + id).then().body("location", equalTo("Court 1"))
                .body("team1", contains(id(0), id(1))).body("team2", contains(id(2), id(3)))
                .body("status", equalTo("SCHEDULED")).body("score", nullValue());
        when().delete("/api/matches/" + id).then().statusCode(204);
    }

    private long createMatch() {
        return post("/api/matches", valid()).statusCode(201).extract().jsonPath().getLong("id");
    }

    private String valid() {
        return body(DATE, "\"Court 1\"", team(0, 1), team(2, 3), "\"SCHEDULED\"", "null");
    }

    private int id(int index) {
        return users.get(index).intValue();
    }

    private String team(int first, int second) {
        return "[" + users.get(first) + "," + users.get(second) + "]";
    }

    /** Arguments are raw JSON values. */
    private static String body(String date, String location, String team1, String team2, String status, String score) {
        return """
                {"scheduledAt":%s,"location":%s,"team1":%s,"team2":%s,"status":%s,"score":%s}"""
                .formatted(date, location, team1, team2, status, score);
    }
}
