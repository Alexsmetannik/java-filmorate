package ru.yandex.practicum.filmorate.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import ru.yandex.practicum.filmorate.exception.NotFoundException;
import ru.yandex.practicum.filmorate.exception.ValidationException;
import ru.yandex.practicum.filmorate.model.User;
import ru.yandex.practicum.filmorate.storage.user.UserStorage;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserService {

    @Qualifier("UserDbStorage")
    private final UserStorage userStorage;

    public User createUser(User user) {
        log.debug("UserService.createUser — вход: {}", user);
        resolveName(user);
        User created = userStorage.add(user);
        log.debug("UserService.createUser — сохранён id={}", created.getId());
        return created;
    }

    public User updateUser(User user) {
        log.debug("UserService.updateUser — вход: {}", user);
        requireUser(user.getId());
        resolveName(user);
        User updated = userStorage.update(user);
        log.debug("UserService.updateUser — обновлён id={}", updated.getId());
        return updated;
    }

    public List<User> getAllUsers() {
        log.debug("UserService.getAllUsers — запрос всех пользователей");
        return userStorage.findAll();
    }

    public User getUserById(Long id) {
        log.debug("UserService.getUserById — id={}", id);
        return requireUser(id);
    }

    public void sendFriendRequest(Long userId, Long friendId) {
        if (userId.equals(friendId)) {
            throw new ValidationException("Нельзя добавить в друзья самого себя");
        }
        requireUser(userId);
        requireUser(friendId);
        userStorage.addFriendRequest(userId, friendId);
        log.info("Пользователь id={} отправил заявку в друзья id={}", userId, friendId);
    }

    public void acceptFriendRequest(Long userId, Long friendId) {
        if (userId.equals(friendId)) {
            throw new ValidationException("Нельзя подтвердить дружбу с самим собой");
        }
        requireUser(userId);
        requireUser(friendId);
        userStorage.acceptFriendRequest(userId, friendId);
        log.info("Пользователь id={} подтвердил дружбу с id={}", userId, friendId);
    }

    public void removeFriend(Long userId, Long friendId) {
        requireUser(userId);
        requireUser(friendId);
        userStorage.removeFriend(userId, friendId);
        log.info("Пользователь id={} удалил из друзей id={}", userId, friendId);
    }

    public List<User> getFriends(Long userId) {
        requireUser(userId);
        return userStorage.findFriends(userId);
    }

    public List<User> getCommonFriends(Long userId, Long otherId) {
        requireUser(userId);
        requireUser(otherId);
        return userStorage.findCommonFriends(userId, otherId);
    }

    private void resolveName(User user) {
        if (user.getName() == null || user.getName().isBlank()) {
            log.debug("UserService.resolveName — имя пустое, подставляем логин '{}'", user.getLogin());
            user.setName(user.getLogin());
        }
    }

    private User requireUser(Long id) {
        return userStorage.findById(id)
                .orElseThrow(() -> {
                    log.debug("UserService.requireUser — пользователь id={} не найден", id);
                    return new NotFoundException("Пользователь с id=" + id + " не найден");
                });
    }
}
