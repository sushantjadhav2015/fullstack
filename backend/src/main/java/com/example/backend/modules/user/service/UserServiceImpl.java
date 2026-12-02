package com.example.backend.modules.user.service;

import java.util.HashSet;
import java.util.List;
import java.util.UUID;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.backend.common.exception.BusinessException;
import com.example.backend.common.exception.ErrorCode;
import com.example.backend.modules.user.dto.CreateUserRequest;
import com.example.backend.modules.user.dto.UpdateUserRequest;
import com.example.backend.modules.user.dto.UserResponse;
import com.example.backend.modules.user.model.User;
import com.example.backend.modules.user.repository.UserRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public UserResponse createUser(CreateUserRequest request) {
        ensureUnique(request.username(), request.email(), null);

        User user = new User();
        user.setUsername(request.username());
        user.setEmail(request.email());
        user.setPassword(passwordEncoder.encode(request.password()));
        user.setRoles(new HashSet<>(request.roles()));

        return UserResponse.from(userRepository.save(user));
    }

    @Override
    @Transactional(readOnly = true)
    public UserResponse getUser(UUID id) {
        return UserResponse.from(findUser(id));
    }

    @Override
    @Transactional(readOnly = true)
    public List<UserResponse> getAllUsers(String search) {
        if (search == null || search.isBlank()) {
            return userRepository.findAll().stream().map(UserResponse::from).toList();
        }

        String term = search.trim();

        return userRepository.findByUsernameContainingIgnoreCaseOrEmailContainingIgnoreCase(term, term)
                .stream()
                .map(UserResponse::from)
                .toList();
    }

    @Override
    public UserResponse updateUser(UUID id, UpdateUserRequest request) {
        User user = findUser(id);
        ensureUnique(request.username(), request.email(), id);

        user.setUsername(request.username());
        user.setEmail(request.email());
        user.setRoles(new HashSet<>(request.roles()));

        if (request.password() != null && !request.password().isBlank()) {
            user.setPassword(passwordEncoder.encode(request.password()));
        }

        return UserResponse.from(userRepository.save(user));
    }

    @Override
    public void deleteUser(UUID id) {
        userRepository.delete(findUser(id));
    }

    private User findUser(UUID id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new BusinessException(ErrorCode.USER_NOT_FOUND, "User not found: " + id));
    }

    // currentId is null on create, so any match counts as a duplicate.
    private void ensureUnique(String username, String email, UUID currentId) {
        userRepository.findByUsername(username)
                .filter(existing -> !existing.getId().equals(currentId))
                .ifPresent(existing -> {
                    throw new BusinessException(ErrorCode.USERNAME_ALREADY_EXISTS, "Username already exists: " + username);
                });

        userRepository.findByEmail(email)
                .filter(existing -> !existing.getId().equals(currentId))
                .ifPresent(existing -> {
                    throw new BusinessException(ErrorCode.EMAIL_ALREADY_EXISTS, "Email already exists: " + email);
                });
    }
}
