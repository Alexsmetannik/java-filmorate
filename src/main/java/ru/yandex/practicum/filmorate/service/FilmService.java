package ru.yandex.practicum.filmorate.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import ru.yandex.practicum.filmorate.exception.NotFoundException;
import ru.yandex.practicum.filmorate.model.Film;
import ru.yandex.practicum.filmorate.model.Genre;
import ru.yandex.practicum.filmorate.storage.film.FilmStorage;
import ru.yandex.practicum.filmorate.storage.genre.GenreStorage;
import ru.yandex.practicum.filmorate.storage.mpa.MpaStorage;
import ru.yandex.practicum.filmorate.storage.user.UserStorage;

import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Slf4j
@Service
@RequiredArgsConstructor
public class FilmService {

    @Qualifier("filmDbStorage")
    private final FilmStorage filmStorage;
    private final UserStorage userStorage;
    private final GenreStorage genreStorage;
    private final MpaStorage mpaStorage;

    public Film addFilm(Film film) {
        validateReferences(film);
        return filmStorage.add(film);
    }

    public Film updateFilm(Film film) {
        requireFilm(film.getId());
        validateReferences(film);
        return filmStorage.update(film);
    }

    public List<Film> getAllFilms() {
        return filmStorage.findAll();
    }

    public Film getFilmById(Integer id) {
        return requireFilm(id);
    }

    public void addLike(Integer filmId, Long userId) {
        requireFilm(filmId);
        requireUser(userId);
        filmStorage.addLike(filmId, userId);
        log.info("Пользователь id={} поставил лайк фильму id={}", userId, filmId);
    }

    public void removeLike(Integer filmId, Long userId) {
        requireFilm(filmId);
        requireUser(userId);
        filmStorage.removeLike(filmId, userId);
        log.info("Пользователь id={} убрал лайк у фильма id={}", userId, filmId);
    }

    public List<Film> getPopularFilms(Integer count) {
        int limit = (count == null || count <= 0) ? 10 : count;
        return filmStorage.findAll().stream()
                .sorted(Comparator.comparingInt((Film f)
                        -> f.getLikes().size()).reversed().thenComparingInt(Film::getId))
                .limit(limit)
                .toList();
    }

    private void validateReferences(Film film) {
        if (film.getMpa() != null && film.getMpa().getId() != null) {
            mpaStorage.findById(film.getMpa().getId()).orElseThrow(()
                    -> new NotFoundException("Рейтинг MPA с id=" + film.getMpa().getId() + " не найден"));
        }
        if (film.getGenres() != null) {
            Set<Genre> resolved = new HashSet<>();
            for (Genre g : film.getGenres()) {
                if (g == null || g.getId() == null) continue;
                Genre fromDb = genreStorage.findById(g.getId()).orElseThrow(()
                        -> new NotFoundException("Жанр с id=" + g.getId() + " не найден"));
                resolved.add(fromDb);
            }
            film.setGenres(resolved);
        }
    }

    private Film requireFilm(Integer id) {
        return filmStorage.findById(id).orElseThrow(() -> new NotFoundException("Фильм с id=" + id + " не найден"));
    }

    private void requireUser(Long id) {
        userStorage.findById(id).orElseThrow(() -> new NotFoundException("Пользователь с id=" + id + " не найден"));
    }
}
