package com.securemail.sync.client;

import com.securemail.document.api.model.AuditRecordDTO;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;

import java.util.List;

@Component
public class DocumentServiceClient {

    private final WebClient webClient;

    public DocumentServiceClient(@Value("${services.document.url:http://localhost:8082}") String baseUrl) {
        this.webClient = WebClient.builder().baseUrl(baseUrl).build();
    }

    public List<AuditRecordDTO> getAuditData(String from, String to) {
        return webClient.get()
                .uri(uriBuilder -> uriBuilder
                        .path("/internal/documents/audit")
                        .queryParam("from", from)
                        .queryParam("to", to)
                        .build())
                .retrieve()
                .bodyToFlux(AuditRecordDTO.class)
                .collectList()
                .block();
    }
}
