package com.securemail.document.service;

import com.securemail.document.api.model.DocumentDTO;
import com.securemail.document.client.EmailServiceClient;
import com.securemail.document.domain.Document;
import com.securemail.document.mapper.DocumentMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.security.PublicKey;
import java.util.Base64;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class SendWorkflowService {

    private final DocumentService documentService;
    private final KeyService keyService;
    private final CryptoService cryptoService;
    private final AuditService auditService;
    private final EmailServiceClient emailServiceClient;
    private final DocumentMapper documentMapper;

    public DocumentDTO sendDocument(UUID documentId, UUID senderId, UUID recipientId, String recipientEmail, String senderPassword) {
        try {
            // 1. Sign
            Document doc = documentService.getDocument(documentId);
            documentService.validateStatusTransition(doc, "CREATED");

            byte[] fileData = Files.readAllBytes(Paths.get(doc.getFilePath()));
            byte[] privateKeyBytes = keyService.decryptPrivateKey(senderId, senderPassword);
            byte[] signature = cryptoService.sign(fileData, privateKeyBytes);
            doc.setSignature(Base64.getEncoder().encodeToString(signature));
            doc.setStatus("SIGNED");
            doc.setSenderId(senderId);
            doc.setRecipientId(recipientId);
            auditService.log(senderId, documentId, "SIGN", "SUCCESS", null);

            // 2. Encrypt
            PublicKey recipientKey = keyService.loadPublicKey(recipientId);
            CryptoService.EncryptionResult result = cryptoService.encrypt(fileData, recipientKey);
            String encryptedPath = doc.getFilePath() + ".enc";
            Files.write(Paths.get(encryptedPath), result.encryptedFile());
            doc.setEncryptedFilePath(encryptedPath);
            doc.setStatus("ENCRYPTED");
            auditService.log(senderId, documentId, "ENCRYPT", "SUCCESS", null);

            // 3. Enqueue email
            doc.setStatus("SENDING");
            documentService.updateStatus(documentId, "SENDING");

            // TODO: call emailServiceClient.enqueue(...) when EmailServiceClient is fully implemented

            return documentMapper.toDto(doc);
        } catch (IOException e) {
            throw new RuntimeException("Send workflow failed: " + e.getMessage(), e);
        }
    }
}
