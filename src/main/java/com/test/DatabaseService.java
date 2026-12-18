package com.test;

import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import software.amazon.awssdk.core.exception.SdkException;
import software.amazon.awssdk.services.secretsmanager.SecretsManagerClient;
import software.amazon.awssdk.services.secretsmanager.model.GetSecretValueRequest;
import software.amazon.awssdk.services.secretsmanager.model.GetSecretValueResponse;

/**
 * Database service with a HikariCP connection pool backed by Amazon RDS Proxy - intentional containerization blockers
 */
public class DatabaseService {

    // Database connection details come from the environment, with the old values as defaults
    private static final String DB_HOST = System.getenv().getOrDefault("DB_HOST", "localhost");
    private static final String DB_PORT = System.getenv().getOrDefault("DB_PORT", "3306");
    private static final String DB_NAME = System.getenv().getOrDefault("DB_NAME", "mini_app_db");
    // The JDBC URL points at the RDS Proxy endpoint; the host/port/name above are what the proxy is registered with
    private static final String DB_URL = "jdbc:mysql://" + DB_HOST + ":" + DB_PORT + "/" + DB_NAME;

    private static final String REDIS_HOST = "127.0.0.1";
    private static final int REDIS_PORT = 6379;

    private static final String EXTERNAL_API_URL = "http://api.example.com:8080/v1";
    private static final String PAYMENT_SERVICE_URL = "https://payment.internal.company.com/process";

    private Connection connection;
    private HikariDataSource dataSource;
    private SecretsManagerClient secretsManagerClient;

    public void connect() {
        try {
            System.out.println("Connecting to database...");

            // Credentials live in AWS Secrets Manager as a JSON secret holding username and password
            String secretName = System.getenv("DB_SECRET_NAME");
            if (secretName == null || secretName.isEmpty()) {
                throw new SQLException("DB_SECRET_NAME is not set");
            }

            String username;
            String password;
            if (secretsManagerClient == null) {
                secretsManagerClient = SecretsManagerClient.create();
            }
            GetSecretValueResponse secretResponse = secretsManagerClient.getSecretValue(
                    GetSecretValueRequest.builder().secretId(secretName).build());
            String secretString = secretResponse.secretString();
            if (secretString == null) {
                throw new SQLException("Secret " + secretName + " has no secret string");
            }
            JsonNode secretJson = new ObjectMapper().readTree(secretString);
            JsonNode usernameNode = secretJson.get("username");
            JsonNode passwordNode = secretJson.get("password");
            username = usernameNode == null ? null : usernameNode.asText();
            password = passwordNode == null ? null : passwordNode.asText();

            // Connection pool for the RDS Proxy endpoint (initializationFailTimeout -1 so the
            // application still starts without a reachable database)
            HikariConfig config = new HikariConfig();
            config.setJdbcUrl(DB_URL);
            config.setUsername(username);
            config.setPassword(password);
            config.setDriverClassName("com.mysql.cj.jdbc.Driver");
            config.setMaximumPoolSize(20);
            config.setMinimumIdle(5);
            config.setInitializationFailTimeout(-1);
            this.dataSource = new HikariDataSource(config);

            connection = dataSource.getConnection();

            System.out.println("Connected to database: " + DB_URL);
            System.out.println("Using username: " + username);

            // BLOCKER: Hardcoded cache connection
            connectToCache();

            // BLOCKER: Hardcoded external service URLs
            initializeExternalServices();

        } catch (SdkException | IOException | SQLException e) {
            System.err.println("Database connection failed: " + e.getMessage());
        }
    }

    private void connectToCache() {
        // BLOCKER: Hardcoded Redis connection details
        System.out.println("Connecting to Redis cache at: " + REDIS_HOST + ":" + REDIS_PORT);
        // Simulate cache connection
    }

    private void initializeExternalServices() {
        // BLOCKER: Hardcoded external service URLs
        System.out.println("Initializing external API: " + EXTERNAL_API_URL);
        System.out.println("Initializing payment service: " + PAYMENT_SERVICE_URL);
    }

    public void executeQuery(String sql) {
        try {
            if (connection != null && !connection.isClosed()) {
                PreparedStatement stmt = connection.prepareStatement(sql);
                // BLOCKER: Hardcoded query timeout
                stmt.setQueryTimeout(30);

                System.out.println("Executing query: " + sql);
                stmt.execute();
                stmt.close();
            }
        } catch (SQLException e) {
            System.err.println("Query execution failed: " + e.getMessage());
        }
    }

    public void disconnect() {
        try {
            if (connection != null && !connection.isClosed()) {
                connection.close();
                System.out.println("Database connection closed");
            }
        } catch (SQLException e) {
            System.err.println("Failed to close database connection: " + e.getMessage());
        }
    }
}
