package com.securemail.document.service;

import com.securemail.document.api.model.DocumentDTO;
import com.securemail.document.domain.Document;
import com.securemail.document.mapper.DocumentMapper;
import com.securemail.document.repository.DocumentRepository;
import com.securemail.common.exception.ResourceNotFoundException;
import com.securemail.common.exception.ConflictException;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Base64;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class DocumentService {

    private final DocumentRepository documentRepository;
    private final DocumentMapper documentMapper;

    @Value("${document.storage-path:./storage}")
    private String storagePath;

    @Transactional
    public DocumentDTO upload(MultipartFile file, String description, UUID ownerId) throws IOException {
        Path dir = Paths.get(storagePath, ownerId.toString());
        Files.createDirectories(dir);
        String filename = UUID.randomUUID() + "_" + file.getOriginalFilename();
        Path filePath = dir.resolve(filename);
        Files.write(filePath, file.getBytes());

        Document doc = new Document();
        doc.setOwnerId(ownerId);
        doc.setOriginalFilename(file.getOriginalFilename());
        doc.setFilePath(filePath.toString());
        doc.setStatus("CREATED");

        Document saved = documentRepository.save(doc);
        return documentMapper.toDto(saved);
    }

    @Transactional(readOnly = true)
    public Page<DocumentDTO> listDocuments(UUID userId, String role, int page, int size) {
        Page<Document> docs;
        if ("ADMIN".equals(role) || "AUDITOR".equals(role)) {
            docs = documentRepository.findAll(PageRequest.of(page, size));
        } else {
            docs = documentRepository.findByOwnerId(userId, PageRequest.of(page, size));
        }
        return docs.map(documentMapper::toDto);
    }

    @Transactional(readOnly = true)
    public byte[] downloadFile(UUID documentId, UUID userId, String role) throws IOException {
        Document doc = getDocumentWithAccessCheck(documentId, userId, role);
        return Files.readAllBytes(Paths.get(doc.getFilePath()));
    }

    @Transactional(readOnly = true)
    public Document getDocument(UUID id) {
        return documentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Document", id));
    }

    public Document getDocumentWithAccessCheck(UUID documentId, UUID userId, String role) {
        Document doc = getDocument(documentId);
        if (!"ADMIN".equals(role) && !"AUDITOR".equals(role) && !doc.getOwnerId().equals(userId)) {
            throw new com.securemail.common.exception.AccessDeniedException("Access denied");
        }
        return doc;
    }

    @Transactional
    public Document updateStatus(UUID documentId, String newStatus) {
        Document doc = getDocument(documentId);
        doc.setStatus(newStatus);
        return documentRepository.save(doc);
    }

    @Transactional
    public Document updateSignature(UUID documentId, String signature, String status) {
        Document doc = getDocument(documentId);
        doc.setSignature(signature);
        doc.setStatus(status);
        return documentRepository.save(doc);
    }

    @Transactional
    public Document updateDocumentEncryption(UUID documentId, String encryptedFilePath, UUID recipientId, String status) {
        Document doc = getDocument(documentId);
        doc.setEncryptedFilePath(encryptedFilePath);
        doc.setRecipientId(recipientId);
        doc.setStatus(status);
        return documentRepository.save(doc);
    }

    @Transactional
    public Document updateDocumentDecryption(UUID documentId, String decryptedFilePath, String status) {
        Document doc = getDocument(documentId);
        doc.setDecryptedFilePath(decryptedFilePath);
        doc.setStatus(status);
        return documentRepository.save(doc);
    }

    @Transactional
    public Document updateDocumentSending(UUID documentId, UUID senderId, String status) {
        Document doc = getDocument(documentId);
        doc.setSenderId(senderId);
        doc.setStatus(status);
        return documentRepository.save(doc);
    }

    public void validateStatusTransition(Document doc, String requiredStatus) {
        if (!requiredStatus.equals(doc.getStatus())) {
            throw new ConflictException("Document must be " + requiredStatus + " but is " + doc.getStatus());
        }
    }

    @Transactional
    public DocumentDTO registerIncoming(String fromAddress, String messageId, String attachmentBase64, String originalFilename) throws IOException {
        Path dir = Paths.get(storagePath, "incoming");
        Files.createDirectories(dir);
        String filename = UUID.randomUUID() + "_" + originalFilename;
        Path filePath = dir.resolve(filename);
        Files.write(filePath, Base64.getDecoder().decode(attachmentBase64));

        Document doc = new Document();
        doc.setOriginalFilename(originalFilename);
        doc.setFilePath(filePath.toString());
        doc.setStatus("RECEIVED");

        Document saved = documentRepository.save(doc);
        return documentMapper.toDto(saved);
    }
}
