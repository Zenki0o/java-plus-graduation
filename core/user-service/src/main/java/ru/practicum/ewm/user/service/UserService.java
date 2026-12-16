package ru.practicum.ewm.user.service;

import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.practicum.ewm.user.dto.UserDto;
import ru.practicum.ewm.user.dto.UserRequest;
import ru.practicum.ewm.user.dto.UserShortDto;
import ru.practicum.ewm.user.exception.ApiException;
import ru.practicum.ewm.user.model.UserEntity;
import ru.practicum.ewm.user.repository.UserRepository;

@Service
@Transactional(readOnly = true)
public class UserService {
    private final UserRepository users;

    public UserService(UserRepository users) {
        this.users = users;
    }

    public List<UserDto> getUsers(List<Long> ids, int from, int size) {
        List<UserEntity> all = ids == null || ids.isEmpty() ? users.findAll() : users.findAllById(ids);
        return Pagination.slice(all, from, size).stream()
                .map(user -> new UserDto(user.getId(), user.getName(), user.getEmail())).toList();
    }

    public UserShortDto getShort(long id) {
        UserEntity user = users.findById(id)
                .orElseThrow(() -> ApiException.notFound("User with id=" + id + " was not found"));
        return new UserShortDto(user.getId(), user.getName());
    }

    @Transactional
    public UserDto createUser(UserRequest request) {
        UserEntity user = users.save(new UserEntity(request.name(), request.email()));
        return new UserDto(user.getId(), user.getName(), user.getEmail());
    }

    @Transactional
    public void deleteUser(long id) {
        UserEntity user = users.findById(id)
                .orElseThrow(() -> ApiException.notFound("User with id=" + id + " was not found"));
        users.delete(user);
    }
}
