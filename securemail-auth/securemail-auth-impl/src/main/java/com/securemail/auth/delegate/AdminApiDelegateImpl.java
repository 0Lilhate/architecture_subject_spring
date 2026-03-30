package com.securemail.auth.delegate;

import com.securemail.auth.api.controller.AdminApiDelegate;
import com.securemail.auth.api.model.UserDTO;
import com.securemail.auth.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class AdminApiDelegateImpl implements AdminApiDelegate {

    private final UserService userService;

    @Override
    public ResponseEntity<List<UserDTO>> listUsers() {
        return ResponseEntity.ok(userService.listUsers());
    }

    @Override
    public ResponseEntity<UserDTO> changeRoles(UUID id, List<String> requestBody) {
        return ResponseEntity.ok(userService.changeRoles(id, requestBody));
    }

    @Override
    public ResponseEntity<Void> deactivateUser(UUID id) {
        userService.deactivateUser(id);
        return ResponseEntity.noContent().build();
    }
}
