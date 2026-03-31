package com.securemail.email.repository;

import com.securemail.email.domain.IncomingEmail;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.UUID;

public interface IncomingEmailRepository extends JpaRepository<IncomingEmail, UUID> {
    boolean existsByMessageId(String messageId);
}
