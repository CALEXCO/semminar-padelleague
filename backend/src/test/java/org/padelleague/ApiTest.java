package org.padelleague;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.emptyOrNullString;
import static org.hamcrest.Matchers.not;

import io.restassured.http.ContentType;
import io.restassured.response.ValidatableResponse;
import jakarta.inject.Inject;
import java.sql.SQLException;
import javax.sql.DataSource;
import org.junit.jupiter.api.BeforeEach;

/** Shared helpers; every test starts with empty tables. */
public abstract class ApiTest {

    @Inject
    protected DataSource dataSource;

    @BeforeEach
    void cleanTables() throws SQLException {
        sql("truncate matches, users");
    }

    protected void sql(String statement) throws SQLException {
        try (var connection = dataSource.getConnection(); var s = connection.createStatement()) {
            s.execute(statement);
        }
    }

    protected static ValidatableResponse post(String path, String body) {
        return given().contentType(ContentType.JSON).body(body).post(path).then();
    }

    protected static ValidatableResponse put(String path, String body) {
        return given().contentType(ContentType.JSON).body(body).put(path).then();
    }

    protected static ValidatableResponse isError(ValidatableResponse response, int status) {
        String body = response.statusCode(status).contentType(ContentType.JSON)
                .body("message", not(emptyOrNullString())).extract().asString();
        for (String leak : new String[] {"Exception", "org.padelleague", "com.fasterxml", "insert into", "secret-detail"}) {
            if (body.contains(leak)) {
                throw new AssertionError("Leaks internal details: " + body);
            }
        }
        return response;
    }

    protected static long createUser(String name) {
        return post("/api/users", "{\"name\":\"%s\",\"level\":\"BEGINNER\"}".formatted(name))
                .statusCode(201).extract().jsonPath().getLong("id");
    }
}
