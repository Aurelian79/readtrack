package com.readtrack.auth.dto.response;


import java.util.Set;
import java.util.UUID;

public record UserProfileResponse(

        UUID id,

        String email,

        String displayName,

        String profilePictureUrl,

        Set<String> roles

) {
}