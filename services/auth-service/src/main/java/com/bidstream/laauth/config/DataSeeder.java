package com.bidstream.laauth.config;

import com.bidstream.laauth.model.AppUser;
import com.bidstream.laauth.repository.AppUserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class DataSeeder implements ApplicationRunner {

    private final AppUserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    // Demo bidders that own the seeded auctions. Password: demo1234
    private static final String[] DEMO_USERS = {"nike_media", "espn_ads"};
    private static final String DEMO_PASSWORD = "demo1234";

    @Override
    public void run(ApplicationArguments args) {
        for (String username : DEMO_USERS) {
            if (userRepository.existsByUsername(username)) continue;
            userRepository.save(AppUser.builder()
                    .username(username)
                    .passwordHash(passwordEncoder.encode(DEMO_PASSWORD))
                    .build());
            log.info("Seeded demo user: {}", username);
        }
    }
}
