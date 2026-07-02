package com.readtrack.user.repository;



import com.readtrack.user.entity.User;
import com.readtrack.auth.entity.AuthProvider;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface UserRepository extends JpaRepository<User, UUID> {

    Optional<User> findByEmail(String email);

    Optional<User> findByProviderAndProviderId(
            AuthProvider provider,
            String providerId
    );

    boolean existsByEmail(String email);
}