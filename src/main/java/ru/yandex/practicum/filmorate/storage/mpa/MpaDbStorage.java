package ru.yandex.practicum.filmorate.storage.mpa;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;
import ru.yandex.practicum.filmorate.model.Mpa;

import java.util.List;
import java.util.Optional;

@Repository
@RequiredArgsConstructor
public class MpaDbStorage implements MpaStorage {
    private static final RowMapper<Mpa> MAPPER =
            (rs, rn) -> new Mpa(rs.getInt("id"), rs.getString("mpa_rating"));
    private final JdbcTemplate jdbc;

    @Override
    public List<Mpa> findAll() {
        return jdbc.query("SELECT id, mpa_rating FROM film_mpa ORDER BY id", MAPPER);
    }

    @Override
    public Optional<Mpa> findById(Integer id) {
        List<Mpa> list = jdbc.query("SELECT id, mpa_rating FROM film_mpa WHERE id = ?", MAPPER, id);
        return list.stream().findFirst();
    }
}
