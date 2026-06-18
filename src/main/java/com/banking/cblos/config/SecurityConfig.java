package com.banking.cblos.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            .csrf(csrf -> csrf.disable()) // enable later if you add forms beyond login
            .authorizeHttpRequests(auth -> auth
                .requestMatchers(
                    "/login", "/css/**", "/js/**", "/images/**"   // allow static + login
                ).permitAll()

                // Dashboard/pages
                .requestMatchers("/", "/dashboard").authenticated()
                .requestMatchers("/loans", "/documents").hasAnyRole("USER", "MANAGER", "DIRECTOR", "ADMIN")
                .requestMatchers("/evaluate", "/approve", "/disburse", "/reports").hasAnyRole("MANAGER", "DIRECTOR", "ADMIN")

                // Loan APIs
                .requestMatchers(HttpMethod.POST, "/api/loans/submit").hasRole("USER")
                .requestMatchers("/api/loans/**").hasAnyRole("USER", "MANAGER", "DIRECTOR", "ADMIN")

                // Document APIs
                .requestMatchers(HttpMethod.POST, "/api/documents/upload").hasRole("USER")
                .requestMatchers(HttpMethod.POST, "/api/documents/link").hasRole("USER")
                .requestMatchers(HttpMethod.POST, "/api/documents/review/**").hasAnyRole("MANAGER", "DIRECTOR", "ADMIN")
                .requestMatchers(HttpMethod.POST, "/api/documents/validate/**").hasAnyRole("MANAGER", "DIRECTOR", "ADMIN")
                .requestMatchers("/api/documents/**").hasAnyRole("USER", "MANAGER", "DIRECTOR", "ADMIN")

                // Operational APIs (manager/director/admin)
                .requestMatchers("/api/credit-evaluations/**", "/api/approvals/**", "/api/disbursements/**", "/api/reports/**")
                .hasAnyRole("MANAGER", "DIRECTOR", "ADMIN")

                .anyRequest().authenticated()
            )
            .formLogin(form -> form
                .loginPage("/login")                 // custom login page
                .loginProcessingUrl("/login")        // POST endpoint to submit form
                .defaultSuccessUrl("/dashboard", true) // where to go after success
                .failureUrl("/login?error=true")
                .permitAll()
            )
            .logout(logout -> logout
                .logoutUrl("/logout")
                .logoutSuccessUrl("/login?logout=true")
                .invalidateHttpSession(true)
                .deleteCookies("JSESSIONID")
                .permitAll()
            );
        return http.build();
    }

    // Simple in-memory users for now. Replace with DB later if needed.
    @Bean
    UserDetailsService users(PasswordEncoder encoder) {
        UserDetails user = User.withUsername("user")
            .password(encoder.encode("password"))
            .roles("USER")
            .build();

        UserDetails manager = User.withUsername("manager")
            .password(encoder.encode("manager123"))
            .roles("MANAGER")
            .build();

        UserDetails director = User.withUsername("director")
            .password(encoder.encode("director123"))
            .roles("DIRECTOR")
            .build();

        UserDetails admin = User.withUsername("admin")
            .password(encoder.encode("admin123"))
            .roles("ADMIN")
            .build();

        return new InMemoryUserDetailsManager(user, manager, director, admin);
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}