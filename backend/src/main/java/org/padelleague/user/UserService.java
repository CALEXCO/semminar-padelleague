package org.padelleague.user;

import io.quarkus.panache.common.Sort;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.LockModeType;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.ClientErrorException;
import jakarta.ws.rs.NotFoundException;
import jakarta.ws.rs.core.Response.Status;
import java.util.List;
import org.padelleague.match.Match;

@ApplicationScoped
public class UserService {

    @Transactional
    public List<UserResponse> list() {
        return User.<User>listAll(Sort.by("id")).stream().map(UserResponse::from).toList();
    }

    @Transactional
    public UserResponse get(long id) {
        User user = User.findById(id);
        return UserResponse.from(found(user, id));
    }

    @Transactional
    public UserResponse create(UserRequest request) {
        User user = new User();
        apply(request, user);
        user.persist();
        return UserResponse.from(user);
    }

    @Transactional
    public UserResponse update(long id, UserRequest request) {
        User user = findLocked(id);
        apply(request, user);
        return UserResponse.from(user);
    }

    @Transactional
    public void delete(long id) {
        User user = findLocked(id);
        if (Match.involves(id)) {
            throw new ClientErrorException("User " + id + " is in a match and cannot be deleted", Status.CONFLICT);
        }
        user.delete();
        // Surface a foreign-key violation here if a match was created meanwhile.
        User.flush();
    }

    /** Locks the row so that concurrent updates and deletes see a clean 404. */
    private static User findLocked(long id) {
        User user = User.findById(id, LockModeType.PESSIMISTIC_WRITE);
        return found(user, id);
    }

    private static User found(User user, long id) {
        if (user == null) {
            throw new NotFoundException("User " + id + " not found");
        }
        return user;
    }

    private static void apply(UserRequest request, User user) {
        user.name = request.name();
        user.level = request.level();
    }
}
