package com.securemail.sync.service;

import com.securemail.document.api.model.AuditRecordDTO;
import com.securemail.email.api.model.EmailTaskDTO;
import com.securemail.sync.api.model.EmailReportDTO;
import com.securemail.sync.api.model.OperationsReportDTO;
import com.securemail.sync.api.model.PeriodDTO;
import com.securemail.sync.api.model.SummaryReportDTO;
import com.securemail.sync.client.DocumentServiceClient;
import com.securemail.sync.client.EmailServiceClient;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class ReportAggregator {

    private final DocumentServiceClient documentServiceClient;
    private final EmailServiceClient emailServiceClient;

    public EmailReportDTO generateEmailReport(String from, String to) {
        LocalDate fromDate = parseDate(from);
        LocalDate toDate = parseDate(to);

        List<EmailTaskDTO> allTasks = emailServiceClient.getAllTasks();

        // Filter tasks within the date range
        List<EmailTaskDTO> filtered = allTasks.stream()
                .filter(t -> {
                    if (t.getCreatedAt() == null) return false;
                    LocalDate taskDate = t.getCreatedAt().toLocalDate();
                    return !taskDate.isBefore(fromDate) && !taskDate.isAfter(toDate);
                })
                .toList();

        long total = filtered.size();
        long sent = filtered.stream().filter(t -> "SENT".equals(t.getStatus())).count();
        long failed = filtered.stream().filter(t -> "FAILED".equals(t.getStatus())).count();

        long days = Math.max(1, ChronoUnit.DAYS.between(fromDate, toDate));
        double avgPerDay = (double) total / days;
        double failureRate = total > 0 ? (double) failed / total : 0.0;

        EmailReportDTO dto = new EmailReportDTO();
        dto.setTotal(total);
        dto.setSent(sent);
        dto.setFailed(failed);
        dto.setAvgPerDay(Math.round(avgPerDay * 100.0) / 100.0);
        dto.setFailureRate(Math.round(failureRate * 10000.0) / 10000.0);
        return dto;
    }

    public OperationsReportDTO generateOperationsReport(String from, String to) {
        parseDate(from);
        parseDate(to);

        List<AuditRecordDTO> auditData = documentServiceClient.getAuditData(from, to);

        Map<String, Long> byType = new HashMap<>();
        long successCount = 0;

        for (AuditRecordDTO record : auditData) {
            byType.merge(record.getOperation(), 1L, Long::sum);
            if ("SUCCESS".equals(record.getStatus())) {
                successCount++;
            }
        }

        long total = auditData.size();
        double successRate = total > 0 ? (double) successCount / total : 0.0;

        OperationsReportDTO dto = new OperationsReportDTO();
        dto.setTotal(total);
        dto.setByType(byType);
        dto.setSuccessRate(Math.round(successRate * 10000.0) / 10000.0);
        return dto;
    }

    public SummaryReportDTO generateSummaryReport(String from, String to) {
        EmailReportDTO emails = generateEmailReport(from, to);
        OperationsReportDTO operations = generateOperationsReport(from, to);

        PeriodDTO period = new PeriodDTO();
        period.setFrom(from);
        period.setTo(to);

        SummaryReportDTO dto = new SummaryReportDTO();
        dto.setPeriod(period);
        dto.setEmails(emails);
        dto.setOperations(operations);
        return dto;
    }

    private LocalDate parseDate(String dateStr) {
        try {
            return LocalDate.parse(dateStr);
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("Invalid date format: '" + dateStr + "'. Expected yyyy-MM-dd");
        }
    }
}
