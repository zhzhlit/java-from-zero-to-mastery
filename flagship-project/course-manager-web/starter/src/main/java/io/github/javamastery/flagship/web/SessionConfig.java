package io.github.javamastery.flagship.web;

import jakarta.servlet.DispatcherType;
import java.security.Principal;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@Configuration
class SessionConfig {
    private final boolean enabled;

    SessionConfig(@Value("${course.login.enabled:false}") boolean enabled) {
        this.enabled = enabled;
    }

    @Bean
    InMemoryUserDetailsManager users(@Value("${course.alice.password:}") String alice,
                             @Value("${course.bob.password:}") String bob) {
        if (!enabled) return new InMemoryUserDetailsManager();
        if (alice.isBlank() || bob.isBlank() || alice.equals(bob)) {
            throw new IllegalArgumentException("Set two distinct nonblank learner passwords");
        }
        var encoder = PasswordEncoderFactories.createDelegatingPasswordEncoder();
        return new InMemoryUserDetailsManager(
                User.withUsername("alice").password(encoder.encode(alice)).roles("LEARNER").build(),
                User.withUsername("bob").password(encoder.encode(bob)).roles("LEARNER").build());
    }

    @Bean
    SecurityFilterChain security(HttpSecurity http, @Value("${course.cors.ui-port:0}") int uiPort) throws Exception {
        if (uiPort != 0) {
            http.cors(cors -> cors.configurationSource(CourseCors.forPort(uiPort)));
        }
        if (!enabled) {
            return http.authorizeHttpRequests(auth -> auth.anyRequest().permitAll())
                    .csrf(csrf -> csrf.ignoringRequestMatchers("/api/courses/*/lessons/*/progress"))
                    .build();
        }
        return http.authorizeHttpRequests(auth -> auth
                        // Preserve the original failure status without exposing direct requests to /error.
                        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                        .requestMatchers("/api/session", "/api/courses", "/api/courses/*",
                                "/api/courses/catalog/pages", "/api/courses/catalog/answers").permitAll()
                        .anyRequest().authenticated())
                .requestCache(cache -> cache.disable())
                .exceptionHandling(errors -> errors.authenticationEntryPoint((req, res, ex) -> res.setStatus(401)))
                .formLogin(form -> form.loginProcessingUrl("/api/login")
                        .successHandler((req, res, user) -> res.setStatus(204))
                        .failureHandler((req, res, ex) -> res.setStatus(401)))
                .logout(logout -> logout.logoutUrl("/api/logout")
                        .logoutSuccessHandler((req, res, user) -> res.setStatus(204)))
                .build();
    }
}

@RestController
class SessionController {
    record Session(boolean enabled, String username, String csrf) {}

    @GetMapping("/api/session")
    Session session(Principal principal, CsrfToken csrf,
                    @Value("${course.login.enabled:false}") boolean enabled) {
        return new Session(enabled, principal == null ? null : principal.getName(), csrf.getToken());
    }
}
