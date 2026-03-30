package com.securemail.document.repository;

import com.securemail.document.domain.AuditLog;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public interface AuditLogRepository extends JpaRepository<AuditLog, UUID> {
    List<AuditLog> findByCreatedAtBetween(LocalDateTime from, LocalDateTime to);
}
