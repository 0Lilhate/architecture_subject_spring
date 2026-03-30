package com.securemail.document.service;

import com.securemail.document.api.model.AuditRecordDTO;
import com.securemail.document.domain.AuditLog;
import com.securemail.document.repository.AuditLogRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AuditService {

    private final AuditLogRepository auditLogRepository;

    @Transactional
    public void log(UUID userId, UUID documentId, String operation, String status, String details) {
        AuditLog entry = new AuditLog();
        entry.setUserId(userId);
        entry.setDocumentId(documentId);
        entry.setOperation(operation);
        entry.setStatus(status);
        entry.setDetails(details);
        auditLogRepository.save(entry);
    }

    @Transactional(readOnly = true)
    public List<AuditRecordDTO> getAuditData(LocalDateTime from, LocalDateTime to) {
        return auditLogRepository.findByCreatedAtBetween(from, to).stream()
                .map(this::toDto)
                .toList();
    }

    private AuditRecordDTO toDto(AuditLog log) {
        AuditRecordDTO dto = new AuditRecordDTO();
        dto.setId(log.getId());
        dto.setUserId(log.getUserId());
        dto.setDocumentId(log.getDocumentId());
        dto.setOperation(log.getOperation());
        dto.setStatus(log.getStatus());
        dto.setCreatedAt(log.getCreatedAt() != null ? log.getCreatedAt().atOffset(ZoneOffset.UTC) : null);
        return dto;
    }
}
