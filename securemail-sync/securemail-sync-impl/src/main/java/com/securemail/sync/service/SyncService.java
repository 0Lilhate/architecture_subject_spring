package com.securemail.sync.service;

import com.securemail.common.exception.ConflictException;
import com.securemail.email.api.model.FetchIncomingRequest;
import com.securemail.email.api.model.FetchIncomingResponse;
import com.securemail.sync.api.model.SyncResultDTO;
import com.securemail.sync.client.EmailServiceClient;
import com.securemail.sync.domain.SyncLog;
import com.securemail.sync.repository.SyncLogRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.concurrent.atomic.AtomicBoolean;

@Service
@RequiredArgsConstructor
@Slf4j
public class SyncService {

    private final EmailServiceClient emailServiceClient;
    private final SyncLogRepository syncLogRepository;
    private final AtomicBoolean syncInProgress = new AtomicBoolean(false);

    @Transactional
    public SyncResultDTO triggerSync(String syncType) {
        return triggerSync(syncType, null, null);
    }

    @Transactional
    public SyncResultDTO triggerSync(String syncType, LocalDate periodFrom, LocalDate periodTo) {
        if (!syncInProgress.compareAndSet(false, true)) {
            throw new ConflictException("Sync already in progress");
        }

        SyncLog syncLog = new SyncLog();
        syncLog.setSyncType(syncType);
        syncLog.setStartedAt(LocalDateTime.now());
        syncLog.setPeriodFrom(periodFrom);
        syncLog.setPeriodTo(periodTo);

        try {
            FetchIncomingRequest request = new FetchIncomingRequest();
            request.setFolder("INBOX");
            FetchIncomingResponse response = emailServiceClient.fetchIncoming(request);

            syncLog.setStatus("SUCCESS");
            syncLog.setFoundCount(response.getFound() != null ? response.getFound() : 0);
            syncLog.setNewCount(response.getNewCount() != null ? response.getNewCount() : 0);
        } catch (Exception e) {
            syncLog.setStatus("FAILED");
            syncLog.setErrorMessage(e.getMessage());
            log.error("Sync failed: {}", e.getMessage());
        } finally {
            syncLog.setFinishedAt(LocalDateTime.now());
            syncLogRepository.save(syncLog);
            syncInProgress.set(false);
        }

        Duration duration = Duration.between(syncLog.getStartedAt(), syncLog.getFinishedAt());
        SyncResultDTO result = new SyncResultDTO();
        result.setSyncId(syncLog.getId());
        result.setStatus(syncLog.getStatus());
        result.setFound(syncLog.getFoundCount());
        result.setNewCount(syncLog.getNewCount());
        result.setDuration(duration.toMillis() + "ms");
        return result;
    }
}
