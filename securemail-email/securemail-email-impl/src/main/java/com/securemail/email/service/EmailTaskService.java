package com.securemail.email.service;

import com.securemail.email.api.model.EmailEnqueueRequest;
import com.securemail.email.api.model.EmailTaskDTO;
import com.securemail.email.api.model.FetchIncomingRequest;
import com.securemail.email.api.model.FetchIncomingResponse;
import com.securemail.email.client.DocumentServiceClient;
import com.securemail.email.client.ImapClient;
import com.securemail.email.domain.EmailTask;
import com.securemail.email.domain.IncomingEmail;
import com.securemail.email.mapper.EmailTaskMapper;
import com.securemail.email.repository.EmailTaskRepository;
import com.securemail.email.repository.IncomingEmailRepository;
import com.securemail.common.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class EmailTaskService {

    private final EmailTaskRepository emailTaskRepository;
    private final IncomingEmailRepository incomingEmailRepository;
    private final ImapClient imapClient;
    private final EmailTaskMapper emailTaskMapper;

    @Value("${email.outbox.max-retries:3}")
    private int maxRetries;

    @Transactional
    public EmailTaskDTO enqueue(EmailEnqueueRequest request) {
        List<String> activeStatuses = List.of("PENDING", "SENDING", "RETRY");
        if (emailTaskRepository.existsByDocumentIdAndRecipientEmailAndStatusIn(
                request.getDocumentId(), request.getRecipientEmail(), activeStatuses)) {
            throw new com.securemail.common.exception.ConflictException(
                    "Active email task already exists for this document and recipient");
        }

        EmailTask task = new EmailTask();
        task.setDocumentId(request.getDocumentId());
        task.setSenderEmail(request.getSenderEmail());
        task.setRecipientEmail(request.getRecipientEmail());
        task.setSubject(request.getSubject());
        task.setStatus("PENDING");
        task.setMaxRetries(maxRetries);

        EmailTask saved = emailTaskRepository.save(task);
        return emailTaskMapper.toDto(saved);
    }

    @Transactional(readOnly = true)
    public List<EmailTaskDTO> listTasks() {
        return emailTaskRepository.findAll().stream()
                .map(emailTaskMapper::toDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public EmailTaskDTO getTask(UUID id) {
        EmailTask task = emailTaskRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("EmailTask", id));
        return emailTaskMapper.toDto(task);
    }

    @Transactional
    public FetchIncomingResponse fetchIncoming(FetchIncomingRequest request) {
        String folder = request.getFolder() != null ? request.getFolder() : "INBOX";
        List<ImapClient.FetchedEmail> fetched = imapClient.fetchUnseen(folder);

        int found = fetched.size();
        int newCount = 0;
        int duplicates = 0;

        for (ImapClient.FetchedEmail email : fetched) {
            String msgId = email.messageId;
            if (msgId != null && incomingEmailRepository.existsByMessageId(msgId)) {
                duplicates++;
                continue;
            }

            IncomingEmail incoming = new IncomingEmail();
            incoming.setMessageId(msgId);
            incoming.setFromAddress(email.fromAddress);
            incoming.setSubject(email.subject);
            incoming.setHasAttachment(email.hasAttachment);
            incoming.setProcessed(false);
            incomingEmailRepository.save(incoming);
            newCount++;
        }

        FetchIncomingResponse response = new FetchIncomingResponse();
        response.setFound(found);
        response.setNewCount(newCount);
        response.setDuplicates(duplicates);
        return response;
    }
}
