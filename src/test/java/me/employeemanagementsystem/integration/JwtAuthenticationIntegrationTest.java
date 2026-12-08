package me.employeemanagementsystem.integration;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

import javax.crypto.SecretKey;
import java.util.Date;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class JwtAuthenticationIntegrationTest {

    @Autowired
    private MockMvcTester mockMvcTester;

    @Value("${jwt.secret}")
    private String jwtSecret;

    @Test
    void protectedEndpointRejectsRequestWithoutToken() {
        assertThat(mockMvcTester.get().uri("/api/employees"))
                .hasStatus(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void protectedEndpointRejectsTokenSignedWithDifferentKey() {
        SecretKey differentKey = Keys.hmacShaKeyFor(new byte[32]);
        String invalidToken = Jwts.builder()
                .subject("test-user")
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + 60_000))
                .signWith(differentKey)
                .compact();

        assertThat(mockMvcTester.get().uri("/api/employees")
                .header("Authorization", "Bearer " + invalidToken))
                .hasStatus(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void protectedEndpointRejectsExpiredToken() {
        SecretKey signingKey = Keys.hmacShaKeyFor(Decoders.BASE64.decode(jwtSecret));
        long now = System.currentTimeMillis();
        String expiredToken = Jwts.builder()
                .subject("test-user")
                .issuedAt(new Date(now - 10_000))
                .expiration(new Date(now - 5_000))
                .signWith(signingKey)
                .compact();

        assertThat(mockMvcTester.get().uri("/api/employees")
                .header("Authorization", "Bearer " + expiredToken))
                .hasStatus(HttpStatus.UNAUTHORIZED);
    }
}
