package com.readtrack.auth.service;

import com.readtrack.auth.dto.request.LoginRequest;
import com.readtrack.auth.dto.request.RegisterRequest;
import com.readtrack.auth.dto.response.AuthResponse;
import com.readtrack.auth.entity.AuthProvider;
import com.readtrack.auth.entity.Role;

import com.readtrack.auth.jwt.JwtService;
import com.readtrack.common.util.StringUtil;
import com.readtrack.user.entity.User;
import com.readtrack.user.repository.UserRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.Set;

@Service
@RequiredArgsConstructor
@Transactional
public class AuthService {

    private final UserRepository userRepository;

    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final RefreshTokenService refreshTokenService;

    public AuthResponse register(RegisterRequest request) {
        String email = normalizeEmail(request.email());
        if (userRepository.existsByEmail(email)) {
            throw new IllegalArgumentException("Email is already registered");
        }



        User user = userRepository.save(User.builder()
                .email(email)
                .displayName(StringUtil.blankToNull(request.displayName()))
                .provider(AuthProvider.LOCAL)
                .passwordHash(passwordEncoder.encode(request.password()))
                .role(Role.USER)
                .build());

        return tokens(user);
    }

    public AuthResponse login(LoginRequest request) {
        User user = userRepository.findByEmail(normalizeEmail(request.email()))
                .orElseThrow(() -> new BadCredentialsException("Invalid email or password"));

        if (user.getPasswordHash() == null || !passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new BadCredentialsException("Invalid email or password");
        }

        return tokens(user);
    }

    private AuthResponse tokens(User user) {
        return new AuthResponse(
                jwtService.generateAccessToken(user),
                refreshTokenService.issue(user),
                jwtService.getAccessTokenExpirationSeconds()
        );
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase();
    }
}
