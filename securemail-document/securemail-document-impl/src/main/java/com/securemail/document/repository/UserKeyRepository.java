package com.securemail.document.repository;

import com.securemail.document.domain.UserKey;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
import java.util.UUID;

public interface UserKeyRepository extends JpaRepository<UserKey, UUID> {
    Optional<UserKey> findByUserId(UUID userId);
    boolean existsByUserId(UUID userId);
}
