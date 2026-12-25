package com.permittracker.config;

import jakarta.servlet.DispatcherType;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;

/** Who can log in, and which addresses need which role. */
@Configuration
public class SecurityConfig {

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        return http
                .authorizeHttpRequests(requests -> requests
                        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                        // The web page itself is public. The data it asks for is not.
                        .requestMatchers("/", "/index.html", "/favicon.svg", "/css/**", "/js/**", "/fonts/**")
                                .permitAll()
                        .requestMatchers("/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/applications", "/applications/waiting").hasRole("STAFF")
                        .requestMatchers("/reports/**").hasRole("STAFF")
                        .anyRequest().authenticated())
                .httpBasic(Customizer.withDefaults())
                // The login is sent with every request, so there is no session to keep.
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                // Safe to turn off: the login is a header our page adds, never a cookie the browser sends by itself.
                .csrf(csrf -> csrf.disable())
                .build();
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return PasswordEncoderFactories.createDelegatingPasswordEncoder();
    }

    /** Made-up people for trying the API. A real system would keep users in a database. */
    @Bean
    UserDetailsService users(PasswordEncoder encoder, @Value("${app.demo-password}") String password) {
        String encoded = encoder.encode(password);
        return new InMemoryUserDetailsManager(
                User.withUsername("ana@example.com").password(encoded).roles("APPLICANT").build(),
                User.withUsername("ben@example.com").password(encoded).roles("APPLICANT").build(),
                User.withUsername("clerk@example.com").password(encoded).roles("STAFF").build());
    }
}
