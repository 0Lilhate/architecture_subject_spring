package com.securemail.auth.delegate;

import com.securemail.auth.api.controller.AuthApiDelegate;
import com.securemail.auth.api.model.LoginRequest;
import com.securemail.auth.api.model.LoginResponse;
import com.securemail.auth.api.model.RegisterRequest;
import com.securemail.auth.api.model.UserDTO;
import com.securemail.auth.service.AuthService;
import com.securemail.auth.service.UserService;
import com.securemail.common.security.SecurityContextHelper;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class AuthApiDelegateImpl implements AuthApiDelegate {

    private final AuthService authService;
    private final UserService userService;
    private final HttpServletRequest request;

    @Override
    public ResponseEntity<UserDTO> register(RegisterRequest registerRequest) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(authService.register(registerRequest));
    }

    @Override
    public ResponseEntity<LoginResponse> login(LoginRequest loginRequest) {
        return ResponseEntity.ok(authService.login(loginRequest));
    }

    @Override
    public ResponseEntity<UserDTO> getCurrentUser() {
        var userId = SecurityContextHelper.getUserId(request);
        return ResponseEntity.ok(userService.getUserById(userId));
    }
}
