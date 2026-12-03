package com.example.backend.common.security;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import com.example.backend.modules.user.model.User;
import com.example.backend.modules.user.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.UUID;

@Component("userSecurity")
public class UserSecurity {

    @Autowired
    private UserRepository userRepository;

    public boolean isOwnerOrAdmin(UUID userId) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null || !authentication.isAuthenticated()) {
            return false;
        }

        // Check if user is admin
        boolean isAdmin = authentication.getAuthorities().stream()
                .anyMatch(grantedAuthority -> grantedAuthority.getAuthority().equals("ROLE_ADMIN"));

        if (isAdmin) {
            return true;
        }

        // Check if user is trying to update their own profile
        String username = authentication.getName();
        User currentUser = userRepository.findByUsername(username).orElse(null);

        return currentUser != null && currentUser.getId().equals(userId);
    }
}
