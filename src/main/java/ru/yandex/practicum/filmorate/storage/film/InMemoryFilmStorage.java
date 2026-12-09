package ru.yandex.practicum.filmorate.storage.film;

import lombok.extern.slf4j.Slf4j;
import ru.yandex.practicum.filmorate.model.Film;

import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;

@Slf4j
public class InMemoryFilmStorage implements FilmStorage {
    private final Map<Integer, Film> films = new HashMap<>();
    private final AtomicInteger idCounter = new AtomicInteger(0);

    @Override
    public Film add(Film film) {
        film.setId(idCounter.incrementAndGet());
        films.put(film.getId(), film);
        log.debug("В хранилище добавлен фильм id={}", film.getId());
        return film;
    }

    @Override
    public Film update(Film film) {
        films.put(film.getId(), film);
        log.debug("В хранилище обновлён фильм id={}", film.getId());
        return film;
    }

    @Override
    public Optional<Film> findById(Integer id) {
        return Optional.ofNullable(films.get(id));
    }

    @Override
    public List<Film> findAll() {
        return new ArrayList<>(films.values());
    }

    @Override
    public boolean deleteById(Integer id) {
        return films.remove(id) != null;
    }

    @Override
    public void addLike(Integer filmId, Long userId) {

    }

    @Override
    public void removeLike(Integer filmId, Long userId) {

    }

    @Override
    public List<Film> findPopular(int limit) {
        return List.of();
    }
}
