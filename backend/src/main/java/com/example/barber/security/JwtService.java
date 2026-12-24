package com.example.barber.security;

import java.time.Duration;
import java.time.Instant;

import javax.crypto.SecretKey;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.stereotype.Service;

import com.example.barber.entity.User;

@Service
public class JwtService {

    public record IssuedToken(String value, Instant expiresAt) {}

    private final JwtEncoder encoder;
    private final JwtDecoder refreshDecoder;
    private final Duration accessTtl;
    private final Duration refreshTtl;

    public JwtService(JwtEncoder encoder, SecretKey jwtSecretKey,
            @Value("${app.jwt.access-exp-ms}") long accessExpMs,
            @Value("${app.jwt.refresh-exp-ms}") long refreshExpMs) {
        this.encoder = encoder;
        this.refreshDecoder = JwtConfig.decoderFor(jwtSecretKey, JwtConfig.TYPE_REFRESH);
        this.accessTtl = Duration.ofMillis(accessExpMs);
        this.refreshTtl = Duration.ofMillis(refreshExpMs);
    }

    public Duration getRefreshTtl() {
        return refreshTtl;
    }

    // subject = user id; role dùng để phân quyền (ROLE_xxx)
    public IssuedToken createAccessToken(User user) {
        return issue(user, JwtConfig.TYPE_ACCESS, accessTtl);
    }

    // Refresh token chỉ cần user id, không mang role (role lấy lại từ DB khi refresh)
    public IssuedToken createRefreshToken(User user) {
        return issue(user, JwtConfig.TYPE_REFRESH, refreshTtl);
    }

    /** Trả về user id trong refresh token; token sai, hết hạn hoặc không phải refresh -> 401. */
    public Long parseRefreshToken(String token) {
        try {
            Jwt jwt = refreshDecoder.decode(token);
            return Long.valueOf(jwt.getSubject());
        } catch (JwtException | IllegalArgumentException e) {
            throw new BadCredentialsException("Phiên đăng nhập đã hết hạn, vui lòng đăng nhập lại");
        }
    }


    private IssuedToken issue(User user, String type, Duration ttl) {
        Instant now = Instant.now();
        Instant exp = now.plus(ttl);
        JwtClaimsSet.Builder claims = JwtClaimsSet.builder()
                .subject(String.valueOf(user.getId()))
                .issuedAt(now)
                .expiresAt(exp)
                .claim(JwtConfig.CLAIM_TYPE, type);
        if (JwtConfig.TYPE_ACCESS.equals(type)) {
            claims.claim(JwtConfig.CLAIM_ROLE, user.getRole().name());
        }
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        String value = encoder.encode(JwtEncoderParameters.from(header, claims.build())).getTokenValue();
        return new IssuedToken(value, exp);
    }
}
