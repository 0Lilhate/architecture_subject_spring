package com.securemail.document.client;

import com.securemail.email.api.model.EmailTaskDTO;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;

@Component
public class EmailServiceClient {

    private final WebClient webClient;

    public EmailServiceClient(@Value("${services.email.url:http://localhost:8083}") String baseUrl) {
        this.webClient = WebClient.builder().baseUrl(baseUrl).build();
    }

    // TODO: implement enqueue email for send workflow
}
