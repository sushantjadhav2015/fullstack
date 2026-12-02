package com.example.backend.modules.user.service;

import java.util.List;
import java.util.UUID;

import com.example.backend.modules.user.dto.CreateUserRequest;
import com.example.backend.modules.user.dto.UpdateUserRequest;
import com.example.backend.modules.user.dto.UserResponse;

public interface UserService {

    UserResponse createUser(CreateUserRequest request);

    UserResponse getUser(UUID id);

    List<UserResponse> getAllUsers(String search);

    UserResponse updateUser(UUID id, UpdateUserRequest request);

    void deleteUser(UUID id);
}
