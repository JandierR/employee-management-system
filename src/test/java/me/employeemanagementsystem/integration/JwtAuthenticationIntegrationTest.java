package me.employeemanagementsystem.integration;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import me.employeemanagementsystem.dto.AuthResponse;
import me.employeemanagementsystem.dto.RegisterRequest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.ObjectMapper;

import javax.crypto.SecretKey;
import java.util.Date;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestPropertySource(properties = "app.cors.allowed-origins=http://localhost:5173")
class JwtAuthenticationIntegrationTest {

    @Autowired
    private MockMvcTester mockMvcTester;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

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
    void protectedEndpointRejectsMalformedToken() {
        assertThat(mockMvcTester.get().uri("/api/employees")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + String.join("-", "not", "a", "jwt")))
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

    @Test
    void corsPreflightAllowsConfiguredFrontendAndAuthorizationHeader() throws Exception {
        String origin = "http://localhost:5173";
        MvcResult result = mockMvc.perform(options("/api/employees")
                        .header(HttpHeaders.ORIGIN, origin)
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "GET")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_HEADERS, "Authorization"))
                .andExpect(status().isOk())
                .andReturn();

        assertThat(result.getResponse().getHeader(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN))
                .isEqualTo(origin);
        assertThat(result.getResponse().getHeader(HttpHeaders.ACCESS_CONTROL_ALLOW_METHODS))
                .contains("GET");
        assertThat(result.getResponse().getHeader(HttpHeaders.ACCESS_CONTROL_ALLOW_HEADERS))
                .containsIgnoringCase("authorization");
    }

    @Test
    void userTokenCannotAccessAdminEndpoint() {
        RegisterRequest request = new RegisterRequest("cors-test-" + UUID.randomUUID(), "test-password");
        AtomicReference<AuthResponse> authResponse = new AtomicReference<>();
        assertThat(mockMvcTester.post().uri("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .hasStatusOk()
                .bodyJson()
                .convertTo(AuthResponse.class)
                .satisfies(authResponse::set);

        assertThat(mockMvcTester.get().uri("/api/admin/probe")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + authResponse.get().token()))
                .hasStatus(HttpStatus.FORBIDDEN);
    }
}
