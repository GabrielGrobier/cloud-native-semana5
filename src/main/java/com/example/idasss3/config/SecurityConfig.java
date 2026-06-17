package com.example.idasss3.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Configures HTTP security for the application. All endpoints require JWT-based
 * authentication, except for a basic health check. The JWT is validated
 * automatically using the issuer-uri property defined in application.properties.
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            // Disable CSRF for simplicity; API Gateway or other layers should
            // provide CSRF protection for browser-based clients.
            .csrf(csrf -> csrf.disable())
            // Authorize HTTP requests
            .authorizeHttpRequests(auth -> auth
                // Allow unauthenticated access to health endpoint
                .requestMatchers(HttpMethod.GET, "/actuator/health").permitAll()
                // All other endpoints require authentication
                .anyRequest().authenticated())
            // Configure the application as an OAuth2 resource server using JWT
            .oauth2ResourceServer(oauth2 -> oauth2.jwt());
        return http.build();
    }
}