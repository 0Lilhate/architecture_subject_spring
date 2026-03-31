package com.securemail.sync.delegate;

import com.securemail.sync.api.controller.SyncApiDelegate;
import com.securemail.sync.api.model.PeriodSyncRequest;
import com.securemail.sync.api.model.SyncHistoryPage;
import com.securemail.sync.api.model.SyncResultDTO;
import com.securemail.sync.domain.SyncLog;
import com.securemail.sync.mapper.SyncMapper;
import com.securemail.sync.repository.SyncLogRepository;
import com.securemail.sync.service.SyncService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class SyncApiDelegateImpl implements SyncApiDelegate {

    private final SyncService syncService;
    private final SyncLogRepository syncLogRepository;
    private final SyncMapper syncMapper;

    @Override
    public ResponseEntity<SyncResultDTO> trigger() {
        return ResponseEntity.ok(syncService.triggerSync("MANUAL"));
    }

    @Override
    public ResponseEntity<SyncResultDTO> periodSync(PeriodSyncRequest periodSyncRequest) {
        java.time.LocalDate from = periodSyncRequest.getStartDate();
        java.time.LocalDate to = periodSyncRequest.getEndDate();
        return ResponseEntity.ok(syncService.triggerSync("PERIOD", from, to));
    }

    @Override
    public ResponseEntity<SyncHistoryPage> history(Integer page, Integer size) {
        int p = page != null ? page : 0;
        int s = size != null ? size : 20;
        Page<SyncLog> logs = syncLogRepository.findAll(PageRequest.of(p, s));

        SyncHistoryPage response = new SyncHistoryPage();
        response.setContent(logs.getContent().stream().map(syncMapper::toDto).toList());
        response.setPage(p);
        response.setSize(s);
        response.setTotalElements(logs.getTotalElements());
        response.setTotalPages(logs.getTotalPages());
        return ResponseEntity.ok(response);
    }
}
