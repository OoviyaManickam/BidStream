package com.bidstream.laauth.service;

import com.bidstream.laauth.dto.AuthRequest;
import com.bidstream.laauth.dto.AuthResponse;
import com.bidstream.laauth.model.AppUser;
import com.bidstream.laauth.repository.AppUserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
@Slf4j
public class AuthService {

    private final AppUserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthResponse register(AuthRequest req) {
        String username = req.username().trim();
        if (userRepository.existsByUsername(username)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Username already taken");
        }
        AppUser user = AppUser.builder()
                .username(username)
                .passwordHash(passwordEncoder.encode(req.password()))
                .build();
        userRepository.save(user);
        log.info("Registered new bidder: {}", username);
        return new AuthResponse(jwtService.issue(username), username);
    }

    public AuthResponse login(AuthRequest req) {
        String username = req.username().trim();
        AppUser user = userRepository.findByUsername(username)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid username or password"));
        if (!passwordEncoder.matches(req.password(), user.getPasswordHash())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid username or password");
        }
        log.info("Bidder logged in: {}", username);
        return new AuthResponse(jwtService.issue(username), username);
    }
}
