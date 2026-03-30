package com.securemail.document.service;

import com.securemail.document.api.model.PublicKeyDTO;
import com.securemail.document.domain.UserKey;
import com.securemail.document.repository.UserKeyRepository;
import com.securemail.common.exception.ConflictException;
import com.securemail.common.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.PBEKeySpec;
import javax.crypto.spec.SecretKeySpec;
import java.security.*;
import java.util.Base64;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class KeyService {

    private final UserKeyRepository userKeyRepository;

    @Transactional
    public PublicKeyDTO generateKeyPair(UUID userId, String password) {
        if (userKeyRepository.existsByUserId(userId)) {
            throw new ConflictException("User already has a key pair");
        }

        try {
            KeyPairGenerator gen = KeyPairGenerator.getInstance("RSA");
            gen.initialize(2048);
            KeyPair keyPair = gen.generateKeyPair();

            String publicPem = encodeToPem(keyPair.getPublic().getEncoded(), "PUBLIC KEY");
            String encryptedPrivatePem = encryptPrivateKey(keyPair.getPrivate().getEncoded(), password);

            UserKey userKey = new UserKey();
            userKey.setUserId(userId);
            userKey.setPublicKeyPem(publicPem);
            userKey.setEncryptedPrivateKeyPem(encryptedPrivatePem);
            userKey.setAlgorithm("RSA");
            userKey.setKeySize(2048);
            userKeyRepository.save(userKey);

            PublicKeyDTO dto = new PublicKeyDTO();
            dto.setUserId(userId);
            dto.setPublicKey(publicPem);
            dto.setAlgorithm("RSA");
            dto.setKeySize(2048);
            return dto;
        } catch (GeneralSecurityException e) {
            throw new RuntimeException("Key generation failed", e);
        }
    }

    @Transactional(readOnly = true)
    public PublicKeyDTO getPublicKey(UUID userId) {
        UserKey key = userKeyRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Key pair", userId));
        PublicKeyDTO dto = new PublicKeyDTO();
        dto.setUserId(userId);
        dto.setPublicKey(key.getPublicKeyPem());
        dto.setAlgorithm(key.getAlgorithm());
        dto.setKeySize(key.getKeySize());
        return dto;
    }

    public byte[] decryptPrivateKey(UUID userId, String password) {
        UserKey key = userKeyRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Key pair", userId));
        try {
            return decryptPrivateKeyBytes(key.getEncryptedPrivateKeyPem(), password);
        } catch (Exception e) {
            throw new IllegalArgumentException("Failed to decrypt private key");
        }
    }

    public PublicKey loadPublicKey(UUID userId) {
        UserKey key = userKeyRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Key pair", userId));
        try {
            String pem = key.getPublicKeyPem()
                    .replace("-----BEGIN PUBLIC KEY-----", "")
                    .replace("-----END PUBLIC KEY-----", "")
                    .replaceAll("\\s", "");
            byte[] decoded = Base64.getDecoder().decode(pem);
            return KeyFactory.getInstance("RSA").generatePublic(new java.security.spec.X509EncodedKeySpec(decoded));
        } catch (Exception e) {
            throw new RuntimeException("Failed to load public key", e);
        }
    }

    private String encodeToPem(byte[] keyBytes, String type) {
        String base64 = Base64.getMimeEncoder(64, "\n".getBytes()).encodeToString(keyBytes);
        return "-----BEGIN " + type + "-----\n" + base64 + "\n-----END " + type + "-----";
    }

    private String encryptPrivateKey(byte[] privateKeyBytes, String password) throws GeneralSecurityException {
        byte[] salt = new byte[16];
        SecureRandom.getInstanceStrong().nextBytes(salt);
        byte[] iv = new byte[12];
        SecureRandom.getInstanceStrong().nextBytes(iv);

        SecretKey aesKey = deriveKey(password, salt);
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.ENCRYPT_MODE, aesKey, new GCMParameterSpec(128, iv));
        byte[] encrypted = cipher.doFinal(privateKeyBytes);

        // Format: base64(salt + iv + encrypted)
        byte[] combined = new byte[salt.length + iv.length + encrypted.length];
        System.arraycopy(salt, 0, combined, 0, salt.length);
        System.arraycopy(iv, 0, combined, salt.length, iv.length);
        System.arraycopy(encrypted, 0, combined, salt.length + iv.length, encrypted.length);
        return Base64.getEncoder().encodeToString(combined);
    }

    private byte[] decryptPrivateKeyBytes(String encryptedPem, String password) throws GeneralSecurityException {
        byte[] combined = Base64.getDecoder().decode(encryptedPem);
        byte[] salt = new byte[16];
        byte[] iv = new byte[12];
        byte[] encrypted = new byte[combined.length - 28];
        System.arraycopy(combined, 0, salt, 0, 16);
        System.arraycopy(combined, 16, iv, 0, 12);
        System.arraycopy(combined, 28, encrypted, 0, encrypted.length);

        SecretKey aesKey = deriveKey(password, salt);
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.DECRYPT_MODE, aesKey, new GCMParameterSpec(128, iv));
        return cipher.doFinal(encrypted);
    }

    private SecretKey deriveKey(String password, byte[] salt) throws GeneralSecurityException {
        PBEKeySpec spec = new PBEKeySpec(password.toCharArray(), salt, 65536, 256);
        SecretKeyFactory factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");
        byte[] keyBytes = factory.generateSecret(spec).getEncoded();
        return new SecretKeySpec(keyBytes, "AES");
    }
}
