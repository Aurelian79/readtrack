package com.readtrack.auth.controller;

import com.readtrack.auth.dto.request.LoginRequest;
import com.readtrack.auth.dto.request.RegisterRequest;
import com.readtrack.auth.dto.response.AuthResponse;
import com.readtrack.auth.dto.response.UserProfileResponse;
import com.readtrack.auth.service.AuthService;
import com.readtrack.auth.service.RefreshTokenService;
import com.readtrack.user.service.UserService;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private static final String REFRESH_COOKIE_NAME = "refresh_token";

    private final RefreshTokenService refreshTokenService;
    private final AuthService authService;
    private final UserService userService;

    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(
             @Valid @RequestBody RegisterRequest request,
             HttpServletResponse response
    ) {
        AuthResponse authResponse = authService.register(request);
        setRefreshTokenCookie(response, authResponse.refreshToken());
        return ResponseEntity.ok(new AuthResponse(authResponse.accessToken(), null, authResponse.expiresIn()));
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(
             @Valid @RequestBody LoginRequest request,
             HttpServletResponse response
    ) {
        AuthResponse authResponse = authService.login(request);
        setRefreshTokenCookie(response, authResponse.refreshToken());
        return ResponseEntity.ok(new AuthResponse(authResponse.accessToken(), null, authResponse.expiresIn()));
    }

    @PostMapping("/refresh")
    public ResponseEntity<AuthResponse> refresh(
            HttpServletRequest servletRequest,
            HttpServletResponse servletResponse
    ) {
        String refreshToken = readRefreshTokenCookie(servletRequest);
        if (refreshToken == null) {
            throw new IllegalArgumentException("Refresh token is required");
        }

        AuthResponse authResponse = refreshTokenService.rotate(refreshToken);
        setRefreshTokenCookie(servletResponse, authResponse.refreshToken());
        return ResponseEntity.ok(new AuthResponse(authResponse.accessToken(), null, authResponse.expiresIn()));
    }


    @PostMapping("/logout")
    public ResponseEntity<Void> logout(
            HttpServletRequest servletRequest,
            HttpServletResponse servletResponse
    ) {
        String refreshToken = readRefreshTokenCookie(servletRequest);
        if (refreshToken != null) {
            refreshTokenService.revoke(refreshToken);
        }

        clearRefreshTokenCookie(servletResponse);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/me")
    public ResponseEntity<UserProfileResponse> me() {

        return ResponseEntity.ok(
                userService.getCurrentUserProfile()
        );
    }

    private void setRefreshTokenCookie(HttpServletResponse response, String refreshToken) {
        Cookie cookie = new Cookie(REFRESH_COOKIE_NAME, refreshToken);
        cookie.setHttpOnly(true);
        cookie.setSecure(true);
        cookie.setPath("/");
        cookie.setMaxAge(30 * 24 * 60 * 60);
        cookie.setAttribute("SameSite", "Lax");
        response.addCookie(cookie);
    }

    private void clearRefreshTokenCookie(HttpServletResponse response) {
        Cookie cookie = new Cookie(REFRESH_COOKIE_NAME, null);
        cookie.setHttpOnly(true);
        cookie.setSecure(true);
        cookie.setPath("/");
        cookie.setMaxAge(0);
        response.addCookie(cookie);
    }

    private String readRefreshTokenCookie(HttpServletRequest request) {
        if (request.getCookies() == null) {
            return null;
        }
        for (Cookie cookie : request.getCookies()) {
            if (REFRESH_COOKIE_NAME.equals(cookie.getName())) {
                return cookie.getValue();
            }
        }
        return null;
    }
}
