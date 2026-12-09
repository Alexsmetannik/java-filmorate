package ru.yandex.practicum.filmorate.storage.user;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;
import ru.yandex.practicum.filmorate.model.User;

import java.sql.Date;
import java.sql.PreparedStatement;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

@Repository
@RequiredArgsConstructor
public class UserDbStorage implements UserStorage {

    private final JdbcTemplate jdbc;
    private final RowMapper<User> userRowMapper = (rs, rowNum) -> User.builder()
            .id(rs.getLong("id"))
            .email(rs.getString("email"))
            .login(rs.getString("login"))
            .name(rs.getString("name"))
            .birthday(rs.getDate("birthday").toLocalDate())
            .build();

    @Override
    public User add(User user) {
        String sql = "INSERT INTO users (email, login, name, birthday) VALUES (?, ?, ?, ?)";
        KeyHolder kh = new GeneratedKeyHolder();
        jdbc.update(con -> {
            PreparedStatement ps = con.prepareStatement(sql, new String[]{"id"});
            ps.setString(1, user.getEmail());
            ps.setString(2, user.getLogin());
            ps.setString(3, user.getName());
            ps.setDate(4, Date.valueOf(user.getBirthday()));
            return ps;
        }, kh);
        user.setId(Objects.requireNonNull(kh.getKey()).longValue());
        return user;
    }

    @Override
    public User update(User user) {
        jdbc.update("UPDATE users SET email=?, login=?, name=?, birthday=? WHERE id=?",
                user.getEmail(), user.getLogin(), user.getName(),
                Date.valueOf(user.getBirthday()), user.getId());
        return user;
    }

    @Override
    public Optional<User> findById(Long id) {
        List<User> list = jdbc.query("SELECT * FROM users WHERE id=?", userRowMapper, id);
        if (list.isEmpty()) return Optional.empty();
        User user = list.getFirst();
        loadFriends(user);
        return Optional.of(user);
    }

    @Override
    public List<User> findAll() {
        List<User> users = jdbc.query("SELECT * FROM users", userRowMapper);
        for (User u : users) loadFriends(u);
        return users;
    }

    private void loadFriends(User user) {
        String sql = "SELECT friend_id FROM friends WHERE user_id=?";
        user.setFriends(new HashSet<>(jdbc.queryForList(sql, Long.class, user.getId())));
    }


    @Override
    public boolean deleteById(Long id) {
        return jdbc.update("DELETE FROM users WHERE id=?", id) > 0;
    }

    @Override
    public void addFriendRequest(Long userId, Long friendId) {
        jdbc.update("MERGE INTO friends (user_id, friend_id, is_accept_friendship) " +
                "KEY(user_id, friend_id) VALUES (?, ?, FALSE)", userId, friendId);
    }

    @Override
    public void acceptFriendRequest(Long userId, Long friendId) {
        jdbc.update("UPDATE friends SET is_accept_friendship = TRUE " +
                "WHERE user_id = ? AND friend_id = ?", userId, friendId);
        jdbc.update("MERGE INTO friends (user_id, friend_id, is_accept_friendship) " +
                "KEY(user_id, friend_id) VALUES (?, ?, TRUE)", friendId, userId);
    }

    @Override
    public void removeFriend(Long userId, Long friendId) {
        jdbc.update("DELETE FROM friends WHERE user_id = ? AND friend_id = ?", userId, friendId);
        jdbc.update("DELETE FROM friends WHERE user_id = ? AND friend_id = ? AND is_accept_friendship = TRUE",
                friendId, userId);
    }

    @Override
    public List<User> findFriends(Long userId) {
        String sql = "SELECT DISTINCT u.* FROM users u " +
                "JOIN friends f ON (u.id = f.friend_id AND f.user_id = ?)" +
                " OR (u.id = f.user_id AND f.friend_id = ? AND f.is_accept_friendship = TRUE) " +
                "WHERE u.id != ? ORDER BY u.id";
        return jdbc.query(sql, userRowMapper, userId, userId, userId);
    }

    @Override
    public List<User> findCommonFriends(Long userId, Long otherId) {
        String sql = "SELECT u.* FROM users u " +
                "JOIN friends f1 ON u.id = f1.friend_id " +
                "JOIN friends f2 ON u.id = f2.friend_id " +
                "WHERE f1.user_id = ? " +
                "  AND f2.user_id = ? " +
                "ORDER BY u.id";
        return jdbc.query(sql, userRowMapper, userId, otherId);
    }
}
