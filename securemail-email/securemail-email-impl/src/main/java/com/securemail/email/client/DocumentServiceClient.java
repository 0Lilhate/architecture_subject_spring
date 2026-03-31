package com.securemail.email.client;

import com.securemail.document.api.model.DocumentDTO;
import com.securemail.document.api.model.IncomingDocumentRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;

@Component
public class DocumentServiceClient {

    private final WebClient webClient;

    public DocumentServiceClient(@Value("${services.document.url:http://localhost:8082}") String baseUrl) {
        this.webClient = WebClient.builder().baseUrl(baseUrl).build();
    }

    public DocumentDTO registerIncoming(IncomingDocumentRequest request) {
        return webClient.post()
                .uri("/internal/documents/incoming")
                .bodyValue(request)
                .retrieve()
                .bodyToMono(DocumentDTO.class)
                .block();
    }
}
