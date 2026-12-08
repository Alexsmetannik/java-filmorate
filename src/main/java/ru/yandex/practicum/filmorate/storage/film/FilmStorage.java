package ru.yandex.practicum.filmorate.storage.film;

import ru.yandex.practicum.filmorate.model.Film;

import java.util.List;
import java.util.Optional;

public interface FilmStorage {
    Film add(Film film);

    Film update(Film film);

    Optional<Film> findById(Integer id);

    List<Film> findAll();

    boolean deleteById(Integer id);

    void addLike(Integer filmId, Long userId);

    void removeLike(Integer filmId, Long userId);

    List<Film> findPopular(int limit);
}
