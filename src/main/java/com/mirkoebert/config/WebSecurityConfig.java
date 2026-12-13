package com.mirkoebert.config;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter;

@Configuration
@RequiredArgsConstructor
public class WebSecurityConfig {
        private final LocaleOAuth2SuccessHandler localeOAuth2SuccessHandler;

        @Bean
        public SecurityFilterChain securityFilterChain(HttpSecurity http) {
                http
                        //                        .headers(h -> h
                        //                                .contentSecurityPolicy(c -> c.policyDirectives(
                        //                                                "default-src 'self'; frame-ancestors 'none'; base-uri 'self'; form-action 'self'"
                        //                                ))
                        //                                .referrerPolicy(r -> r.policy(
                        //                                                ReferrerPolicyHeaderWriter.ReferrerPolicy.STRICT_ORIGIN_WHEN_CROSS_ORIGIN
                        //                                ))
                        //                                .permissionsPolicyHeader(p -> p.policy("geolocation=(), camera=(), microphone=()")))
                        .authorizeHttpRequests(authorize -> authorize
                                .requestMatchers("/", "/login**", "/error", "/about")
                                .permitAll()
                                .requestMatchers("/images/**", "/css/**", "/js/**", "/favicon.ico", "/favicon-*.png")
                                .permitAll()
                                .anyRequest()
                                .authenticated())
                        .oauth2Login(oauth2 -> oauth2
                                .loginPage("/login")
                                .successHandler(localeOAuth2SuccessHandler)
                                .failureUrl("/login?error=true"))
                        .logout(logout -> logout.logoutSuccessUrl("/login?logout=true").permitAll());
                return http.build();
        }
}
