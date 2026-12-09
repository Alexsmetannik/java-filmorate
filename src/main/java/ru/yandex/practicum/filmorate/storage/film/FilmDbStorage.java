package ru.yandex.practicum.filmorate.storage.film;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;
import ru.yandex.practicum.filmorate.model.Film;
import ru.yandex.practicum.filmorate.model.Genre;
import ru.yandex.practicum.filmorate.model.Mpa;

import java.sql.Date;
import java.sql.PreparedStatement;
import java.util.*;

@Repository("filmDbStorage")
@RequiredArgsConstructor
public class FilmDbStorage implements FilmStorage {

    private final JdbcTemplate jdbc;
    private final RowMapper<Film> filmRowMapper = (rs, rowNum) -> {
        Film f = new Film();
        f.setId(rs.getInt("id"));
        f.setName(rs.getString("name"));
        f.setDescription(rs.getString("description"));
        f.setReleaseDate(rs.getDate("release_date") != null
                ? rs.getDate("release_date").toLocalDate() : null);
        f.setDuration(rs.getInt("duration"));
        Integer mpaId = rs.getObject("mpa_id", Integer.class);
        if (mpaId != null) {
            f.setMpa(new Mpa(mpaId, rs.getString("mpa_rating")));
        }
        return f;
    };

    @Override
    public Film add(Film film) {
        String sql = "INSERT INTO films (name, description, release_date, duration, mpa_id) VALUES (?, ?, ?, ?, ?)";
        KeyHolder kh = new GeneratedKeyHolder();
        jdbc.update(con -> {
            PreparedStatement ps = con.prepareStatement(sql, new String[]{"id"});
            ps.setString(1, film.getName());
            ps.setString(2, film.getDescription());
            ps.setDate(3, film.getReleaseDate() != null ? Date.valueOf(film.getReleaseDate()) : null);
            ps.setInt(4, film.getDuration());
            ps.setObject(5, film.getMpa() != null ? film.getMpa().getId() : null);
            return ps;
        }, kh);
        film.setId(Objects.requireNonNull(kh.getKey()).intValue());
        saveGenres(film);
        return film;
    }

    @Override
    public Film update(Film film) {
        String sql = "UPDATE films SET name=?, description=?, release_date=?, duration=?, mpa_id=? WHERE id=?";
        jdbc.update(sql, film.getName(), film.getDescription(),
                film.getReleaseDate() != null ? Date.valueOf(film.getReleaseDate()) : null,
                film.getDuration(),
                film.getMpa() != null ? film.getMpa().getId() : null,
                film.getId());
        jdbc.update("DELETE FROM film_genre WHERE film_id=?", film.getId());
        saveGenres(film);
        return film;
    }

    private void saveGenres(Film film) {
        if (film.getGenres() == null) return;
        List<Genre> sorted = film.getGenres().stream()
                .sorted(Comparator.comparing(Genre::getId))
                .toList();

        for (Genre g : sorted) {
            jdbc.update("INSERT INTO film_genre (film_id, genre_id) VALUES (?, ?)", film.getId(), g.getId());
        }
    }

    @Override
    public Optional<Film> findById(Integer id) {
        String sql = "SELECT f.*, m.mpa_rating FROM films f LEFT JOIN film_mpa m ON f.mpa_id=m.id WHERE f.id=?";
        List<Film> list = jdbc.query(sql, filmRowMapper, id);
        if (list.isEmpty()) return Optional.empty();
        Film film = list.getFirst();
        loadGenres(film);
        loadLikes(film);
        return Optional.of(film);
    }

    @Override
    public List<Film> findAll() {
        String sql = "SELECT f.*, m.mpa_rating FROM films f LEFT JOIN film_mpa m ON f.mpa_id=m.id";
        List<Film> films = jdbc.query(sql, filmRowMapper);
        for (Film f : films) {
            loadGenres(f);
            loadLikes(f);
        }
        return films;
    }

    private void loadGenres(Film film) {
        String sql = "SELECT g.id, g.genre_type FROM genre g " +
                "JOIN film_genre fg ON g.id = fg.genre_id " +
                "WHERE fg.film_id = ? " +
                "ORDER BY g.id ASC";

        List<Genre> genres = jdbc.query(sql,
                (rs, rn) -> new Genre(rs.getInt("id"), rs.getString("genre_type")),
                film.getId());

        film.setGenres(new LinkedHashSet<>(genres));
    }

    private void loadLikes(Film film) {
        String sql = "SELECT user_id FROM likes WHERE film_id=?";
        film.setLikes(new HashSet<>(jdbc.queryForList(sql, Long.class, film.getId())));
    }

    @Override
    public boolean deleteById(Integer id) {
        return jdbc.update("DELETE FROM films WHERE id=?", id) > 0;
    }

    @Override
    public void addLike(Integer filmId, Long userId) {
        jdbc.update("MERGE INTO likes (film_id, user_id) KEY(film_id, user_id) VALUES (?, ?)", filmId, userId);
    }

    @Override
    public void removeLike(Integer filmId, Long userId) {
        jdbc.update("DELETE FROM likes WHERE film_id = ? AND user_id = ?", filmId, userId);
    }

    @Override
    public List<Film> findPopular(int limit) {
        String sql = "SELECT f.*, m.mpa_rating, COUNT(l.user_id) AS like_count " +
                "FROM films f " +
                "LEFT JOIN film_mpa m ON f.mpa_id = m.id " +
                "LEFT JOIN likes l ON l.film_id = f.id " +
                "GROUP BY f.id, m.id " +
                "ORDER BY like_count DESC, f.id ASC " +
                "LIMIT ?";
        List<Film> films = jdbc.query(sql, filmRowMapper, limit);
        for (Film f : films) {
            loadGenres(f);
            loadLikes(f);
        }
        return films;
    }
}
