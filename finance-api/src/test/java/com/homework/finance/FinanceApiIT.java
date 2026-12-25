package com.homework.finance;

import com.homework.finance.security.JwtAuthenticationFilter;
import com.homework.finance.user.repository.UserRepository;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.servlet.ServletContext;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import tools.jackson.databind.JsonNode;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class FinanceApiIT extends ApiIntegrationTest {
    @Autowired ServletContext servletContext;
    @Autowired
    @Qualifier("securityFilterChain")
    SecurityFilterChain securityChain;

    private JsonNode login(String email, String password, int status) throws Exception {
        return api(null, "POST", "auth/login", Map.of("email", email, "password", password), status);
    }

    private String tokenFor(String email) throws Exception {
        return login(email, PASSWORD, 200).get("accessToken").asString();
    }

    @Test
    void loginIssuesUsableTokenWithExactExpiration() throws Exception {
        JsonNode response = login("admin", PASSWORD, 200);
        String token = response.get("accessToken").asString();
        var claims = Jwts.parser().verifyWith(Keys.hmacShaKeyFor(KEY)).requireIssuer("finance-it")
                .build().parseSignedClaims(token).getPayload();
        assertEquals("admin", claims.getSubject());
        Instant expiration = claims.getExpiration().toInstant();
        assertEquals(expiration, Instant.parse(response.get("expiresAt").asString()));
        assertEquals(Duration.ofMinutes(7), Duration.between(claims.getIssuedAt().toInstant(), expiration));
        api(token, "GET", "users", null, 200);
    }

    @Test
    void rejectsInvalidLoginWithoutDisclosingAccountExistence() throws Exception {
        JsonNode errors = login("  ", "", 400).path("errors");
        assertTrue(errors.has("email"), "Нет ошибки поля email");
        assertTrue(errors.has("password"), "Нет ошибки поля password");
        login("a".repeat(256), PASSWORD, 400);
        assertTrue(login("admin", "я".repeat(37), 400).path("errors").has("password"));
        var wrongPassword = login("admin", "я".repeat(36), 401);
        var unknownUser = login("missing@example.org", PASSWORD, 401);
        assertEquals(wrongPassword.get("detail"), unknownUser.get("detail"));
    }

    @Test
    void employeeOnlySeesOwnDepartmentAndAccounts(@Autowired UserRepository users) throws Exception {
        String admin = tokenFor("admin");
        String employee = tokenFor("employee@example.org");
        UUID ownId = users.findByEmail("employee@example.org").orElseThrow().getDepartmentId();
        String otherId = api(admin, "POST", "departments", Map.of("name", "Sales", "code", "SALES"), 201)
                .get("id").asString();
        var account = Map.of("name", "Card", "type", "BANK", "currency", "RUB", "departmentId", otherId);
        String accountId = api(admin, "POST", "accounts", account, 201).get("id").asString();

        api(employee, "GET", "users", null, 403);
        api(employee, "GET", "departments/" + otherId, null, 403);
        api(employee, "POST", "accounts", account, 403);
        api(employee, "GET", "accounts/" + accountId, null, 403);
        api(employee, "GET", "accounts/" + accountId + "/balance", null, 403);
        api(employee, "GET", "accounts?departmentId=" + otherId, null, 403);
        var page = api(employee, "GET", "departments?size=1", null, 200);
        assertEquals(1, page.get("totalElements").asInt());
        assertEquals(ownId.toString(), page.get("content").get(0).get("id").asString());
        for (var item : api(employee, "GET", "accounts", null, 200).get("content")) {
            assertEquals(ownId.toString(), item.get("departmentId").asString());
        }
        api(admin, "DELETE", "departments/" + otherId, null, 409);
        api(admin, "DELETE", "accounts/" + accountId, null, 204);
        api(admin, "DELETE", "departments/" + otherId, null, 204);
    }

    @Test
    void adminManagesUsersAndDepartments(@Autowired UserRepository users, @Autowired PasswordEncoder encoder) throws Exception {
        String admin = tokenFor("admin");
        api(admin, "DELETE", "users/" + users.findByEmail("admin").orElseThrow().getId(), null, 409);
        var department = Map.of("name", "Office", "code", "OFF");
        String departmentId = api(admin, "POST", "departments", department, 201).get("id").asString();
        api(admin, "POST", "departments", department, 409);
        String email = "manager@example.org";
        var request = Map.of("email", email, "role", "FINANCE_MANAGER", "departmentId", departmentId, "password", PASSWORD);
        var user = api(admin, "POST", "users", request, 201);
        String userId = user.get("id").asString();
        assertFalse(user.has("passwordHash") || user.has("password"));
        assertTrue(encoder.matches(PASSWORD, users.findByEmail(email).orElseThrow().getPasswordHash()));
        api(admin, "POST", "users", request, 409);
        api(admin, "PUT", "departments/" + departmentId, Map.of("name", "Office", "code", "OFF", "managerId", userId), 200);
        api(admin, "DELETE", "users/" + userId, null, 409);
        api(admin, "PUT", "departments/" + departmentId, department, 200);

        String manager = tokenFor(email);
        api(admin, "PUT", "users/" + userId, Map.of("email", email, "role", "AUDITOR", "departmentId", departmentId), 200);
        api(manager, "GET", "accounts", null, 401);
        api(tokenFor(email), "GET", "accounts", null, 200);
        api(admin, "DELETE", "users/" + userId, null, 204);
        api(admin, "GET", "users/" + userId, null, 404);
        api(admin, "DELETE", "departments/" + departmentId, null, 204);
    }

    @Test
    void balanceUsesOnlyConfirmedMovements(@Autowired JdbcTemplate database, @Autowired UserRepository users) throws Exception {
        var author = users.findByEmail("admin").orElseThrow();
        String token = tokenFor("admin");
        var account = Map.of("departmentId", author.getDepartmentId(), "name", "Cash", "type", "CASH",
                "currency", "RUB", "balance", 999);
        var first = api(token, "POST", "accounts", account, 201);
        assertEquals(0, first.get("balance").asInt());
        UUID sourceId = UUID.fromString(first.get("id").asString());
        UUID destinationId = UUID.fromString(api(token, "POST", "accounts", account, 201).get("id").asString());
        database.update("""
                INSERT INTO transactions(id, department_id, account_id, destination_account_id, currency,
                                         amount, type, status, date, author_id)
                SELECT gen_random_uuid(), ?, ?, destination, 'RUB', amount, type, status, CURRENT_DATE, ?
                FROM (VALUES (NULL::uuid, 100.50, 'INCOME', 'CONFIRMED'),
                             (NULL, 20, 'EXPENSE', 'CONFIRMED'),
                             (NULL, 20, 'EXPENSE', 'DRAFT'),
                             (NULL, 30, 'INCOME', 'REVERSED'),
                             (?, 10, 'TRANSFER', 'CONFIRMED')) AS t(destination, amount, type, status)
                """, author.getDepartmentId(), sourceId, author.getId(), destinationId);
        assertEquals(70.5, api(token, "GET", "accounts/" + sourceId + "/balance", null, 200).asDouble());
        assertEquals(10, api(token, "GET", "accounts/" + destinationId, null, 200).get("balance").asInt());
        assertEquals(70.5, api(token, "PUT", "accounts/" + sourceId, account, 200).get("balance").asDouble());
        api(token, "DELETE", "accounts/" + sourceId, null, 409);
    }

    @Test
    void jwtFilterRegisteredOnlyInSecurityChain() {
        assertEquals(1, securityChain.getFilters().stream().filter(JwtAuthenticationFilter.class::isInstance).count());
        for (var registration : servletContext.getFilterRegistrations().values()) {
            assertNotEquals(JwtAuthenticationFilter.class.getName(), registration.getClassName());
        }
    }
}
