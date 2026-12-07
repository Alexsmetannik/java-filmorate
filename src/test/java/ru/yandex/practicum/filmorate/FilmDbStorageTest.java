package ru.yandex.practicum.filmorate;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.jdbc.JdbcTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.jdbc.Sql;
import ru.yandex.practicum.filmorate.model.Film;
import ru.yandex.practicum.filmorate.model.Genre;
import ru.yandex.practicum.filmorate.model.Mpa;
import ru.yandex.practicum.filmorate.model.User;
import ru.yandex.practicum.filmorate.storage.film.FilmDbStorage;
import ru.yandex.practicum.filmorate.storage.user.UserDbStorage;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

@JdbcTest
@AutoConfigureTestDatabase
@Import({FilmDbStorage.class, UserDbStorage.class})
@Sql(scripts = {"/schema.sql", "/data.sql"}, executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD)
public class FilmDbStorageTest {

    @Autowired
    private FilmDbStorage filmStorage;

    @Autowired
    private UserDbStorage userStorage;

    @Autowired
    private JdbcTemplate jdbc;

    private Film sampleFilm(String name) {
        return Film.builder()
                .name(name)
                .description("Description of " + name)
                .releaseDate(LocalDate.of(2010, 7, 16))
                .duration(148)
                .mpa(new Mpa(1, "G"))
                .genres(new java.util.HashSet<>())
                .build();
    }

    @Test
    void add_shouldPersistAndAssignId() {
        Film saved = filmStorage.add(sampleFilm("Inception"));
        assertThat(saved.getId()).isNotNull();

        Optional<Film> found = filmStorage.findById(saved.getId());
        assertThat(found).isPresent();
        assertThat(found.get())
                .hasFieldOrPropertyWithValue("name", "Inception")
                .hasFieldOrPropertyWithValue("description", "Description of Inception")
                .hasFieldOrPropertyWithValue("releaseDate", LocalDate.of(2010, 7, 16))
                .hasFieldOrPropertyWithValue("duration", 148);
    }

    @Test
    void add_shouldPersistGenres() {
        Film film = sampleFilm("WithGenres");
        film.setGenres(Set.of(new Genre(1, "Комедия"), new Genre(2, "Драма")));

        Film saved = filmStorage.add(film);

        Optional<Film> found = filmStorage.findById(saved.getId());
        assertThat(found).isPresent();
        assertThat(found.get().getGenres())
                .extracting(Genre::getId)
                .containsExactlyInAnyOrder(1, 2);
    }

    @Test
    void findById_shouldReturnEmptyForMissingFilm() {
        assertThat(filmStorage.findById(999_999)).isEmpty();
    }

    @Test
    void findAll_shouldReturnAllFilms() {
        filmStorage.add(sampleFilm("Film A"));
        filmStorage.add(sampleFilm("Film B"));

        List<Film> all = filmStorage.findAll();

        assertThat(all).hasSize(2);
        assertThat(all).extracting(Film::getName).containsExactlyInAnyOrder("Film A", "Film B");
    }

    @Test
    void update_shouldModifyExistingFilm() {
        Film saved = filmStorage.add(sampleFilm("Old Name"));
        saved.setName("New Name");
        saved.setDescription("New Description");
        saved.setDuration(120);
        filmStorage.update(saved);

        Optional<Film> reloaded = filmStorage.findById(saved.getId());
        assertThat(reloaded).isPresent();
        assertThat(reloaded.get())
                .hasFieldOrPropertyWithValue("name", "New Name")
                .hasFieldOrPropertyWithValue("description", "New Description")
                .hasFieldOrPropertyWithValue("duration", 120);
    }

    @Test
    void update_shouldReplaceGenres() {
        Film film = sampleFilm("GenreFilm");
        film.setGenres(Set.of(new Genre(1, "Комедия")));
        Film saved = filmStorage.add(film);

        saved.setGenres(Set.of(new Genre(2, "Драма"), new Genre(3, "Мультфильм")));
        filmStorage.update(saved);

        Optional<Film> reloaded = filmStorage.findById(saved.getId());
        assertThat(reloaded).isPresent();
        assertThat(reloaded.get().getGenres())
                .extracting(Genre::getId)
                .containsExactlyInAnyOrder(2, 3);
    }

    @Test
    void findById_shouldLoadLikes() {
        Film saved = filmStorage.add(sampleFilm("LikedFilm"));

        User user1 = userStorage.add(User.builder()
                .email("u1@example.com").login("u1").name("U1")
                .birthday(LocalDate.of(1990, 1, 1)).build());
        User user2 = userStorage.add(User.builder()
                .email("u2@example.com").login("u2").name("U2")
                .birthday(LocalDate.of(1991, 1, 1)).build());

        jdbc.update("INSERT INTO likes (film_id, user_id) VALUES (?, ?)", saved.getId(), user1.getId());
        jdbc.update("INSERT INTO likes (film_id, user_id) VALUES (?, ?)", saved.getId(), user2.getId());

        Optional<Film> reloaded = filmStorage.findById(saved.getId());
        assertThat(reloaded).isPresent();
        assertThat(reloaded.get().getLikes())
                .containsExactlyInAnyOrder(user1.getId(), user2.getId());
    }

    @Test
    void deleteById_shouldRemoveFilm() {
        Film saved = filmStorage.add(sampleFilm("ToDelete"));
        boolean removed = filmStorage.deleteById(saved.getId());

        assertThat(removed).isTrue();
        assertThat(filmStorage.findById(saved.getId())).isEmpty();
    }

    @Test
    void deleteById_shouldReturnFalseForMissingFilm() {
        assertThat(filmStorage.deleteById(999_999)).isFalse();
    }

    @Test
    void deleteById_shouldCascadeDeleteGenresAndLikes() {
        Film film = sampleFilm("Cascade");
        film.setGenres(Set.of(new Genre(1, "Комедия")));
        Film saved = filmStorage.add(film);

        User user = userStorage.add(User.builder()
                .email("c@example.com").login("c").name("C")
                .birthday(LocalDate.of(1990, 1, 1)).build());
        jdbc.update("INSERT INTO likes (film_id, user_id) VALUES (?, ?)", saved.getId(), user.getId());

        filmStorage.deleteById(saved.getId());

        Integer genreLinks = jdbc.queryForObject(
                "SELECT COUNT(*) FROM film_genre WHERE film_id = ?", Integer.class, saved.getId());
        Integer likes = jdbc.queryForObject(
                "SELECT COUNT(*) FROM likes WHERE film_id = ?", Integer.class, saved.getId());

        assertThat(genreLinks).isZero();
        assertThat(likes).isZero();
    }
}
