package com.readtrack.user.service;

import com.readtrack.auth.dto.response.UserProfileResponse;

import com.readtrack.user.entity.User;


import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.util.Set;


@Service
public class UserService {

    public User currentUser() {
        Object principal = SecurityContextHolder.getContext().getAuthentication() == null
                ? null
                : SecurityContextHolder.getContext().getAuthentication().getPrincipal();

        if (principal instanceof User user) {
            return user;
        }

        throw new IllegalStateException("No authenticated user");
    }


    public UserProfileResponse getCurrentUserProfile() {
        User user = currentUser();
        return new UserProfileResponse(
                user.getId(),
                user.getEmail(),
                user.getDisplayName(),
                user.getProfilePictureUrl(),
                Set.of(user.getRole().name())
        );
    }
}
