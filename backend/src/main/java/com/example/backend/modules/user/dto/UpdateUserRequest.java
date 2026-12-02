package com.example.backend.modules.user.dto;

import java.util.Set;

import com.example.backend.modules.user.model.Role;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

// Password is optional here: leave it out to keep the current one.
public record UpdateUserRequest(
        @NotBlank @Size(max = 50) String username,
        @NotBlank @Email String email,
        @Size(min = 8, max = 100) String password,
        @NotEmpty Set<Role> roles) {
}
