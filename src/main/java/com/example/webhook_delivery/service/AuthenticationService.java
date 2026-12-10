package com.example.Webhook_delivery.service;

import com.example.Webhook_delivery.dto.request.LoginRequest;
import com.example.Webhook_delivery.dto.request.SignupRequest;
import com.example.Webhook_delivery.entity.User;
import com.example.Webhook_delivery.repository.UserRepository;
import com.example.Webhook_delivery.security.JwtService;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class AuthenticationService {

    private final UserRepository userRepository;
    private final BCryptPasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    @Getter
    @AllArgsConstructor
    public static class LoginResponse {
        private String token;
        private Long userId;
        private String name;
        private String email;
    }

    public LoginResponse login(LoginRequest loginRequest) {
        String email = normalizeEmail(loginRequest.getEmail());

        User user = userRepository.findByEmail(email)
                .filter(u -> passwordEncoder.matches(loginRequest.getPassword(), u.getPassword()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid email or password"));

        String token = jwtService.generateToken(user.getEmail());
        return new LoginResponse(token, user.getId(), user.getName(), user.getEmail());
    }

    private String normalizeEmail(String email) {
        return email == null ? "" : email.trim().toLowerCase();
    }


    private static final String EMAIL_REGEX = "^[A-Za-z0-9+_.-]+@[A-Za-z0-9-]+(\\.[A-Za-z0-9-]+)+$";

    @Transactional
    public void signup(SignupRequest signupRequest) {
        String name = signupRequest.getName().trim();
        String email = signupRequest.getEmail().trim().toLowerCase();

        if (!email.matches(EMAIL_REGEX)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid email");
        }

        if (userRepository.existsByEmail(email)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "User already exists");
        }

        User user = new User();
        user.setName(name);
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode(signupRequest.getPassword()));

        userRepository.save(user);
    }
}
