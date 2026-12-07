# Filmorate: приложение для оценки просмотренных фильмов и рекомендаций

### ER-диаграмма

Ниже представлена диаграмма сущность-связь для базы данных проекта.

![ER-диаграмма базы данных Filmorate](filmorate_db.png)

### Примеры SQL-запросов

**1. Получить топ-10 самых популярных фильмов:**

```sql
SELECT f.*, m.mpa_rating
FROM films AS f
JOIN film_mpa AS m ON f.mpa_id = m.id
LEFT JOIN likes AS l ON f.id = l.film_id
GROUP BY f.id
ORDER BY COUNT(l.user_id) DESC
LIMIT 10;
```

**2. Получить всех друзей пользователя с ID=1:**

```sql
SELECT u.*
FROM users AS u
JOIN friends AS uf ON u.id = uf.friend_id
WHERE uf.user_id = 1;
```

**3. Найти общих друзей между пользователями с ID=1 и ID=2:**

```sql
SELECT u.*
FROM users AS u
JOIN friends AS uf1 ON u.id = uf1.friend_id
JOIN friends AS uf2 ON u.id = uf2.friend_id
WHERE uf1.user_id = 1 AND uf2.user_id = 2;
```

**4. Получить фильм с ID=1 со всеми его жанрами:**

```sql
-- Сначала получаем основную информацию о фильме
SELECT f.*, m.mpa_rating
FROM films AS f
JOIN film_mpa AS m ON f.mpa_id = m.id
WHERE f.id = 1;
-- Затем получаем все его жанры
SELECT g.*
FROM genre AS g
JOIN film_genre AS fg ON g.id = fg.genre_id
WHERE fg.film_id = 1;
```  