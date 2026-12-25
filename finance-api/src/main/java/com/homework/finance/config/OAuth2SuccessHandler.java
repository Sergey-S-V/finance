package com.homework.finance.config;

import com.homework.finance.auth.dto.TokenResponse;
import com.homework.finance.auth.service.AuthService;
import com.homework.finance.common.error.CommonException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.ProblemDetail;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;

@Component
public class OAuth2SuccessHandler implements AuthenticationSuccessHandler {

    private final AuthService authService;
    private final ObjectMapper objectMapper;

    public OAuth2SuccessHandler(AuthService authService, ObjectMapper objectMapper) {
        this.authService = authService;
        this.objectMapper = objectMapper;
    }

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response, Authentication authentication) throws IOException {
        OidcUser oidcUser = (OidcUser) authentication.getPrincipal();
        try {
            TokenResponse tokens = authService.loginWithGoogle(oidcUser);
            response.setContentType("application/json");
            objectMapper.writeValue(response.getOutputStream(), tokens);
        } catch (CommonException exception) {
            response.setStatus(exception.getStatus().value());
            response.setContentType("application/problem+json");
            objectMapper.writeValue(response.getOutputStream(), ProblemDetail.forStatus(exception.getStatus()));
        }
    }
}
