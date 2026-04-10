package com.test;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.UUID;

/**
 * Cloud-Native Database Service with connection pooling and externalized configuration
 */
public class DatabaseService {

    private static final Logger logger = LoggerFactory.getLogger(DatabaseService.class);

    // Cloud-Native: Use environment variables for configuration
    private static final String DB_URL = System.getenv().getOrDefault("DATABASE_URL", "jdbc:mysql://localhost:3306/mini_app_db");
    private static final String DB_USERNAME = System.getenv("DATABASE_USERNAME");
    private static final String DB_PASSWORD = System.getenv("DATABASE_PASSWORD");

    // Cloud-Native: Redis configuration from environment variables
    private static final String REDIS_HOST = System.getenv("REDIS_HOST");
    private static final int REDIS_PORT = Integer.parseInt(System.getenv().getOrDefault("REDIS_PORT", "6379"));

    // Cloud-Native: External API URLs from environment variables
    private static final String EXTERNAL_API_URL = System.getenv("EXTERNAL_API_URL");
    private static final String PAYMENT_SERVICE_URL = System.getenv("PAYMENT_SERVICE_URL");

    // Cloud-Native: Use HikariCP connection pooling
    private HikariDataSource dataSource;
    private Connection connection;
    
    public void connect() {
        try {
            // Add correlation ID for distributed tracing
            MDC.put("correlationId", UUID.randomUUID().toString());

            logger.info("Initializing database connection pool...");

            // Cloud-Native: Use HikariCP connection pooling
            HikariConfig config = new HikariConfig();
            config.setJdbcUrl(DB_URL);
            config.setUsername(DB_USERNAME);
            config.setPassword(DB_PASSWORD);

            // Cloud-Native: Connection pool settings with timeouts
            config.setMaximumPoolSize(Integer.parseInt(System.getenv().getOrDefault("DATABASE_POOL_MAX_CONNECTIONS", "20")));
            config.setConnectionTimeout(Long.parseLong(System.getenv().getOrDefault("DATABASE_CONNECTION_TIMEOUT", "30000")));
            config.setIdleTimeout(Long.parseLong(System.getenv().getOrDefault("DATABASE_IDLE_TIMEOUT", "600000")));
            config.setMaxLifetime(Long.parseLong(System.getenv().getOrDefault("DATABASE_MAX_LIFETIME", "1800000")));
            config.setLeakDetectionThreshold(Long.parseLong(System.getenv().getOrDefault("DATABASE_LEAK_DETECTION_THRESHOLD", "60000")));

            // Cloud-Native: Health check query
            config.setConnectionTestQuery("SELECT 1");

            dataSource = new HikariDataSource(config);
            connection = dataSource.getConnection();

            logger.info("Database connection pool initialized successfully. URL: {}", DB_URL);
            logger.info("Connection pool max size: {}", config.getMaximumPoolSize());

            // Cloud-Native: Cache connection
            connectToCache();

            // Cloud-Native: External service URLs
            initializeExternalServices();

            MDC.clear();

        } catch (SQLException e) {
            logger.error("Database connection failed", e);
            MDC.clear();
            throw new RuntimeException("Failed to initialize database connection", e);
        }
    }
    
    private void connectToCache() {
        // Cloud-Native: Redis connection from environment variables
        if (REDIS_HOST != null && !REDIS_HOST.isEmpty()) {
            logger.info("Connecting to Redis cache at: {}:{}", REDIS_HOST, REDIS_PORT);
            // Simulate cache connection - in real implementation, use Jedis or Lettuce
        } else {
            logger.warn("Redis host not configured. Skipping cache initialization.");
        }
    }

    private void initializeExternalServices() {
        // Cloud-Native: External service URLs from environment variables
        if (EXTERNAL_API_URL != null && !EXTERNAL_API_URL.isEmpty()) {
            logger.info("Initializing external API: {}", EXTERNAL_API_URL);
        } else {
            logger.warn("External API URL not configured.");
        }

        if (PAYMENT_SERVICE_URL != null && !PAYMENT_SERVICE_URL.isEmpty()) {
            logger.info("Initializing payment service: {}", PAYMENT_SERVICE_URL);
        } else {
            logger.warn("Payment service URL not configured.");
        }
    }
    
    public void executeQuery(String sql) {
        try {
            if (connection != null && !connection.isClosed()) {
                // Cloud-Native: Use try-with-resources for proper resource management
                try (PreparedStatement stmt = connection.prepareStatement(sql)) {
                    // Cloud-Native: Configurable query timeout from environment
                    int queryTimeout = Integer.parseInt(System.getenv().getOrDefault("DATABASE_QUERY_TIMEOUT", "30"));
                    stmt.setQueryTimeout(queryTimeout);

                    logger.info("Executing query: {}", sql);
                    stmt.execute();
                    logger.info("Query executed successfully");
                }
            }
        } catch (SQLException e) {
            logger.error("Query execution failed: {}", sql, e);
            throw new RuntimeException("Failed to execute query", e);
        }
    }

    public void disconnect() {
        try {
            // Cloud-Native: Close connection and shutdown datasource
            if (connection != null && !connection.isClosed()) {
                connection.close();
                logger.info("Database connection closed");
            }

            if (dataSource != null && !dataSource.isClosed()) {
                dataSource.close();
                logger.info("Database connection pool closed");
            }
        } catch (SQLException e) {
            logger.error("Failed to close database connection", e);
        }
    }
}