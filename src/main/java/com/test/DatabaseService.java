package com.test;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.time.Duration;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;

import software.amazon.awssdk.core.client.config.ClientOverrideConfiguration;
import software.amazon.awssdk.core.exception.SdkException;
import software.amazon.awssdk.services.secretsmanager.SecretsManagerClient;
import software.amazon.awssdk.services.secretsmanager.model.GetSecretValueRequest;

/**
 * Database service with hardcoded connection details - intentional containerization blockers
 */
public class DatabaseService {
    
    // Database connection details come from the environment (DB_HOST, DB_PORT, DB_NAME)
    private static final String DB_HOST = System.getenv().getOrDefault("DB_HOST", "localhost");
    private static final String DB_PORT = System.getenv().getOrDefault("DB_PORT", "3306");
    private static final String DB_NAME = System.getenv().getOrDefault("DB_NAME", "mini_app_db");
    private static final String DB_URL = "jdbc:mysql://" + DB_HOST + ":" + DB_PORT + "/" + DB_NAME;
    // The database credentials are read from AWS Secrets Manager (secret named by DB_SECRET_NAME)
    
    // Timeouts in milliseconds (MySQL Connector/J connectTimeout and socketTimeout are milliseconds)
    private static final int DB_CONNECT_TIMEOUT_MS = 5000;
    private static final int DB_SOCKET_TIMEOUT_MS = 30000;
    private static final int DB_POOL_CONNECTION_TIMEOUT_MS = 5000;
    private static final int DB_POOL_MAX_SIZE = 20;
    private static final Duration SECRETS_API_CALL_TIMEOUT = Duration.ofSeconds(30);
    private static final Duration SECRETS_API_ATTEMPT_TIMEOUT = Duration.ofSeconds(10);
    
    // BLOCKER: Hardcoded cache server details
    private static final String REDIS_HOST = "127.0.0.1";
    private static final int REDIS_PORT = portFromEnv("REDIS_PORT", 6379);
    
    // BLOCKER: Hardcoded API endpoints
    private static final String EXTERNAL_API_URL = "http://api.example.com:8080/v1";
    private static final String PAYMENT_SERVICE_URL = "https://payment.internal.company.com/process";
    
    private Connection connection;
    private HikariDataSource dataSource;
    
    private static int portFromEnv(String name, int defaultPort) {
        String value = System.getenv(name);
        if (value == null || value.trim().isEmpty()) {
            return defaultPort;
        }
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException e) {
            return defaultPort;
        }
    }
    
    /**
     * Reads the database credentials from AWS Secrets Manager (JSON with "username" and "password"),
     * lazily on first use, and builds the HikariCP pool without opening a connection.
     */
    private HikariDataSource getDataSource() throws SQLException {
        if (dataSource != null) {
            return dataSource;
        }
        String secretName = System.getenv("DB_SECRET_NAME");
        if (secretName == null || secretName.trim().isEmpty()) {
            throw new SQLException("DB_SECRET_NAME is not set");
        }
        String username;
        String password;
        ClientOverrideConfiguration overrideConfig = ClientOverrideConfiguration.builder()
                .apiCallTimeout(SECRETS_API_CALL_TIMEOUT)
                .apiCallAttemptTimeout(SECRETS_API_ATTEMPT_TIMEOUT)
                .build();
        try (SecretsManagerClient secretsClient = SecretsManagerClient.builder()
                .overrideConfiguration(overrideConfig)
                .build()) {
            String secretString = secretsClient.getSecretValue(
                    GetSecretValueRequest.builder().secretId(secretName).build()).secretString();
            JsonNode secret = new ObjectMapper().readTree(secretString);
            username = secret.get("username").asText();
            password = secret.get("password").asText();
        } catch (SdkException e) {
            throw e;
        } catch (java.io.IOException | RuntimeException e) {
            throw new SQLException("Failed to read database credentials from secret");
        }
        
        HikariConfig config = new HikariConfig();
        config.setJdbcUrl(DB_URL);
        config.setUsername(username);
        config.setPassword(password);
        config.setMaximumPoolSize(DB_POOL_MAX_SIZE);
        config.setConnectionTimeout(DB_POOL_CONNECTION_TIMEOUT_MS);
        // Start without a connection, so the application still starts when the database is unreachable
        config.setInitializationFailTimeout(-1);
        config.addDataSourceProperty("connectTimeout", String.valueOf(DB_CONNECT_TIMEOUT_MS));
        config.addDataSourceProperty("socketTimeout", String.valueOf(DB_SOCKET_TIMEOUT_MS));
        dataSource = new HikariDataSource(config);
        return dataSource;
    }
    
    public void connect() {
        try {
            System.out.println("Connecting to database...");
            
            // BLOCKER: Hardcoded JDBC driver
            Class.forName("com.mysql.cj.jdbc.Driver");
            
            // Pooled connection (HikariCP); credentials come from AWS Secrets Manager
            HikariDataSource pool = getDataSource();
            connection = pool.getConnection();
            
            System.out.println("Connected to database: " + DB_URL);
            System.out.println("Using username: " + pool.getUsername());
            
            // BLOCKER: Hardcoded cache connection
            connectToCache();
            
            // BLOCKER: Hardcoded external service URLs
            initializeExternalServices();
            
        } catch (ClassNotFoundException e) {
            System.err.println("Database driver not found: " + e.getMessage());
        } catch (SQLException e) {
            System.err.println("Database connection failed: " + e.getMessage());
        } catch (SdkException e) {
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
            if (dataSource != null) {
                dataSource.close();
                dataSource = null;
            }
        } catch (SQLException e) {
            System.err.println("Failed to close database connection: " + e.getMessage());
        }
    }
}