package com.securemail.sync.repository;

import com.securemail.sync.domain.SyncLog;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.UUID;

public interface SyncLogRepository extends JpaRepository<SyncLog, UUID> {
}
