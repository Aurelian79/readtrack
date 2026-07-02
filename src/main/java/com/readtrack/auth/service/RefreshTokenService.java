package com.readtrack.auth.service;

import com.readtrack.auth.dto.response.AuthResponse;
import com.readtrack.auth.entity.RefreshToken;
import com.readtrack.auth.repository.RefreshTokenRepository;
import com.readtrack.auth.jwt.JwtService;
import com.readtrack.user.entity.User;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.stereotype.Service;
import jakarta.transaction.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDateTime;
import java.util.HexFormat;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional
public class RefreshTokenService {

    private final RefreshTokenRepository refreshTokenRepository;
    private final JwtService jwtService;

    @Value("${app.jwt.refresh-expiration-days:30}")
    private long refreshExpirationDays;

    /**
     * Create and store a new refresh token.
     */
    public String issue(User user) {

        String rawToken = UUID.randomUUID() + "-" + UUID.randomUUID();

        RefreshToken refreshToken = RefreshToken.builder()
                .user(user)
                .tokenHash(hash(rawToken))
                .expiresAt(LocalDateTime.now().plusDays(refreshExpirationDays))
                .revoked(false)
                .build();

        refreshTokenRepository.save(refreshToken);

        return rawToken;
    }

    /**
     * Refresh token rotation.
     */
    public AuthResponse rotate(String rawToken) {

        String tokenHash = hash(rawToken);

        RefreshToken existingToken = refreshTokenRepository
                .findByTokenHash(tokenHash)
                .orElseThrow(() ->
                        new BadCredentialsException("Invalid refresh token"));

        if (existingToken.isRevoked()) {

            // Token replay detected
            revokeAll(existingToken.getUser().getId());

            throw new BadCredentialsException(
                    "Refresh token has already been used"
            );
        }

        if (existingToken.getExpiresAt().isBefore(LocalDateTime.now())) {
            throw new BadCredentialsException(
                    "Refresh token expired"
            );
        }

        // revoke old token
        existingToken.setRevoked(true);

        User user = existingToken.getUser();

        String accessToken =
                jwtService.generateAccessToken(user);

        String newRefreshToken =
                issue(user);

        return new AuthResponse(
                accessToken,
                newRefreshToken,
                jwtService.getAccessTokenExpirationSeconds()
        );
    }

    /**
     * Logout current session.
     */
    public void revoke(String rawToken) {

        String tokenHash = hash(rawToken);

        refreshTokenRepository
                .findByTokenHash(tokenHash)
                .ifPresent(token -> token.setRevoked(true));
    }

    /**
     * Revoke all sessions.
     */
    public void revokeAll(UUID userId) {

        refreshTokenRepository
                .revokeAllByUserId(userId);
    }

    /**
     * SHA-256 hash.
     */
    private String hash(String value) {

        try {

            MessageDigest digest =
                    MessageDigest.getInstance("SHA-256");

            byte[] hash =
                    digest.digest(
                            value.getBytes(StandardCharsets.UTF_8)
                    );

            return HexFormat.of().formatHex(hash);

        } catch (Exception ex) {

            throw new IllegalStateException(
                    "Unable to hash refresh token",
                    ex
            );
        }
    }
}
