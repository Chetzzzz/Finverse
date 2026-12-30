package com.Finverse.Config;

import com.Finverse.Auth.Service.JwtAuthenticationFilter;
import com.Finverse.Auth.Service.JwtService;
import com.Finverse.RateLimit.RateLimitFilter;
import com.Finverse.User.Repository.UserRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import com.Finverse.RateLimit.RateLimitService;

@Configuration
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http, JwtService jwtService,
                                                   UserRepository userRepository, RateLimitService rateLimitService){


        JwtAuthenticationFilter jwtAuthenticationFilter = new JwtAuthenticationFilter(jwtService, userRepository);

        RateLimitFilter rateLimitFilter = new RateLimitFilter(rateLimitService);

        http

                .csrf(csrf -> csrf.disable())

                .authorizeHttpRequests(auth -> auth

                        .requestMatchers(
                                "/swagger-ui/**",
                                "/swagger-ui.html",
                                "/v3/api-docs/**"
                        ).permitAll()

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

                        .requestMatchers("/api/v1/settlements/**").hasRole("ADMIN")



                        .anyRequest().authenticated()
                )
                .sessionManagement(session -> session
                        .sessionCreationPolicy(SessionCreationPolicy.STATELESS)
                )

                .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class)
                .addFilterAfter(rateLimitFilter, JwtAuthenticationFilter.class);


        return http.build();
    }

}
