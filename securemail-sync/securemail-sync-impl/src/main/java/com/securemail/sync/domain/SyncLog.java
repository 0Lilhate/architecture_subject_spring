package com.securemail.sync.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "sync_log", schema = "sync_schema")
@Getter @Setter @NoArgsConstructor
public class SyncLog {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "sync_type", nullable = false, length = 20)
    private String syncType;

    @Column(nullable = false, length = 20)
    private String status;

    @Column(name = "found_count")
    private int foundCount;

    @Column(name = "new_count")
    private int newCount;

    @Column(name = "error_message")
    private String errorMessage;

    @Column(name = "started_at", nullable = false)
    private LocalDateTime startedAt;

    @Column(name = "finished_at")
    private LocalDateTime finishedAt;

    @Column(name = "period_from")
    private java.time.LocalDate periodFrom;

    @Column(name = "period_to")
    private java.time.LocalDate periodTo;
}
