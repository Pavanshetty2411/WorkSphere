package com.example.WorkSphere;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.context.SecurityContextPersistenceFilter;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            .addFilterAfter(new AuthenticationLoggingFilter(), SecurityContextPersistenceFilter.class)
            .csrf(csrf -> csrf.disable())
            .authorizeHttpRequests(authorize -> authorize
                .requestMatchers("/", "/error", "/login**", "/oauth2/**").permitAll()
                .anyRequest().authenticated()
            )
            // CORRECTED: Ensures redirect goes to the frontend application
            .oauth2Login(oauth2 -> {
                oauth2.defaultSuccessUrl("http://localhost:3000", true);
            });

        return http.build();
    }

    static class AuthenticationLoggingFilter extends OncePerRequestFilter {
        @Override
        protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
                throws ServletException, IOException {
            var authentication = SecurityContextHolder.getContext().getAuthentication();
            if (authentication != null && authentication.isAuthenticated()) {
                System.out.println("✅ Request to " + request.getRequestURI() + " is AUTHENTICATED as: " + authentication.getName());
            } else {
                System.out.println("❌ Request to " + request.getRequestURI() + " is NOT AUTHENTICATED.");
            }
            filterChain.doFilter(request, response);
        }
    }
}