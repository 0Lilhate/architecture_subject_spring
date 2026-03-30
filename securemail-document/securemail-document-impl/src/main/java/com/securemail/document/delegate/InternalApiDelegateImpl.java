package com.securemail.document.delegate;

import com.securemail.document.api.controller.InternalApiDelegate;
import com.securemail.document.api.model.AuditRecordDTO;
import com.securemail.document.api.model.DocumentDTO;
import com.securemail.document.api.model.IncomingDocumentRequest;
import com.securemail.document.service.AuditService;
import com.securemail.document.service.DocumentService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Component
@RequiredArgsConstructor
public class InternalApiDelegateImpl implements InternalApiDelegate {

    private final DocumentService documentService;
    private final AuditService auditService;

    @Override
    public ResponseEntity<DocumentDTO> registerIncoming(IncomingDocumentRequest req) {
        try {
            DocumentDTO dto = documentService.registerIncoming(
                    req.getFromAddress(), req.getMessageId(), req.getAttachment(), req.getOriginalFilename());
            return ResponseEntity.status(HttpStatus.CREATED).body(dto);
        } catch (Exception e) {
            throw new RuntimeException(e.getMessage(), e);
        }
    }

    @Override
    public ResponseEntity<List<AuditRecordDTO>> getAuditData(String from, String to) {
        LocalDateTime fromDt = LocalDate.parse(from, DateTimeFormatter.ISO_LOCAL_DATE).atStartOfDay();
        LocalDateTime toDt = LocalDate.parse(to, DateTimeFormatter.ISO_LOCAL_DATE).plusDays(1).atStartOfDay();
        return ResponseEntity.ok(auditService.getAuditData(fromDt, toDt));
    }
}
