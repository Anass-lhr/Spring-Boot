package com.teamManagementSystem.tms.config;

import jakarta.servlet.Filter;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@EnableWebSecurity
@RequiredArgsConstructor
public class SecurityConfiguration {

    private final JwtAuthenticationFilter JwtAuthFilter;
    private final AuthenticationProvider authenticationProvider;

    @Bean
    public SecurityFilterChain enseignantSecurityFilterChain(HttpSecurity http) throws Exception {
        http.csrf(csrf -> csrf.disable())
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/auth/authenticate").permitAll()
                        // Change these lines - "ROLE_" prefix is added automatically
                        .requestMatchers(HttpMethod.GET, "/auth/register").hasAuthority("ROLE_admin")
                        .requestMatchers("/auth/logout","/2").authenticated()
                        .requestMatchers("/users/**","/").hasAnyAuthority("ROLE_admin", "ROLE_director", "ROLE_manager")
                        .requestMatchers(HttpMethod.POST, "/auth/register").hasAuthority("ROLE_admin")
                        .requestMatchers( "/error", "/css/**", "/js/**").permitAll()
                        .requestMatchers("/teams/**","/tasks/**","/chat/**").authenticated()
                        .requestMatchers("/signals/dashboard", "/signals/list", "/signals/{id}/resolve",
                                "/signals/{id}/details", "/signals/photos/**")
                        .hasAnyAuthority("ROLE_admin", "ROLE_director", "ROLE_manager")
                        .requestMatchers("/signals/send").hasAnyAuthority("ROLE_supervisor", "ROLE_staff")
                        .anyRequest().authenticated()
                )
                .sessionManagement(session -> session
                        .sessionCreationPolicy(SessionCreationPolicy.STATELESS)
                )
                .authenticationProvider(authenticationProvider)
                .addFilterBefore(JwtAuthFilter, UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }
}