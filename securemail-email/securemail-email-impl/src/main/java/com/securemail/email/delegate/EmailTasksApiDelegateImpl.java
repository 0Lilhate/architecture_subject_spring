package com.securemail.email.delegate;

import com.securemail.email.api.controller.EmailTasksApiDelegate;
import com.securemail.email.api.model.EmailTaskDTO;
import com.securemail.email.service.EmailTaskService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class EmailTasksApiDelegateImpl implements EmailTasksApiDelegate {

    private final EmailTaskService emailTaskService;

    @Override
    public ResponseEntity<List<EmailTaskDTO>> listTasks() {
        return ResponseEntity.ok(emailTaskService.listTasks());
    }

    @Override
    public ResponseEntity<EmailTaskDTO> getTask(UUID id) {
        return ResponseEntity.ok(emailTaskService.getTask(id));
    }
}
