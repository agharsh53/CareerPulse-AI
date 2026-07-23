package com.careerpulse.careerpulse_backend.integration;

import org.junit.jupiter.api.Tag;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.MySQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/**
 * Shared setup for tests that need a real, running application against a
 * real database — as opposed to the Mockito-based service tests or the
 * MockMvc-slice controller tests, which mock everything below the layer
 * under test.
 *
 * Requires Docker running locally (or in CI) — Testcontainers starts an
 * actual MySQL container per test JVM. The container is declared
 * {@code static} so a single instance is shared across every test class
 * that extends this one, rather than starting a fresh MySQL per class.
 *
 * The schema is NOT applied from the Phase 2 SQL script here — Hibernate
 * generates it from the entities instead (`ddl-auto=create-drop` in
 * test properties), which is simpler and more self-contained for a
 * throwaway test database than re-running the production migration
 * script. Production/Docker Compose still use the real script (Phase 17).
 */
@Testcontainers
@Tag("integration")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
public abstract class AbstractIntegrationTest {

    @Container
    static final MySQLContainer<?> MYSQL = new MySQLContainer<>("mysql:8.0")
            .withDatabaseName("careerpulse_test")
            .withUsername("test")
            .withPassword("test");

    @DynamicPropertySource
    static void registerDatasourceProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", MYSQL::getJdbcUrl);
        registry.add("spring.datasource.username", MYSQL::getUsername);
        registry.add("spring.datasource.password", MYSQL::getPassword);
    }

    @LocalServerPort
    protected int port;

    protected TestRestTemplate restTemplate =
            new TestRestTemplate();

    protected String baseUrl() {
        return "http://localhost:" + port + "/api";
    }
}
