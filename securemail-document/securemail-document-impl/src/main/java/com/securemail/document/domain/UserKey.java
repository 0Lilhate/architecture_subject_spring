package com.securemail.document.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "user_keys", schema = "document_schema")
@Getter @Setter @NoArgsConstructor
public class UserKey {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(name = "public_key_pem", nullable = false, columnDefinition = "text")
    private String publicKeyPem;

    @Column(name = "encrypted_private_key_pem", nullable = false, columnDefinition = "text")
    private String encryptedPrivateKeyPem;

    @Column(nullable = false, length = 10)
    private String algorithm;

    @Column(name = "key_size", nullable = false)
    private int keySize;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() { createdAt = LocalDateTime.now(); }
}
