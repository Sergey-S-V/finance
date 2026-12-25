package com.homework.finance;

import com.homework.finance.department.entity.Department;
import com.homework.finance.department.repository.DepartmentRepository;
import com.homework.finance.user.entity.Role;
import com.homework.finance.user.entity.User;
import com.homework.finance.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeAll;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.security.SecureRandom;
import java.time.Duration;
import java.util.Base64;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@Testcontainers
@ActiveProfiles("test")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "server.address=127.0.0.1", "app.jwt.access-ttl=7m", "app.jwt.issuer=finance-it",
        "spring.security.oauth2.client.registration.google.client-id=integration-test",
        "spring.security.oauth2.client.registration.google.client-secret=unused"
})
@DirtiesContext
abstract class ApiIntegrationTest {

    @Container
    static final PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17");
    static final byte[] KEY = new SecureRandom().generateSeed(32);

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
        registry.add("app.jwt.secret-base64", () -> Base64.getEncoder().encodeToString(KEY));
    }

    @Value("${local.server.port}") int port;

    static final String PASSWORD = UUID.randomUUID().toString();
    private final HttpClient client = HttpClient.newHttpClient();
    final ObjectMapper json = new ObjectMapper();

    @BeforeAll
    static void seedUsers(@Autowired DepartmentRepository departments, @Autowired UserRepository users,
                          @Autowired PasswordEncoder encoder) {
        var department = departments.save(new Department("Finance", "FIN", null));
        String hash = encoder.encode(PASSWORD);
        users.save(new User("admin", department.getId(), Role.ADMIN, hash));
        users.save(new User("employee@example.org", department.getId(), Role.EMPLOYEE, hash));
    }

    JsonNode api(String token, String method, String path, Object body, int expectedStatus) throws Exception {
        var request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/api/v1/" + path))
                .timeout(Duration.ofSeconds(10)).header("Content-Type", "application/json");
        if (token != null) {
            request.header("Authorization", "Bearer " + token);
        }
        var payload = body == null ? HttpRequest.BodyPublishers.noBody()
                : HttpRequest.BodyPublishers.ofString(json.writeValueAsString(body));
        var response = client.send(request.method(method, payload).build(), HttpResponse.BodyHandlers.ofString());
        assertEquals(expectedStatus, response.statusCode(), method + " " + path);
        if (expectedStatus == 204) {
            return null;
        }
        JsonNode result = json.readTree(response.body());
        if (expectedStatus >= 400) {
            assertEquals(expectedStatus, result.get("status").asInt());
            assertFalse(response.body().contains(PASSWORD));
        }
        return result;
    }
}
