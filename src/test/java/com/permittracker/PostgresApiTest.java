package com.permittracker;

import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.test.context.ActiveProfiles;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

/**
 * Runs every ApiWorkflow test against a real PostgreSQL that Docker starts just for the
 * tests. Skipped when Docker is not running.
 */
@ActiveProfiles("postgres")
@Testcontainers(disabledWithoutDocker = true)
class PostgresApiTest extends ApiWorkflow {

    @Container
    @ServiceConnection
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:17-alpine");
}
