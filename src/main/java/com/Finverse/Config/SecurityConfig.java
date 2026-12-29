package com.Finverse.Config;

import com.Finverse.Auth.Service.JwtAuthenticationFilter;
import com.Finverse.Auth.Service.JwtService;
import com.Finverse.User.Repository.UserRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http, JwtService jwtService,
                                                   UserRepository userRepository){


        JwtAuthenticationFilter jwtAuthenticationFilter = new JwtAuthenticationFilter(jwtService, userRepository);

        http

                .csrf(csrf -> csrf.disable())

                .authorizeHttpRequests(auth -> auth

                        .requestMatchers("/actuator/**").permitAll()
                        .requestMatchers("/api/v1/auth/**").permitAll()

                        .requestMatchers("/api/v1/admin/**").hasRole("ADMIN")

                        .requestMatchers("/api/v1/merchants/me").hasRole("MERCHANT")

                        .requestMatchers(HttpMethod.GET,
                                "/api/v1/merchants",
                                "/api/v1/merchants/*")
                        .hasAnyRole("CUSTOMER", "MERCHANT")


                        .requestMatchers("/api/v1/payments/**", "/api/v1/wallet/**")
                        .hasAnyRole("CUSTOMER", "MERCHANT")


                        .requestMatchers("/api/v1/refunds/**").hasRole("MERCHANT")


                        .requestMatchers("/api/reconciliation/**").hasRole("ADMIN")



                        .anyRequest().authenticated()
                )
                .sessionManagement(session -> session
                        .sessionCreationPolicy(SessionCreationPolicy.STATELESS)
                )

                .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

}
