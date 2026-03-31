package com.securemail.sync.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class SyncScheduler {

    private final SyncService syncService;

    @Scheduled(cron = "${sync.cron:0 */5 * * * *}")
    public void scheduledSync() {
        log.info("Scheduled sync triggered");
        try {
            syncService.triggerSync("SCHEDULED");
        } catch (Exception e) {
            log.error("Scheduled sync failed: {}", e.getMessage());
        }
    }
}
