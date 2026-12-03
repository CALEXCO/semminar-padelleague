package org.padelleague;

import static io.restassured.RestAssured.when;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.endsWith;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.not;

import io.quarkus.test.junit.QuarkusTest;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

@QuarkusTest
class UserApiTest extends ApiTest {

    @Test
    void createsAndGets() {
        var response = post("/api/users", "{\"name\":\"  Ana  \",\"level\":\"ADVANCED\"}").statusCode(201);
        long id = response.extract().jsonPath().getLong("id");
        response.header("Location", endsWith("/api/users/" + id));
        when().get("/api/users/" + id).then().statusCode(200)
                .body("id", equalTo((int) id)).body("name", equalTo("Ana")).body("level", equalTo("ADVANCED"));
    }

    @Test
    void ignoresClientId() {
        post("/api/users", "{\"id\":987654,\"name\":\"Ana\",\"level\":\"BEGINNER\"}")
                .statusCode(201).body("id", not(equalTo(987654)));
    }

    @Test
    void acceptsLongestName() {
        post("/api/users", "{\"name\":\" %s \",\"level\":\"INTERMEDIATE\"}".formatted("a".repeat(100))).statusCode(201);
    }

    static Stream<String> invalidUsers() {
        return Stream.of(
                "{}",
                "{\"level\":\"BEGINNER\"}",
                "{\"name\":\"   \",\"level\":\"BEGINNER\"}",
                "{\"name\":\"%s\",\"level\":\"BEGINNER\"}".formatted("a".repeat(101)),
                "{\"name\":\"a\\u0000b\",\"level\":\"BEGINNER\"}",
                "{\"name\":\"Ana\"}",
                "{\"name\":\"Ana\",\"level\":\"EXPERT\"}",
                "{\"name\":\"Ana\",\"level\":\"\"}",
                "{\"name\":\"Ana\",\"level\":0}");
    }

    @ParameterizedTest
    @MethodSource("invalidUsers")
    void rejectsInvalid(String body) {
        isError(post("/api/users", body), 400);
        when().get("/api/users").then().body("$", empty());

        long id = createUser("Ana");
        isError(put("/api/users/" + id, body), 400);
        when().get("/api/users/" + id).then().body("name", equalTo("Ana")).body("level", equalTo("BEGINNER"));
    }

    @Test
    void listsInIdOrder() {
        when().get("/api/users").then().statusCode(200).body("$", empty());
        long first = createUser("Zoe");
        long second = createUser("Ana");
        put("/api/users/" + first, "{\"name\":\"Zoe B\",\"level\":\"ADVANCED\"}").statusCode(200);
        when().get("/api/users").then().statusCode(200).body("id", contains((int) first, (int) second));
    }

    @Test
    void updates() {
        long id = createUser("Ana");
        put("/api/users/" + id, "{\"name\":\" Eva \",\"level\":\"ADVANCED\"}").statusCode(200)
                .body("id", equalTo((int) id)).body("name", equalTo("Eva")).body("level", equalTo("ADVANCED"));
        when().get("/api/users/" + id).then().body("name", equalTo("Eva")).body("level", equalTo("ADVANCED"));
    }

    @Test
    void deletes() {
        long id = createUser("Ana");
        when().delete("/api/users/" + id).then().statusCode(204);
        isError(when().get("/api/users/" + id).then(), 404);
    }

    @ParameterizedTest
    @ValueSource(strings = {"999999", "abc"})
    void unknownId(String id) {
        isError(when().get("/api/users/" + id).then(), 404);
        isError(when().delete("/api/users/" + id).then(), 404);
        isError(put("/api/users/" + id, "{\"name\":\"Ana\",\"level\":\"BEGINNER\"}"), 404);
        when().get("/api/users").then().body("$", empty());
    }
}
