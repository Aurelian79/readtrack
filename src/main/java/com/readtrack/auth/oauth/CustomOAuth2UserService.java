package com.readtrack.auth.oauth;


import com.readtrack.auth.entity.AuthProvider;

import com.readtrack.auth.entity.Role;
import com.readtrack.user.entity.User;
import com.readtrack.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.oauth2.client.userinfo.DefaultOAuth2UserService;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserRequest;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserService;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.stereotype.Service;

import java.util.Set;

@Service
@RequiredArgsConstructor
public class CustomOAuth2UserService
        implements OAuth2UserService<OAuth2UserRequest, OAuth2User> {

    private final UserRepository userRepository;


    private final DefaultOAuth2UserService delegate =
            new DefaultOAuth2UserService();

    @Override
    public OAuth2User loadUser(
            OAuth2UserRequest userRequest
    ) throws OAuth2AuthenticationException {

        OAuth2User oAuth2User =
                delegate.loadUser(userRequest);

        String email =
                oAuth2User.getAttribute("email");

        if (email == null || email.isBlank()) {
            throw new OAuth2AuthenticationException("Email not available from OAuth provider");
        }

        String name =
                oAuth2User.getAttribute("name");

        String picture =
                oAuth2User.getAttribute("picture");

        String googleId =
                oAuth2User.getAttribute("sub");

        User user = userRepository
                .findByEmail(email)
                .orElseGet(() -> createUser(
                        email,
                        name,
                        picture,
                        googleId
                ));

        user.setDisplayName(name);
        user.setProfilePictureUrl(picture);

        userRepository.save(user);

        return oAuth2User;
    }

    private User createUser(
            String email,
            String name,
            String picture,
            String googleId
    ) {



        return User.builder()
                .email(email)
                .displayName(name)
                .profilePictureUrl(picture)
                .provider(AuthProvider.GOOGLE)
                .providerId(googleId)
                .role(Role.USER)
                .build();
    }
}
