package com.securemail.auth.service;

import com.securemail.auth.api.model.LoginRequest;
import com.securemail.auth.api.model.LoginResponse;
import com.securemail.auth.api.model.RegisterRequest;
import com.securemail.auth.api.model.UserDTO;
import com.securemail.auth.domain.RoleEntity;
import com.securemail.auth.domain.User;
import com.securemail.auth.mapper.UserMapper;
import com.securemail.auth.repository.RoleRepository;
import com.securemail.auth.repository.UserRepository;
import com.securemail.auth.security.JwtProvider;
import com.securemail.common.exception.ConflictException;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtProvider jwtProvider;
    private final UserMapper userMapper;

    @Transactional
    public UserDTO register(RegisterRequest request) {
        if (userRepository.existsByUsername(request.getUsername())) {
            throw new ConflictException("Username already exists");
        }
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new ConflictException("Email already exists");
        }

        RoleEntity userRole = roleRepository.findByName("USER")
                .orElseThrow(() -> new IllegalStateException("Role USER not found in database"));

        User user = new User();
        user.setUsername(request.getUsername());
        user.setEmail(request.getEmail());
        user.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        user.getRoles().add(userRole);

        User saved = userRepository.save(user);
        return userMapper.toDto(saved);
    }

    @Transactional(readOnly = true)
    public LoginResponse login(LoginRequest request) {
        User user = userRepository.findByUsername(request.getUsername())
                .orElseThrow(() -> new org.springframework.security.authentication.BadCredentialsException("Invalid credentials"));

        if (!user.isActive()) {
            throw new org.springframework.security.authentication.BadCredentialsException("Account is deactivated");
        }

        if (!passwordEncoder.matches(request.getPassword(), user.getPasswordHash())) {
            throw new org.springframework.security.authentication.BadCredentialsException("Invalid credentials");
        }

        List<String> roles = user.getRoles().stream()
                .map(RoleEntity::getName)
                .toList();

        String token = jwtProvider.generateToken(user.getId(), user.getUsername(), roles);

        LoginResponse response = new LoginResponse();
        response.setToken(token);
        response.setType("Bearer");
        response.setExpiresIn(jwtProvider.getExpirationSeconds());
        return response;
    }
}
