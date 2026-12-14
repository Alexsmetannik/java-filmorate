
INSERT INTO film_mpa (mpa_rating)
SELECT 'G' WHERE NOT EXISTS (SELECT 1 FROM film_mpa WHERE mpa_rating = 'G');

INSERT INTO film_mpa (mpa_rating)
SELECT 'PG' WHERE NOT EXISTS (SELECT 1 FROM film_mpa WHERE mpa_rating = 'PG');

INSERT INTO film_mpa (mpa_rating)
SELECT 'PG-13' WHERE NOT EXISTS (SELECT 1 FROM film_mpa WHERE mpa_rating = 'PG-13');

INSERT INTO film_mpa (mpa_rating)
SELECT 'R' WHERE NOT EXISTS (SELECT 1 FROM film_mpa WHERE mpa_rating = 'R');

INSERT INTO film_mpa (mpa_rating)
SELECT 'NC-17' WHERE NOT EXISTS (SELECT 1 FROM film_mpa WHERE mpa_rating = 'NC-17');



INSERT INTO genre (genre_type)
SELECT 'Комедия' WHERE NOT EXISTS (SELECT 1 FROM genre WHERE genre_type = 'Комедия');

INSERT INTO genre (genre_type)
SELECT 'Драма' WHERE NOT EXISTS (SELECT 1 FROM genre WHERE genre_type = 'Драма');

INSERT INTO genre (genre_type)
SELECT 'Мультфильм' WHERE NOT EXISTS (SELECT 1 FROM genre WHERE genre_type = 'Мультфильм');

INSERT INTO genre (genre_type)
SELECT 'Триллер' WHERE NOT EXISTS (SELECT 1 FROM genre WHERE genre_type = 'Триллер');

INSERT INTO genre (genre_type)
SELECT 'Документальный' WHERE NOT EXISTS (SELECT 1 FROM genre WHERE genre_type = 'Документальный');

INSERT INTO genre (genre_type)
SELECT 'Боевик' WHERE NOT EXISTS (SELECT 1 FROM genre WHERE genre_type = 'Боевик');