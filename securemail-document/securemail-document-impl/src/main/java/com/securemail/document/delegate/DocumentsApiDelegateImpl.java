package com.securemail.document.delegate;

import com.securemail.document.api.controller.DocumentsApiDelegate;
import com.securemail.document.api.model.*;
import com.securemail.document.domain.Document;
import com.securemail.document.mapper.DocumentMapper;
import com.securemail.document.service.*;
import com.securemail.common.security.SecurityContextHelper;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.security.PublicKey;
import java.util.Base64;
import java.util.List;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class DocumentsApiDelegateImpl implements DocumentsApiDelegate {

    private final DocumentService documentService;
    private final KeyService keyService;
    private final CryptoService cryptoService;
    private final AuditService auditService;
    private final SendWorkflowService sendWorkflowService;
    private final DocumentMapper documentMapper;
    private final HttpServletRequest request;

    @Override
    public ResponseEntity<DocumentDTO> uploadDocument(MultipartFile file, String description) {
        try {
            UUID userId = SecurityContextHelper.getUserId(request);
            DocumentDTO dto = documentService.upload(file, description, userId);
            return ResponseEntity.status(HttpStatus.CREATED).body(dto);
        } catch (Exception e) {
            throw new RuntimeException(e.getMessage(), e);
        }
    }

    @Override
    public ResponseEntity<List<DocumentDTO>> listDocuments(Integer page, Integer size) {
        UUID userId = SecurityContextHelper.getUserId(request);
        List<String> roles = SecurityContextHelper.getUserRoles(request);
        String role = roles.isEmpty() ? "USER" : roles.get(0);
        var result = documentService.listDocuments(userId, role, page != null ? page : 0, size != null ? size : 20);
        return ResponseEntity.ok(result.getContent());
    }

    @Override
    public ResponseEntity<Resource> downloadDocument(UUID id) {
        try {
            UUID userId = SecurityContextHelper.getUserId(request);
            List<String> roles = SecurityContextHelper.getUserRoles(request);
            String role = roles.isEmpty() ? "USER" : roles.get(0);
            byte[] data = documentService.downloadFile(id, userId, role);
            Document doc = documentService.getDocument(id);
            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + doc.getOriginalFilename() + "\"")
                    .contentType(MediaType.APPLICATION_OCTET_STREAM)
                    .body(new ByteArrayResource(data));
        } catch (Exception e) {
            throw new RuntimeException(e.getMessage(), e);
        }
    }

    @Override
    public ResponseEntity<SignatureResultDTO> signDocument(UUID id) {
        try {
            UUID userId = SecurityContextHelper.getUserId(request);
            Document doc = documentService.getDocument(id);
            documentService.validateStatusTransition(doc, "CREATED");

            byte[] fileData = java.nio.file.Files.readAllBytes(java.nio.file.Paths.get(doc.getFilePath()));
            // Note: password should be passed as request param in a real implementation
            byte[] privateKeyBytes = keyService.decryptPrivateKey(userId, "default-password");
            byte[] signature = cryptoService.sign(fileData, privateKeyBytes);

            doc.setSignature(Base64.getEncoder().encodeToString(signature));
            documentService.updateStatus(id, "SIGNED");
            auditService.log(userId, id, "SIGN", "SUCCESS", null);

            SignatureResultDTO result = new SignatureResultDTO();
            result.setDocumentId(id);
            result.setSignature(Base64.getEncoder().encodeToString(signature));
            result.setStatus("SIGNED");
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            throw new RuntimeException(e.getMessage(), e);
        }
    }

    @Override
    public ResponseEntity<VerificationResultDTO> verifyExternalSignature(UUID id) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    @Override
    public ResponseEntity<DocumentDTO> encryptDocument(UUID id, UUID recipientId) {
        try {
            UUID userId = SecurityContextHelper.getUserId(request);
            Document doc = documentService.getDocument(id);
            documentService.validateStatusTransition(doc, "SIGNED");

            byte[] fileData = java.nio.file.Files.readAllBytes(java.nio.file.Paths.get(doc.getFilePath()));
            PublicKey recipientKey = keyService.loadPublicKey(recipientId);
            CryptoService.EncryptionResult result = cryptoService.encrypt(fileData, recipientKey);

            String encPath = doc.getFilePath() + ".enc";
            java.nio.file.Files.write(java.nio.file.Paths.get(encPath), result.encryptedFile());
            doc.setEncryptedFilePath(encPath);
            documentService.updateStatus(id, "ENCRYPTED");
            auditService.log(userId, id, "ENCRYPT", "SUCCESS", null);

            return ResponseEntity.ok(documentMapper.toDto(doc));
        } catch (Exception e) {
            throw new RuntimeException(e.getMessage(), e);
        }
    }

    @Override
    public ResponseEntity<DocumentDTO> decryptDocument(UUID id) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    @Override
    public ResponseEntity<VerificationResultDTO> verifyDocument(UUID id) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    @Override
    public ResponseEntity<DocumentDTO> sendDocument(UUID id, UUID recipientId, String recipientEmail) {
        throw new UnsupportedOperationException("Not implemented yet — requires SendWorkflowService integration");
    }
}
