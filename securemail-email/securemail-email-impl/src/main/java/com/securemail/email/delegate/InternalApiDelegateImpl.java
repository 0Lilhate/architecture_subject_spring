package com.securemail.email.delegate;

import com.securemail.email.api.controller.InternalApiDelegate;
import com.securemail.email.api.model.EmailEnqueueRequest;
import com.securemail.email.api.model.EmailTaskDTO;
import com.securemail.email.api.model.FetchIncomingRequest;
import com.securemail.email.api.model.FetchIncomingResponse;
import com.securemail.email.service.EmailTaskService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class InternalApiDelegateImpl implements InternalApiDelegate {

    private final EmailTaskService emailTaskService;

    @Override
    public ResponseEntity<EmailTaskDTO> enqueue(EmailEnqueueRequest emailEnqueueRequest) {
        return ResponseEntity.status(HttpStatus.ACCEPTED)
                .body(emailTaskService.enqueue(emailEnqueueRequest));
    }

    @Override
    public ResponseEntity<FetchIncomingResponse> fetchIncoming(FetchIncomingRequest fetchIncomingRequest) {
        return ResponseEntity.ok(emailTaskService.fetchIncoming(fetchIncomingRequest));
    }
}
