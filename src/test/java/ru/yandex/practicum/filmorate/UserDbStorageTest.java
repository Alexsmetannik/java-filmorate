package ru.yandex.practicum.filmorate;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.jdbc.JdbcTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.jdbc.Sql;
import ru.yandex.practicum.filmorate.model.User;
import ru.yandex.practicum.filmorate.storage.user.UserDbStorage;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@JdbcTest
@AutoConfigureTestDatabase
@Import(UserDbStorage.class)
@Sql(scripts = {"/schema.sql", "/data.sql"}, executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD)
public class UserDbStorageTest {

    @Autowired
    private UserDbStorage userStorage;

    @Autowired
    private JdbcTemplate jdbc;

    private User sampleUser(String login) {
        return User.builder()
                .email(login + "@example.com")
                .login(login)
                .name("Alex " + login)
                .birthday(LocalDate.of(1990, 1, 1))
                .build();
    }

    @Test
    void add_shouldPersistAndAssignId() {
        User saved = userStorage.add(sampleUser("alice"));
        assertThat(saved.getId()).isNotNull();

        Optional<User> found = userStorage.findById(saved.getId());
        assertThat(found).isPresent();
        assertThat(found.get())
                .hasFieldOrPropertyWithValue("login", "alice")
                .hasFieldOrPropertyWithValue("email", "alice@example.com")
                .hasFieldOrPropertyWithValue("name", "Alex alice")
                .hasFieldOrPropertyWithValue("birthday", LocalDate.of(1990, 1, 1));
    }

    @Test
    void findById_shouldReturnEmptyForMissingUser() {
        Optional<User> found = userStorage.findById(999_999L);
        assertThat(found).isEmpty();
    }

    @Test
    void findAll_shouldReturnAllUsers() {
        userStorage.add(sampleUser("bob"));
        userStorage.add(sampleUser("carol"));

        List<User> all = userStorage.findAll();

        assertThat(all).hasSize(2);
        assertThat(all).extracting(User::getLogin).containsExactlyInAnyOrder("bob", "carol");
    }

    @Test
    void update_shouldModifyExistingUser() {
        User saved = userStorage.add(sampleUser("dave"));
        saved.setEmail("dave.new@example.com");
        saved.setName("Dave Updated");
        saved.setBirthday(LocalDate.of(1985, 5, 20));
        userStorage.update(saved);

        Optional<User> reloaded = userStorage.findById(saved.getId());
        assertThat(reloaded).isPresent();
        assertThat(reloaded.get())
                .hasFieldOrPropertyWithValue("email", "dave.new@example.com")
                .hasFieldOrPropertyWithValue("name", "Dave Updated")
                .hasFieldOrPropertyWithValue("birthday", LocalDate.of(1985, 5, 20));
    }

    @Test
    void deleteById_shouldRemoveUser() {
        User saved = userStorage.add(sampleUser("eve"));
        boolean removed = userStorage.deleteById(saved.getId());

        assertThat(removed).isTrue();
        assertThat(userStorage.findById(saved.getId())).isEmpty();
    }

    @Test
    void deleteById_shouldReturnFalseForMissingUser() {
        boolean removed = userStorage.deleteById(999_999L);
        assertThat(removed).isFalse();
    }

    @Test
    void findById_shouldLoadFriends() {
        User alice = userStorage.add(sampleUser("alice"));
        User bob = userStorage.add(sampleUser("bob"));

        jdbc.update("INSERT INTO friends (user_id, friend_id, is_accept_friendship) VALUES (?, ?, ?)",
                alice.getId(), bob.getId(), true);

        Optional<User> reloaded = userStorage.findById(alice.getId());
        assertThat(reloaded).isPresent();
        assertThat(reloaded.get().getFriends()).containsExactly(bob.getId());
    }

    @Test
    void addFriendRequest_shouldBeIdempotent() {
        User alice = userStorage.add(sampleUser("alice"));
        User bob = userStorage.add(sampleUser("bob"));

        userStorage.addFriendRequest(alice.getId(), bob.getId());
        userStorage.addFriendRequest(alice.getId(), bob.getId());

        Integer rows =
                jdbc.queryForObject("SELECT COUNT(*) FROM friends WHERE user_id = ? AND friend_id = ?", Integer.class,
                        alice.getId(), bob.getId());
        assertThat(rows).isEqualTo(1);
    }

    @Test
    void removeFriend_shouldDeleteBothDirections() {
        User alice = userStorage.add(sampleUser("alice"));
        User bob = userStorage.add(sampleUser("bob"));

        userStorage.addFriendRequest(alice.getId(), bob.getId());
        userStorage.acceptFriendRequest(bob.getId(), alice.getId());
        userStorage.removeFriend(alice.getId(), bob.getId());

        assertThat(userStorage.findFriends(alice.getId())).isEmpty();
        assertThat(userStorage.findFriends(bob.getId())).isEmpty();
    }

    @Test
    void findFriends_shouldReturnEmptyForUserWithoutFriends() {
        User lonely = userStorage.add(sampleUser("lonely"));
        assertThat(userStorage.findFriends(lonely.getId())).isEmpty();
    }

    @Test
    void findCommonFriends_shouldReturnOnlyConfirmedCommonFriends() {
        User a = userStorage.add(sampleUser("a"));
        User b = userStorage.add(sampleUser("b"));
        User c = userStorage.add(sampleUser("c"));
        User d = userStorage.add(sampleUser("d"));

        userStorage.addFriendRequest(a.getId(), b.getId());
        userStorage.acceptFriendRequest(b.getId(), a.getId());
        userStorage.addFriendRequest(a.getId(), c.getId());
        userStorage.acceptFriendRequest(c.getId(), a.getId());
        userStorage.addFriendRequest(b.getId(), c.getId());
        userStorage.acceptFriendRequest(c.getId(), b.getId());
        userStorage.addFriendRequest(a.getId(), d.getId());

        List<User> common = userStorage.findCommonFriends(a.getId(), b.getId());
        assertThat(common).extracting(User::getId).containsExactly(c.getId());
    }

    @Test
    void findCommonFriends_shouldIgnoreUnconfirmedRequests() {
        User a = userStorage.add(sampleUser("a2"));
        User b = userStorage.add(sampleUser("b2"));
        User c = userStorage.add(sampleUser("c2"));

        userStorage.addFriendRequest(a.getId(), c.getId());
        userStorage.addFriendRequest(b.getId(), c.getId());

        List<User> common = userStorage.findCommonFriends(a.getId(), b.getId());
        assertThat(common).isEmpty();
    }
}
