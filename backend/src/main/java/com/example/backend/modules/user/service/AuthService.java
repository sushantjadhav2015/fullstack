package com.example.backend.modules.user.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import com.example.backend.common.security.JwtTokenProvider;
import com.example.backend.modules.user.dto.AuthRequest;
import com.example.backend.modules.user.dto.AuthResponse;
import com.example.backend.modules.user.model.User;
import com.example.backend.modules.user.repository.UserRepository;
import com.example.backend.common.exception.BusinessException;
import com.example.backend.common.exception.ErrorCode;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class AuthService {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JwtTokenProvider jwtTokenProvider;

    @Autowired
    private PasswordEncoder passwordEncoder;

    public AuthResponse login(AuthRequest request) {
        User user = userRepository.findByUsername(request.getUsername())
                .orElseThrow(() -> new BusinessException(ErrorCode.USER_NOT_FOUND));

        if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            throw new BusinessException(ErrorCode.INVALID_CREDENTIALS);
        }

        List<String> roles = user.getRoles().stream()
                .map(role -> "ROLE_" + role.getValue().toUpperCase())
                .collect(Collectors.toList());

        String token = jwtTokenProvider.generateToken(user.getUsername(), roles);

        return new AuthResponse(token, user.getUsername(), "Login successful");
    }
}
