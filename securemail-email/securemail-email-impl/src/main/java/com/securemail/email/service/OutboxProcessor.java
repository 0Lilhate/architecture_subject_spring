package com.securemail.email.service;

import com.securemail.email.client.SmtpClient;
import com.securemail.email.domain.EmailTask;
import com.securemail.email.repository.EmailTaskRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
public class OutboxProcessor {

    private final EmailTaskRepository emailTaskRepository;
    private final SmtpClient smtpClient;

    @Value("${email.outbox.base-delay:30000}")
    private long baseDelayMs;

    @Scheduled(fixedDelayString = "${email.outbox.poll-interval:10000}")
    @Transactional
    public void processOutbox() {
        List<EmailTask> tasks = emailTaskRepository.findByStatusIn(List.of("PENDING", "RETRY"));

        for (EmailTask task : tasks) {
            if (task.getNextRetryAt() != null && task.getNextRetryAt().isAfter(LocalDateTime.now())) {
                continue;
            }

            task.setStatus("SENDING");
            emailTaskRepository.save(task);

            try {
                smtpClient.send(task.getRecipientEmail(), task.getSubject(), task.getSenderEmail());
                task.setStatus("SENT");
                task.setSentAt(LocalDateTime.now());
                log.info("Email sent successfully: taskId={}", task.getId());
            } catch (Exception e) {
                task.setAttempts(task.getAttempts() + 1);
                task.setLastError(e.getMessage());

                if (task.getAttempts() >= task.getMaxRetries()) {
                    task.setStatus("FAILED");
                    log.warn("Email permanently failed: taskId={}, attempts={}", task.getId(), task.getAttempts());
                } else {
                    task.setStatus("RETRY");
                    long delay = baseDelayMs * (long) Math.pow(2, task.getAttempts() - 1);
                    task.setNextRetryAt(LocalDateTime.now().plusNanos(delay * 1_000_000));
                    log.info("Email retry scheduled: taskId={}, attempt={}, nextRetry={}", task.getId(), task.getAttempts(), task.getNextRetryAt());
                }
            }
            emailTaskRepository.save(task);
        }
    }
}
