package com.eventsphere.auth;

import com.eventsphere.auth.security.LoginAttemptLimiter;
import com.eventsphere.common.security.JwtTokenService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class AuthOrgApplication {

    public static void main(String[] args) {
        SpringApplication.run(AuthOrgApplication.class, args);
    }

    @Bean
    public LoginAttemptLimiter loginAttemptLimiter() {
        return new LoginAttemptLimiter(java.time.Clock.systemUTC());
    }

    @Bean
    public JwtTokenService jwtTokenService(
            @Value("${jwt.secret}") String secret,
            @Value("${jwt.expiration-ms:86400000}") long expirationMs
    ) {
        return new JwtTokenService(secret, expirationMs);
    }
}
