package com.securemail.document.delegate;

import com.securemail.document.api.controller.DocumentsApiDelegate;
import com.securemail.document.api.model.*;
import com.securemail.document.domain.Document;
import com.securemail.document.mapper.DocumentMapper;
import com.securemail.document.service.*;
import com.securemail.document.client.EmailServiceClient;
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

import java.nio.ByteBuffer;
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
    private final EmailServiceClient emailServiceClient;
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
            byte[] privateKeyBytes = keyService.decryptPrivateKey(userId, "default-password");
            byte[] signature = cryptoService.sign(fileData, privateKeyBytes);

            String sigBase64 = Base64.getEncoder().encodeToString(signature);
            documentService.updateSignature(id, sigBase64, "SIGNED");
            auditService.log(userId, id, "SIGN", "SUCCESS", null);

            SignatureResultDTO result = new SignatureResultDTO();
            result.setDocumentId(id);
            result.setSignature(sigBase64);
            result.setStatus("SIGNED");
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            throw new RuntimeException(e.getMessage(), e);
        }
    }

    @Override
    public ResponseEntity<VerificationResultDTO> verifyExternalSignature(UUID id) {
        try {
            UUID userId = SecurityContextHelper.getUserId(request);
            Document doc = documentService.getDocument(id);

            byte[] fileData = java.nio.file.Files.readAllBytes(java.nio.file.Paths.get(doc.getFilePath()));
            String sigBase64 = doc.getSignature();
            if (sigBase64 == null || sigBase64.isEmpty()) {
                VerificationResultDTO result = new VerificationResultDTO();
                result.setDocumentId(id);
                result.setValid(false);
                result.setStatus("NO_SIGNATURE");
                return ResponseEntity.ok(result);
            }
            byte[] signatureBytes = Base64.getDecoder().decode(sigBase64);
            PublicKey senderKey = keyService.loadPublicKey(doc.getOwnerId());
            boolean valid = cryptoService.verify(fileData, signatureBytes, senderKey);

            auditService.log(userId, id, "VERIFY", valid ? "SUCCESS" : "FAILED", null);

            VerificationResultDTO result = new VerificationResultDTO();
            result.setDocumentId(id);
            result.setValid(valid);
            result.setStatus(valid ? "VERIFIED" : "FAILED");
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            throw new RuntimeException(e.getMessage(), e);
        }
    }

    @Override
    public ResponseEntity<DocumentDTO> encryptDocument(UUID id, UUID recipientId) {
        try {
            UUID userId = SecurityContextHelper.getUserId(request);
            Document doc = documentService.getDocument(id);
            documentService.validateStatusTransition(doc, "SIGNED");

            byte[] fileData = java.nio.file.Files.readAllBytes(java.nio.file.Paths.get(doc.getFilePath()));
            PublicKey recipientKey = keyService.loadPublicKey(recipientId);
            CryptoService.EncryptionResult encResult = cryptoService.encrypt(fileData, recipientKey);

            // Write composite encrypted file: [ivLen][iv][aesKeyLen][encAesKey][encryptedData]
            String encPath = doc.getFilePath() + ".enc";
            byte[] iv = encResult.iv();
            byte[] encAesKey = encResult.encryptedAesKey();
            byte[] encData = encResult.encryptedFile();
            ByteBuffer buf = ByteBuffer.allocate(4 + iv.length + 4 + encAesKey.length + encData.length);
            buf.putInt(iv.length);
            buf.put(iv);
            buf.putInt(encAesKey.length);
            buf.put(encAesKey);
            buf.put(encData);
            java.nio.file.Files.write(java.nio.file.Paths.get(encPath), buf.array());

            // Save all fields to DB
            documentService.updateDocumentEncryption(id, encPath, recipientId, "ENCRYPTED");
            auditService.log(userId, id, "ENCRYPT", "SUCCESS", null);

            Document updated = documentService.getDocument(id);
            return ResponseEntity.ok(documentMapper.toDto(updated));
        } catch (Exception e) {
            throw new RuntimeException(e.getMessage(), e);
        }
    }

    @Override
    public ResponseEntity<DocumentDTO> decryptDocument(UUID id) {
        try {
            UUID userId = SecurityContextHelper.getUserId(request);
            Document doc = documentService.getDocument(id);

            if (!"ENCRYPTED".equals(doc.getStatus()) && !"RECEIVED".equals(doc.getStatus()) && !"SENT".equals(doc.getStatus())) {
                throw new com.securemail.common.exception.ConflictException(
                        "Document must be ENCRYPTED, RECEIVED, or SENT but is " + doc.getStatus());
            }

            String encPath = doc.getEncryptedFilePath() != null ? doc.getEncryptedFilePath() : doc.getFilePath();
            byte[] composite = java.nio.file.Files.readAllBytes(java.nio.file.Paths.get(encPath));

            // Parse composite: [ivLen][iv][aesKeyLen][encAesKey][encryptedData]
            ByteBuffer buf = ByteBuffer.wrap(composite);
            int ivLen = buf.getInt();
            byte[] iv = new byte[ivLen];
            buf.get(iv);
            int aesKeyLen = buf.getInt();
            byte[] encAesKey = new byte[aesKeyLen];
            buf.get(encAesKey);
            byte[] encData = new byte[buf.remaining()];
            buf.get(encData);

            byte[] privateKeyBytes = keyService.decryptPrivateKey(userId, "default-password");
            byte[] decryptedData = cryptoService.decrypt(encData, iv, encAesKey, privateKeyBytes);

            // Save decrypted file
            String decPath = doc.getFilePath().replace(".enc", "") + ".dec";
            java.nio.file.Files.write(java.nio.file.Paths.get(decPath), decryptedData);

            documentService.updateDocumentDecryption(id, decPath, "DECRYPTED");
            auditService.log(userId, id, "DECRYPT", "SUCCESS", null);

            Document updated = documentService.getDocument(id);
            return ResponseEntity.ok(documentMapper.toDto(updated));
        } catch (Exception e) {
            throw new RuntimeException(e.getMessage(), e);
        }
    }

    @Override
    public ResponseEntity<VerificationResultDTO> verifyDocument(UUID id) {
        try {
            UUID userId = SecurityContextHelper.getUserId(request);
            Document doc = documentService.getDocument(id);

            // Read the decrypted or original file
            String dataPath = doc.getDecryptedFilePath() != null ? doc.getDecryptedFilePath() : doc.getFilePath();
            byte[] fileData = java.nio.file.Files.readAllBytes(java.nio.file.Paths.get(dataPath));

            String sigBase64 = doc.getSignature();
            if (sigBase64 == null || sigBase64.isEmpty()) {
                VerificationResultDTO result = new VerificationResultDTO();
                result.setDocumentId(id);
                result.setValid(false);
                result.setStatus("NO_SIGNATURE");
                return ResponseEntity.ok(result);
            }

            byte[] signatureBytes = Base64.getDecoder().decode(sigBase64);
            UUID signerUserId = doc.getSenderId() != null ? doc.getSenderId() : doc.getOwnerId();
            if (signerUserId == null) {
                VerificationResultDTO noSigner = new VerificationResultDTO();
                noSigner.setDocumentId(id);
                noSigner.setValid(false);
                noSigner.setStatus("NO_SIGNER");
                return ResponseEntity.ok(noSigner);
            }
            PublicKey signerKey = keyService.loadPublicKey(signerUserId);
            boolean valid = cryptoService.verify(fileData, signatureBytes, signerKey);

            String newStatus = valid ? "VERIFIED" : "FAILED";
            documentService.updateStatus(id, newStatus);
            auditService.log(userId, id, "VERIFY", valid ? "SUCCESS" : "FAILED", null);

            VerificationResultDTO result = new VerificationResultDTO();
            result.setDocumentId(id);
            result.setValid(valid);
            result.setStatus(newStatus);
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            throw new RuntimeException(e.getMessage(), e);
        }
    }

    @Override
    public ResponseEntity<DocumentDTO> sendDocument(UUID id, UUID recipientId, String recipientEmail) {
        try {
            UUID userId = SecurityContextHelper.getUserId(request);
            Document doc = documentService.getDocument(id);

            // Sign if needed
            if ("CREATED".equals(doc.getStatus())) {
                byte[] fileData = java.nio.file.Files.readAllBytes(java.nio.file.Paths.get(doc.getFilePath()));
                byte[] privateKeyBytes = keyService.decryptPrivateKey(userId, "default-password");
                byte[] signature = cryptoService.sign(fileData, privateKeyBytes);
                documentService.updateSignature(id, Base64.getEncoder().encodeToString(signature), "SIGNED");
                auditService.log(userId, id, "SIGN", "SUCCESS", null);
                doc = documentService.getDocument(id);
            }

            // Encrypt if needed
            if ("SIGNED".equals(doc.getStatus())) {
                byte[] fileData = java.nio.file.Files.readAllBytes(java.nio.file.Paths.get(doc.getFilePath()));
                PublicKey recipientKey = keyService.loadPublicKey(recipientId);
                CryptoService.EncryptionResult encResult = cryptoService.encrypt(fileData, recipientKey);

                String encPath = doc.getFilePath() + ".enc";
                ByteBuffer buf = ByteBuffer.allocate(4 + encResult.iv().length + 4 + encResult.encryptedAesKey().length + encResult.encryptedFile().length);
                buf.putInt(encResult.iv().length);
                buf.put(encResult.iv());
                buf.putInt(encResult.encryptedAesKey().length);
                buf.put(encResult.encryptedAesKey());
                buf.put(encResult.encryptedFile());
                java.nio.file.Files.write(java.nio.file.Paths.get(encPath), buf.array());

                documentService.updateDocumentEncryption(id, encPath, recipientId, "ENCRYPTED");
                auditService.log(userId, id, "ENCRYPT", "SUCCESS", null);
                doc = documentService.getDocument(id);
            }

            // Send via email
            if ("ENCRYPTED".equals(doc.getStatus())) {
                String encPath = doc.getEncryptedFilePath();
                byte[] encFileData = java.nio.file.Files.readAllBytes(java.nio.file.Paths.get(encPath));
                String attachmentBase64 = Base64.getEncoder().encodeToString(encFileData);

                documentService.updateDocumentSending(id, userId, "SENDING");
                emailServiceClient.enqueue(id, recipientEmail, "sender@securemail.local",
                        "Encrypted document: " + doc.getOriginalFilename(), attachmentBase64,
                        doc.getOriginalFilename() + ".enc");
                documentService.updateStatus(id, "SENT");

                Document updated = documentService.getDocument(id);
                return ResponseEntity.ok(documentMapper.toDto(updated));
            }

            throw new com.securemail.common.exception.ConflictException(
                    "Cannot send document in status " + doc.getStatus());
        } catch (Exception e) {
            throw new RuntimeException(e.getMessage(), e);
        }
    }
}
