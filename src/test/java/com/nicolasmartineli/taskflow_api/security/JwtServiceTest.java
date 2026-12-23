package com.nicolasmartineli.taskflow_api.security;

import com.nicolasmartineli.taskflow_api.JwtService;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class JwtServiceTest {

    private static final String SECRET = "segredo-usado-somente-nos-testes-com-mais-de-32-caracteres";
    private static final long EXPIRATION_MINUTES = 60L;

    private NimbusJwtDecoder nimbusJwtDecoder;
    private JwtService jwtService;

    @BeforeEach
    void setUp() {
        SecretKey secretKey = new SecretKeySpec(SECRET.getBytes(StandardCharsets.UTF_8), "HmacSHA256");

        NimbusJwtEncoder nimbusJwtEncoder = new NimbusJwtEncoder(new ImmutableSecret<>(secretKey));
        this.nimbusJwtDecoder = NimbusJwtDecoder.withSecretKey(secretKey).build();

        this.jwtService = new JwtService(nimbusJwtEncoder, EXPIRATION_MINUTES);
    }

    @Test
    void deveGerarTokenComClaimsCorretas() {
        UserDetails userDetails = User.withUsername("usuario@gmail.com")
                .password("admin")
                .roles("USER")
                .build();

        Jwt generatedJwt = jwtService.generateToken(userDetails);
        Jwt decodedJwt = nimbusJwtDecoder.decode(generatedJwt.getTokenValue());

        assertEquals("usuario@gmail.com", decodedJwt.getSubject());
        assertEquals("taskflow-api", decodedJwt.getClaimAsString("iss"));
        assertEquals(List.of("ROLE_USER"), decodedJwt.getClaimAsStringList("roles"));

        Duration duracao = Duration.between(decodedJwt.getIssuedAt(), decodedJwt.getExpiresAt());
        assertEquals(EXPIRATION_MINUTES, duracao.toMinutes());
    }
}


