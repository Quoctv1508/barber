package com.example.barber.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;
import java.time.Instant;

import javax.crypto.SecretKey;

import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwtException;

import com.example.barber.entity.Role;
import com.example.barber.entity.User;

class JwtServiceTest {

    static final String SECRET = "MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY="; // 32 byte
    static final String OTHER_SECRET = "ZmVkY2JhOTg3NjU0MzIxMGZlZGNiYTk4NzY1NDMyMTA=";

    private final JwtConfig config = new JwtConfig();
    private final SecretKey key = config.jwtSecretKey(SECRET);
    private final JwtDecoder accessDecoder = config.jwtDecoder(key);
    private final JwtService jwtService = new JwtService(config.jwtEncoder(key), key, 900_000, 604_800_000);

    private final User user = User.builder().id(7L).fullName("A").phone("0912345678")
            .passwordHash("h").role(Role.BARBER).build();

    @Test
    void accessToken_containsSubjectRoleAndType_andExpiresIn15Minutes() {
        JwtService.IssuedToken token = jwtService.createAccessToken(user);

        Jwt jwt = accessDecoder.decode(token.value());
        assertThat(jwt.getSubject()).isEqualTo("7");
        assertThat(jwt.getClaimAsString("role")).isEqualTo("BARBER");
        assertThat(jwt.getClaimAsString("type")).isEqualTo("access");
        assertThat(Duration.between(Instant.now(), token.expiresAt()))
                .isBetween(Duration.ofMinutes(14), Duration.ofMinutes(15));
    }

    @Test
    void refreshToken_parsesToUserId() {
        String refresh = jwtService.createRefreshToken(user).value();
        assertThat(jwtService.parseRefreshToken(refresh)).isEqualTo(7L);
    }

    @Test
    void refreshToken_cannotBeUsedAsAccessToken() {
        String refresh = jwtService.createRefreshToken(user).value();
        assertThatThrownBy(() -> accessDecoder.decode(refresh)).isInstanceOf(JwtException.class);
    }

    @Test
    void accessToken_cannotBeUsedAsRefreshToken() {
        String access = jwtService.createAccessToken(user).value();
        assertThatThrownBy(() -> jwtService.parseRefreshToken(access))
                .isInstanceOf(BadCredentialsException.class);
    }

    @Test
    void expiredRefreshToken_isRejected() {
        // Tự ký refresh token đã hết hạn 2 phút trước (quá clock skew mặc định 60s)
        Instant iat = Instant.now().minus(Duration.ofHours(1));
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .subject("7").issuedAt(iat).expiresAt(Instant.now().minus(Duration.ofMinutes(2)))
                .claim("type", "refresh").build();
        String refresh = config.jwtEncoder(key).encode(JwtEncoderParameters.from(
                JwsHeader.with(MacAlgorithm.HS256).build(), claims)).getTokenValue();
        assertThatThrownBy(() -> jwtService.parseRefreshToken(refresh))
                .isInstanceOf(BadCredentialsException.class);
    }

    @Test
    void tokenSignedWithOtherKey_isRejected() {
        SecretKey otherKey = config.jwtSecretKey(OTHER_SECRET);
        JwtService other = new JwtService(config.jwtEncoder(otherKey), otherKey, 900_000, 604_800_000);

        assertThatThrownBy(() -> accessDecoder.decode(other.createAccessToken(user).value()))
                .isInstanceOf(JwtException.class);
        assertThatThrownBy(() -> jwtService.parseRefreshToken(other.createRefreshToken(user).value()))
                .isInstanceOf(BadCredentialsException.class);
    }

    @Test
    void garbageToken_isRejected() {
        assertThatThrownBy(() -> jwtService.parseRefreshToken("not-a-jwt"))
                .isInstanceOf(BadCredentialsException.class);
    }

    @Test
    void shortOrInvalidSecret_failsFast() {
        assertThatThrownBy(() -> config.jwtSecretKey("c2hvcnQ=")) // "short"
                .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> config.jwtSecretKey("%%%not base64%%%"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("base64");
    }
}
