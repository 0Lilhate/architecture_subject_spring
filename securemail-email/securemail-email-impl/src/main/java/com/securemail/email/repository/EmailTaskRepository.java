package com.securemail.email.repository;

import com.securemail.email.domain.EmailTask;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface EmailTaskRepository extends JpaRepository<EmailTask, UUID> {
    List<EmailTask> findByStatusIn(List<String> statuses);
    List<EmailTask> findByDocumentId(UUID documentId);
    boolean existsByDocumentIdAndRecipientEmailAndStatusIn(UUID documentId, String recipientEmail, List<String> statuses);
}
