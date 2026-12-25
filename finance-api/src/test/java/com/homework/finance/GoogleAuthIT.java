package com.homework.finance;

import com.homework.finance.auth.repository.RefreshTokenRepository;
import com.homework.finance.config.OAuth2SuccessHandler;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.core.oidc.OidcIdToken;
import org.springframework.security.oauth2.core.oidc.user.DefaultOidcUser;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class GoogleAuthIT extends ApiIntegrationTest {
    @Autowired OAuth2SuccessHandler handler;
    @Autowired RefreshTokenRepository refreshTokens;

    @Test
    void verifiedEmployeeReceivesTokens() throws Exception {
        var response = googleLogin(true);
        assertEquals(200, response.getStatus());
        var tokens = json.readTree(response.getContentAsByteArray());
        assertFalse(tokens.get("refreshToken").asString().isBlank());
        api(tokens.get("accessToken").asString(), "GET", "accounts", null, 200);
    }

    @Test
    void unverifiedEmailIsRejected() throws Exception {
        long before = refreshTokens.count();
        var response = googleLogin(false);
        assertEquals(401, response.getStatus());
        assertEquals(before, refreshTokens.count());
        assertFalse(json.readTree(response.getContentAsByteArray()).has("accessToken"));
    }

    private MockHttpServletResponse googleLogin(boolean verified) throws Exception {
        var idToken = OidcIdToken.withTokenValue("test").subject("google-user")
                .claim("email", "employee@example.org").claim("email_verified", verified).build();
        var user = new DefaultOidcUser(List.of(), idToken);
        var authentication = new OAuth2AuthenticationToken(user, user.getAuthorities(), "google");
        var response = new MockHttpServletResponse();
        handler.onAuthenticationSuccess(new MockHttpServletRequest(), response, authentication);
        return response;
    }
}
