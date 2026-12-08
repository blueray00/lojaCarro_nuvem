package br.org.edu.ifrn.LojaCarro.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import org.springframework.http.HttpMethod;

import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;

import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;

import org.springframework.security.web.SecurityFilterChain;

import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import java.util.Arrays;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Value("${app.cors.allowed-origins:http://localhost:4200}")
    private String allowedOrigins;

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http
    ) throws Exception {

        http

                .csrf(csrf -> csrf.disable())

                .cors(cors -> cors.configurationSource(
                        corsConfigurationSource()
                ))

                .sessionManagement(session ->
                        session.sessionCreationPolicy(
                                SessionCreationPolicy.STATELESS
                        )
                )

                .formLogin(form -> form.disable())

                .httpBasic(basic -> basic.disable())

                .authorizeHttpRequests(auth -> auth

                        // CORS

                        .requestMatchers(
                                HttpMethod.OPTIONS,
                                "/**"
                        ).permitAll()

                        // DISPONIBILIDADE PUBLICA

                        .requestMatchers(
                                HttpMethod.GET,
                                "/agendamentos/disponibilidade"
                        ).permitAll()

                        // AGENDAMENTOS DO CLIENTE

                        .requestMatchers(
                                HttpMethod.POST,
                                "/agendamentos"
                        ).hasRole("CLIENTE")

                        .requestMatchers(
                                HttpMethod.GET,
                                "/agendamentos/meus"
                        ).hasRole("CLIENTE")

                        // CANCELAMENTO

                        .requestMatchers(
                                HttpMethod.PUT,
                                "/agendamentos/*/cancelar"
                        ).hasAnyRole("CLIENTE", "ADMIN")

                        // ADMINISTRACAO DE AGENDAMENTOS

                        .requestMatchers(
                                HttpMethod.GET,
                                "/agendamentos/admin"
                        ).hasRole("ADMIN")

                        .requestMatchers(
                                HttpMethod.PUT,
                                "/agendamentos/*/realizar"
                        ).hasRole("ADMIN")

                        // ADMINISTRACAO EXISTENTE

                        .requestMatchers(
                                "/adm",
                                "/adm/**"
                        ).hasRole("ADMIN")

                        // CATALOGO PUBLICO

                        .requestMatchers(
                                HttpMethod.GET,
                                "/carro",
                                "/carro/**"
                        ).permitAll()

                        // GERENCIAMENTO DE VEICULOS

                        .requestMatchers(
                                "/carro",
                                "/carro/**"
                        ).hasRole("ADMIN")

                        // DEMAIS ENDPOINTS

                        .requestMatchers(
                                "/vendas", "/vendas/**",
                                "/caixas", "/caixas/**",
                                "/comissoes", "/comissoes/**"
                        ).hasRole("ADMIN")

                        .anyRequest().denyAll()
                )

                .oauth2ResourceServer(oauth2 ->
                        oauth2.jwt(jwt ->
                                jwt.jwtAuthenticationConverter(
                                        jwtAuthenticationConverter()
                                )
                        )
                );

        return http.build();
    }

    @Bean
    public JwtAuthenticationConverter jwtAuthenticationConverter() {

        JwtGrantedAuthoritiesConverter authorities =
                new JwtGrantedAuthoritiesConverter();

        authorities.setAuthoritiesClaimName("perfil");
        authorities.setAuthorityPrefix("ROLE_");

        JwtAuthenticationConverter converter =
                new JwtAuthenticationConverter();

        converter.setJwtGrantedAuthoritiesConverter(authorities);

        return converter;
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {

        CorsConfiguration configuration =
                new CorsConfiguration();

        configuration.setAllowedOrigins(
                Arrays.stream(allowedOrigins.split(","))
                        .map(String::trim)
                        .filter(origin -> !origin.isEmpty())
                        .toList()
        );

        configuration.setAllowedMethods(
                List.of(
                        "GET",
                        "POST",
                        "PUT",
                        "DELETE",
                        "OPTIONS"
                )
        );

        configuration.setAllowedHeaders(
                List.of(
                        "Authorization",
                        "Content-Type"
                )
        );

        configuration.setAllowCredentials(false);

        UrlBasedCorsConfigurationSource source =
                new UrlBasedCorsConfigurationSource();

        source.registerCorsConfiguration(
                "/**",
                configuration
        );

        return source;
    }
}