package org.padelleague;

import static io.restassured.RestAssured.given;
import static io.restassured.RestAssured.when;

import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

@QuarkusTest
class ErrorTest extends ApiTest {

    @ParameterizedTest
    @ValueSource(strings = {"/api/users", "/api/matches"})
    void malformedBodies(String path) {
        for (String body : new String[] {"{", "not json", "[]", "\"text\"", "null", "{\"name\":"}) {
            isError(post(path, body), 400);
            isError(put(path + "/1", body), 400);
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"/api/users", "/api/matches"})
    void missingBody(String path) {
        isError(given().contentType(ContentType.JSON).post(path).then(), 400);
        isError(given().contentType(ContentType.JSON).put(path + "/1").then(), 400);
        isError(given().noContentType().post(path).then(), 400);
        isError(given().noContentType().put(path + "/1").then(), 400);
    }

    @Test
    void wrongContentType() {
        isError(given().contentType(ContentType.TEXT).body("text").post("/api/users").then(), 415);
    }

    @Test
    void unexpectedErrorHidesDetails() {
        isError(when().get("/test-faults").then(), 500);
    }
}
