package org.padelleague.match;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;

/** {@code scheduledAt} is text so that numeric timestamps and dates without an offset are rejected. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record MatchRequest(
        @NotNull String scheduledAt,
        // PostgreSQL text cannot hold NUL characters.
        @NotBlank @Size(max = 100) @Pattern(regexp = "[^\\x00]*", message = "must not contain NUL") String location,
        @NotNull @Size(min = 2, max = 2) List<@NotNull Long> team1,
        @NotNull @Size(min = 2, max = 2) List<@NotNull Long> team2,
        MatchStatus status,
        @Size(min = 1, max = 50) @Pattern(regexp = "[^\\x00]*", message = "must not contain NUL") String score) {

    public MatchRequest {
        location = location == null ? null : location.strip();
        score = score == null ? null : score.strip();
    }
}
