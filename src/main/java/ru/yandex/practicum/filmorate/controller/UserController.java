package ru.yandex.practicum.filmorate.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;
import ru.yandex.practicum.filmorate.model.User;
import ru.yandex.practicum.filmorate.service.UserService;

import java.util.List;

@Slf4j
@RestController
@RequestMapping("/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @PostMapping
    public User createUser(@Valid @RequestBody User user) {
        log.debug("POST /users — получен пользователь: {}", user);
        User created = userService.createUser(user);
        log.info("Создан пользователь: id={}, login={}", created.getId(), created.getLogin());
        return created;
    }

    @PutMapping
    public User updateUser(@Valid @RequestBody User user) {
        log.debug("PUT /users — обновление пользователя: {}", user);
        User updated = userService.updateUser(user);
        log.info("Обновлён пользователь: id={}, login={}", updated.getId(), updated.getLogin());
        return updated;
    }

    @GetMapping
    public List<User> getAllUsers() {
        log.debug("GET /users — запрос списка пользователей");
        List<User> users = userService.getAllUsers();
        log.debug("GET /users — возвращено {} пользователей", users.size());
        return users;
    }

    @GetMapping("/{id}")
    public User getUserById(@PathVariable Long id) {
        log.debug("GET /users/{} — запрос пользователя", id);
        return userService.getUserById(id);
    }

    @PutMapping("/{id}/friends/{friendId}")
    public void sendFriendRequest(@PathVariable Long id, @PathVariable Long friendId) {
        userService.sendFriendRequest(id, friendId);
    }

    @PutMapping("/{id}/friends/{friendId}/accept")
    public void acceptFriendRequest(@PathVariable Long id, @PathVariable Long friendId) {
        userService.acceptFriendRequest(id, friendId);
    }

    @DeleteMapping("/{id}/friends/{friendId}")
    public void removeFriend(@PathVariable Long id, @PathVariable Long friendId) {
        userService.removeFriend(id, friendId);
    }

    @GetMapping("/{id}/friends")
    public List<User> getFriends(@PathVariable Long id) {
        return userService.getFriends(id);
    }

    @GetMapping("/{id}/friends/common/{otherId}")
    public List<User> getCommonFriends(@PathVariable Long id, @PathVariable Long otherId) {
        return userService.getCommonFriends(id, otherId);
    }
}
