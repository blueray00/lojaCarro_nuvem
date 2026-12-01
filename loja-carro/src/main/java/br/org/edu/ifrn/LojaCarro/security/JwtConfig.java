package br.org.edu.ifrn.LojaCarro.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.util.Base64;

@Configuration
public class JwtConfig {

    @Bean
    public JwtDecoder jwtDecoder(
            @Value("${app.jwt.secret}") String segredo,
            @Value("${app.jwt.issuer}") String emissor) {

        byte[] chave = Base64.getDecoder().decode(segredo);

        if (chave.length < 32) {
            throw new IllegalStateException(
                    "A chave JWT deve possuir pelo menos 32 bytes."
            );
        }

        SecretKey secretKey = new SecretKeySpec(
                chave,
                "HmacSHA256"
        );

        NimbusJwtDecoder decoder = NimbusJwtDecoder
                .withSecretKey(secretKey)
                .macAlgorithm(MacAlgorithm.HS256)
                .build();

        decoder.setJwtValidator(
                JwtValidators.createDefaultWithIssuer(emissor)
        );

        return decoder;
    }
}