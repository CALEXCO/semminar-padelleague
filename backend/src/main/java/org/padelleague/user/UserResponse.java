package org.padelleague.user;

public record UserResponse(Long id, String name, Level level) {

    static UserResponse from(User user) {
        return new UserResponse(user.id, user.name, user.level);
    }
}
