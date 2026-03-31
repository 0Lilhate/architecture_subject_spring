package com.securemail.sync.delegate;

import com.securemail.sync.api.controller.ReportsApiDelegate;
import com.securemail.sync.api.model.EmailReportDTO;
import com.securemail.sync.api.model.OperationsReportDTO;
import com.securemail.sync.api.model.SummaryReportDTO;
import com.securemail.sync.service.ReportAggregator;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ReportsApiDelegateImpl implements ReportsApiDelegate {

    private final ReportAggregator reportAggregator;

    @Override
    public ResponseEntity<EmailReportDTO> emailReport(String from, String to) {
        return ResponseEntity.ok(reportAggregator.generateEmailReport(from, to));
    }

    @Override
    public ResponseEntity<OperationsReportDTO> operationsReport(String from, String to) {
        return ResponseEntity.ok(reportAggregator.generateOperationsReport(from, to));
    }

    @Override
    public ResponseEntity<SummaryReportDTO> summaryReport(String from, String to) {
        return ResponseEntity.ok(reportAggregator.generateSummaryReport(from, to));
    }
}
