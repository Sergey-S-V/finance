package com.homework.finance.auth.service;

import com.homework.finance.auth.entity.RefreshToken;
import com.homework.finance.auth.repository.RefreshTokenRepository;
import com.homework.finance.common.error.CommonException;
import com.homework.finance.config.JwtProperties;
import jakarta.transaction.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.UUID;

@Service
public class RefreshTokenService {

    private final SecureRandom random = new SecureRandom();
    private final RefreshTokenRepository tokens;
    private final JwtProperties properties;

    public RefreshTokenService(RefreshTokenRepository tokens, JwtProperties properties) {
        this.tokens = tokens;
        this.properties = properties;
    }

    @Transactional
    public String issue(UUID userId) {
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        Instant expiresAt = Instant.now().plus(properties.refreshTtl());
        tokens.save(new RefreshToken(userId, hash(token), expiresAt));
        return token;
    }

    @Transactional
    public UUID consume(String token) {
        RefreshToken refreshToken = findToken(token);
        if (refreshToken.getRevokedAt() != null || !refreshToken.getExpiresAt().isAfter(Instant.now())) {
            throw new CommonException(HttpStatus.UNAUTHORIZED);
        }
        refreshToken.setRevokedAt(Instant.now());
        return refreshToken.getUserId();
    }

    private RefreshToken findToken(String token) {
        return tokens.findByTokenHash(hash(token))
                .orElseThrow(() -> new CommonException(HttpStatus.UNAUTHORIZED));
    }

    private String hash(String token) {
        try {
            MessageDigest sha256 = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(sha256.digest(token.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    @Transactional
    public void revoke(String token) {
        RefreshToken refreshToken = findToken(token);
        refreshToken.setRevokedAt(Instant.now());
    }
}
