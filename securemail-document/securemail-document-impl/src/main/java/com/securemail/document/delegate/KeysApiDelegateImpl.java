package com.securemail.document.delegate;

import com.securemail.document.api.controller.KeysApiDelegate;
import com.securemail.document.api.model.PublicKeyDTO;
import com.securemail.document.service.KeyService;
import com.securemail.common.security.SecurityContextHelper;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
@RequiredArgsConstructor
public class KeysApiDelegateImpl implements KeysApiDelegate {

    private final KeyService keyService;
    private final HttpServletRequest request;

    @Override
    public ResponseEntity<PublicKeyDTO> generateKeyPair() {
        UUID userId = SecurityContextHelper.getUserId(request);
        // Note: password should come from request in real impl
        PublicKeyDTO dto = keyService.generateKeyPair(userId, "default-password");
        return ResponseEntity.ok(dto);
    }

    @Override
    public ResponseEntity<PublicKeyDTO> getPublicKey(UUID userId) {
        return ResponseEntity.ok(keyService.getPublicKey(userId));
    }
}
