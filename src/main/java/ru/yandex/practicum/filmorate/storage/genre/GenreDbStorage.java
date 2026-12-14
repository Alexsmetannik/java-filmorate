package ru.yandex.practicum.filmorate.storage.genre;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;
import ru.yandex.practicum.filmorate.model.Genre;

import java.util.List;
import java.util.Optional;

@Repository
@RequiredArgsConstructor
public class GenreDbStorage implements GenreStorage {
    private static final RowMapper<Genre> MAPPER =
            (rs, rn) -> new Genre(rs.getInt("id"), rs.getString("genre_type"));
    private final JdbcTemplate jdbc;

    @Override
    public List<Genre> findAll() {
        return jdbc.query("SELECT id, genre_type FROM genre ORDER BY id", MAPPER);
    }

    @Override
    public Optional<Genre> findById(Integer id) {
        List<Genre> list = jdbc.query("SELECT id, genre_type FROM genre WHERE id = ?", MAPPER, id);
        return list.stream().findFirst();
    }
}
