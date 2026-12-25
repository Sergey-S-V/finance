package com.homework.finance.security;

import com.homework.finance.config.JwtProperties;
import com.homework.finance.user.dto.UserDetailsDto;
import com.homework.finance.user.entity.Role;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtParser;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.time.Instant;
import java.util.Date;
import java.util.UUID;

@Service
public class JwtService {

    private final JwtProperties properties;
    private final SecretKey key;
    private final JwtParser parser;

    public JwtService(JwtProperties properties) {
        this.properties = properties;
        key = Keys.hmacShaKeyFor(Decoders.BASE64.decode(properties.secretBase64()));
        parser = Jwts.parser().verifyWith(key).requireIssuer(properties.issuer()).build();
    }

    public String generateToken(String email, UUID id, Role role) {
        Instant now = Instant.now();
        return Jwts.builder()
                .issuer(properties.issuer())
                .subject(email)
                .claim("uid", id.toString())
                .claim("role", role.name())
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plus(properties.accessTtl())))
                .signWith(key)
                .compact();
    }

    public Instant getExpiration(String token) {
        return parseToken(token).getExpiration().toInstant();
    }

    boolean matchesUser(Claims claims, UserDetails userDetails) {
        Date expiration = claims.getExpiration();
        if (expiration == null || !expiration.after(new Date())) {
            return false;
        }
        return userDetails instanceof UserDetailsDto user
                && user.id().toString().equals(claims.get("uid", String.class))
                && user.role().name().equals(claims.get("role", String.class))
                && user.getUsername().equals(claims.getSubject());
    }

    Claims parseToken(String token) {
        return parser.parseSignedClaims(token).getPayload();
    }
}
