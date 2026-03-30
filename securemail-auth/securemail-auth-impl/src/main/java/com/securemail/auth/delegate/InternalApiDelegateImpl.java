package com.securemail.auth.delegate;

import com.securemail.auth.api.controller.InternalApiDelegate;
import com.securemail.auth.api.model.UserDTO;
import com.securemail.auth.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
@RequiredArgsConstructor
public class InternalApiDelegateImpl implements InternalApiDelegate {

    private final UserService userService;

    @Override
    public ResponseEntity<UserDTO> getUserById(UUID id) {
        return ResponseEntity.ok(userService.getUserById(id));
    }
}
