package com.example.GinumApps.config;

import com.example.GinumApps.filter.JwtAuthenticationFilter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

/**
 * Security Configuration for Resource Server.
 * This service acts as a backend microservice behind an API Gateway.
 * Authentication is handled by the Identity Service, and this service validates JWT tokens.
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthenticationFilter;

    public SecurityConfig(JwtAuthenticationFilter jwtAuthenticationFilter) {
        this.jwtAuthenticationFilter = jwtAuthenticationFilter;
    }

    @Bean
    @Order(1)
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                // Disable CORS - Gateway handles CORS to prevent duplicate headers
                .cors(cors -> cors.disable())
                
                // Disable CSRF (stateless API with JWT)
                .csrf(csrf -> csrf.disable())

                // Set session management to STATELESS (no server-side sessions)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))

                // Configure authorization rules
                .authorizeHttpRequests(auth -> auth
                        // Allow OPTIONS requests (CORS preflight)
                        .requestMatchers(org.springframework.http.HttpMethod.OPTIONS, "/**").permitAll()
                        
                        // Public endpoints (no authentication required)
                        .requestMatchers(
                                "/actuator/**",           // Health checks for Eureka
                                "/v3/api-docs/**",        // API documentation
                                "/swagger-ui/**",         // Swagger UI
                                "/swagger-ui.html",
                                "/api/countries",         // Public reference data
                                "/api/currencies",
                                "/api/superadmin/companies/sync/**",  // Internal service-to-service sync (base + by ID)
                                "/error"
                        ).permitAll()
                        
                        // Super Admin endpoints
                        .requestMatchers("/api/superadmin/**").hasRole("SUPER_ADMIN")
                        .requestMatchers("/api/companies").hasRole("SUPER_ADMIN")
                        
                        // Company/Organization endpoints
                        .requestMatchers(
                                "/api/companies/**",
                                "/api/{companyId}/departments/**",
                                "/api/{companyId}/designations/**",
                                "/api/employees/{companyId}",
                                "/api/users/**",
                                "/api/companies/{companyId}/accounts/**",
                                "/api/companies/{companyId}/bank-accounts/**",
                                "/api/companies/{companyId}/money-transactions/**",
                                "/api/companies/{companyId}/journal-entries/**",
                                "/api/companies/{companyId}/reports/**",
                                "/api/companies/{companyId}/payroll/**",
                                "/api/companies/{companyId}/inventory/**",
                                "/api/suppliers",
                                "/api/customers",
                                "/api/customers/**"
                        ).hasAnyRole("COMPANY", "SUPER_ADMIN", "ORG_ADMIN", "MANAGER")
                        
                        // Employee endpoints
                        .requestMatchers(
                                "/api/employees/**",
                                "/api/suppliers/**",
                                "/api/companies/{companyId}/items/**",
                                "/api/{companyId}/purchase-orders/**"
                        ).hasAnyRole("EMPLOYEE", "COMPANY", "SUPER_ADMIN", "ORG_ADMIN")
                        
                        // All other requests require authentication
                        .anyRequest().authenticated()
                )

                // Add JWT authentication filter before UsernamePasswordAuthenticationFilter
                .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }

    @Bean
    public CorsConfiguration corsConfiguration() {
        CorsConfiguration config = new CorsConfiguration();
        config.addAllowedOriginPattern("*");
        config.addAllowedMethod("*");
        config.addAllowedHeader("*");
        config.setAllowCredentials(true);
        return config;
    }

    @Bean
    public UrlBasedCorsConfigurationSource corsConfigurationSource() {
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", corsConfiguration());
        return source;
    }
}
