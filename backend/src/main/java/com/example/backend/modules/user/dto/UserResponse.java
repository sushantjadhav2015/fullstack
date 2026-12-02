package com.example.backend.modules.user.dto;

import java.util.Set;
import java.util.UUID;

import com.example.backend.modules.user.model.Role;
import com.example.backend.modules.user.model.User;

public record UserResponse(UUID id, String username, String email, Set<Role> roles) {

    public static UserResponse from(User user) {
        return new UserResponse(user.getId(), user.getUsername(), user.getEmail(), Set.copyOf(user.getRoles()));
    }
}
