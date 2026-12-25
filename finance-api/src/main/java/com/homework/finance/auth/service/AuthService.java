package com.homework.finance.auth.service;

import com.homework.finance.auth.dto.LoginRequest;
import com.homework.finance.auth.dto.RefreshRequest;
import com.homework.finance.auth.dto.TokenResponse;
import com.homework.finance.common.error.CommonException;
import com.homework.finance.security.JwtService;
import com.homework.finance.user.dto.UserDetailsDto;
import com.homework.finance.user.entity.Role;
import com.homework.finance.user.entity.User;
import com.homework.finance.user.repository.UserRepository;
import jakarta.transaction.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.stereotype.Service;

import java.util.Objects;
import java.util.UUID;

@Service
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final RefreshTokenService refreshTokenService;
    private final UserRepository userRepository;

    public AuthService(AuthenticationManager authenticationManager, JwtService jwtService,
                       RefreshTokenService refreshTokenService, UserRepository userRepository) {
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
        this.refreshTokenService = refreshTokenService;
        this.userRepository = userRepository;
    }

    public TokenResponse login(LoginRequest request) {
        var credentials = UsernamePasswordAuthenticationToken.unauthenticated(request.email(), request.password());
        Authentication authentication = authenticationManager.authenticate(credentials);
        var user = (UserDetailsDto) Objects.requireNonNull(authentication.getPrincipal());
        return issueTokens(user.id(), user.email(), user.role());
    }

    @Transactional
    public TokenResponse refresh(RefreshRequest request) {
        UUID userId = refreshTokenService.consume(request.refreshToken());
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new CommonException(HttpStatus.UNAUTHORIZED));
        return issueTokens(userId, user.getEmail(), user.getRole());
    }

    public void logout(RefreshRequest request) {
        refreshTokenService.revoke(request.refreshToken());
    }

    public TokenResponse loginWithGoogle(OidcUser principal) {
        String email = principal.getEmail();
        if (email == null || email.isBlank() || !Boolean.TRUE.equals(principal.getEmailVerified())) {
            throw new CommonException(HttpStatus.UNAUTHORIZED);
        }
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new CommonException(HttpStatus.UNAUTHORIZED));
        return issueTokens(user.getId(), email, user.getRole());
    }

    private TokenResponse issueTokens(UUID userId, String email, Role role) {
        String accessToken = jwtService.generateToken(email, userId, role);
        String refreshToken = refreshTokenService.issue(userId);
        return new TokenResponse(accessToken, refreshToken, jwtService.getExpiration(accessToken));
    }
}
