package com.securemail.email.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "incoming_emails", schema = "email_schema")
@Getter @Setter @NoArgsConstructor
public class IncomingEmail {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "message_id", nullable = false, unique = true)
    private String messageId;

    @Column(name = "from_address", nullable = false)
    private String fromAddress;

    private String subject;

    @Column(name = "has_attachment")
    private boolean hasAttachment;

    @Column(nullable = false)
    private boolean processed = false;

    @Column(name = "received_at", nullable = false, updatable = false)
    private LocalDateTime receivedAt;

    @PrePersist
    protected void onCreate() { receivedAt = LocalDateTime.now(); }
}
