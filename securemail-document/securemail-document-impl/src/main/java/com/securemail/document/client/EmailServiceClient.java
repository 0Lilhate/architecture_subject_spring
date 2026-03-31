package com.securemail.document.client;

import com.securemail.email.api.model.EmailEnqueueRequest;
import com.securemail.email.api.model.EmailTaskDTO;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;

import java.util.UUID;

@Component
public class EmailServiceClient {

    private final WebClient webClient;

    public EmailServiceClient(@Value("${services.email.url:http://localhost:8083}") String baseUrl) {
        this.webClient = WebClient.builder().baseUrl(baseUrl).build();
    }

    public EmailTaskDTO enqueue(UUID documentId, String recipientEmail, String senderEmail,
                                String subject, String attachmentData, String attachmentFilename) {
        EmailEnqueueRequest req = new EmailEnqueueRequest();
        req.setDocumentId(documentId);
        req.setRecipientEmail(recipientEmail);
        req.setSenderEmail(senderEmail);
        req.setSubject(subject);
        req.setAttachmentData(attachmentData);
        req.setAttachmentFilename(attachmentFilename);

        return webClient.post()
                .uri("/internal/email/enqueue")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(req)
                .retrieve()
                .bodyToMono(EmailTaskDTO.class)
                .block();
    }
}
