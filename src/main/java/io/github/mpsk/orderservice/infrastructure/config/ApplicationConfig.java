package io.github.mpsk.orderservice.infrastructure.config;

import io.github.mpsk.orderservice.application.model.config.OutboxPublisherSettings;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;

import java.time.Clock;

@Configuration
public class ApplicationConfig {
    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }

    @Bean
    public OutboxPublisherSettings outboxPublisherSettings(
            @Value("${order.outbox.publisher.batch-size:50}") int batchSize,
            @Value("${order.outbox.publisher.lease-seconds:30}") int leaseSeconds,
            @Value("${order.outbox.publisher.max-retries:5}") int maxRetries,
            @Value("${order.outbox.publisher.base-backoff-seconds:2}") int baseBackoffSeconds,
            @Value("${order.outbox.publisher.owner-id:order-service-local}") String ownerId) {
        return new OutboxPublisherSettings(
                batchSize, leaseSeconds, maxRetries, baseBackoffSeconds, ownerId);
    }

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http) throws Exception {

        http
                .csrf(AbstractHttpConfigurer::disable)

                .sessionManagement(session -> session
                        .sessionCreationPolicy(SessionCreationPolicy.STATELESS)
                )

                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(
                                "/public/**",
                                "/actuator/health"
                        ).permitAll()
                        .anyRequest().authenticated()
                )

                .oauth2ResourceServer(oauth2 ->
                        oauth2.jwt(Customizer.withDefaults())
                );

        return http.build();
    }
}
