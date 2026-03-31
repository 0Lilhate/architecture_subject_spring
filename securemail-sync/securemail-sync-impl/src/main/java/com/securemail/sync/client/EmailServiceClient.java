package com.securemail.sync.client;

import com.securemail.email.api.model.EmailTaskDTO;
import com.securemail.email.api.model.FetchIncomingResponse;
import com.securemail.email.api.model.FetchIncomingRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;

import java.util.List;

@Component
public class EmailServiceClient {

    private final WebClient webClient;

    public EmailServiceClient(@Value("${services.email.url:http://localhost:8083}") String baseUrl) {
        this.webClient = WebClient.builder().baseUrl(baseUrl).build();
    }

    public FetchIncomingResponse fetchIncoming(FetchIncomingRequest request) {
        return webClient.post()
                .uri("/internal/email/fetch-incoming")
                .bodyValue(request)
                .retrieve()
                .bodyToMono(FetchIncomingResponse.class)
                .block();
    }

    public List<EmailTaskDTO> getAllTasks() {
        return webClient.get()
                .uri("/api/email/tasks")
                .retrieve()
                .bodyToFlux(EmailTaskDTO.class)
                .collectList()
                .block();
    }
}
