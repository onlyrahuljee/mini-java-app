package com.test;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.SQLException;

/**
 * Database service with externalized configuration for containerized environments
 * Fixed blockers: cz-java-0061, cz-java-0062, cz-java-0082, cz-java-0087
 */
public class DatabaseService {
    
    // FIXED blocker-6 (cz-java-0062): Replaced hardcoded IP addresses with environment variables
    // FIXED blocker-4 (cz-java-0061): Externalized port configuration
    private static final String DB_HOST = System.getenv().getOrDefault("DB_HOST", "localhost");
    private static final String DB_PORT = System.getenv().getOrDefault("DB_PORT", "3306");
    private static final String DB_NAME = System.getenv().getOrDefault("DB_NAME", "mini_app_db");
    private static final String DB_URL = "jdbc:mysql://" + DB_HOST + ":" + DB_PORT + "/" + DB_NAME;
    private static final String DB_USERNAME = System.getenv().getOrDefault("DB_USERNAME", "root");
    private static final String DB_PASSWORD = System.getenv().getOrDefault("DB_PASSWORD", "password123");
    
    // FIXED blocker-6 (cz-java-0062): Replaced hardcoded IP with environment variables
    // FIXED blocker-4 (cz-java-0061): Externalized port configuration
    private static final String REDIS_HOST = System.getenv().getOrDefault("REDIS_HOST", "localhost");
    private static final int REDIS_PORT = Integer.parseInt(System.getenv().getOrDefault("REDIS_PORT", "6379"));
    
    // FIXED blocker-3 (cz-java-0082): Externalized API endpoints for microservices architecture
    // These should be service discovery endpoints in AKS (e.g., Kubernetes service DNS)
    private static final String EXTERNAL_API_URL = System.getenv().getOrDefault("EXTERNAL_API_URL", "http://api.example.com:8080/v1");
    private static final String PAYMENT_SERVICE_URL = System.getenv().getOrDefault("PAYMENT_SERVICE_URL", "https://payment.internal.company.com/process");
    
    private Connection connection;
    
    public void connect() {
        try {
            // FIXED blocker-8 (cz-java-0087): Using stdout for logging instead of custom log providers
            System.out.println("Connecting to database...");
            
            // Load JDBC driver
            Class.forName("com.mysql.cj.jdbc.Driver");
            
            // FIXED blocker-6 (cz-java-0062): Using environment-based connection string
            connection = DriverManager.getConnection(DB_URL, DB_USERNAME, DB_PASSWORD);
            
            // FIXED blocker-8 (cz-java-0087): Log to stdout for Azure Monitor Container Insights
            System.out.println("Connected to database: " + DB_URL);
            System.out.println("Using username: " + DB_USERNAME);
            
            // FIXED blocker-4 & blocker-6 (cz-java-0061, cz-java-0062): Cache connection with externalized config
            connectToCache();
            
            // FIXED blocker-3 (cz-java-0082): External services with environment-based URLs
            initializeExternalServices();
            
        } catch (ClassNotFoundException e) {
            // FIXED blocker-8 (cz-java-0087): Log to stderr instead of custom log provider
            System.err.println("Database driver not found: " + e.getMessage());
        } catch (SQLException e) {
            // FIXED blocker-8 (cz-java-0087): Log to stderr instead of custom log provider
            System.err.println("Database connection failed: " + e.getMessage());
        }
    }
    
    private void connectToCache() {
        // FIXED blocker-4 & blocker-6 (cz-java-0061, cz-java-0062): Using externalized Redis configuration
        // FIXED blocker-8 (cz-java-0087): Log to stdout instead of custom log provider
        System.out.println("Connecting to Redis cache at: " + REDIS_HOST + ":" + REDIS_PORT);
        // Simulate cache connection
    }
    
    private void initializeExternalServices() {
        // FIXED blocker-3 (cz-java-0082): Using environment-based service URLs for microservices
        // In AKS, these would be Kubernetes service DNS names (e.g., http://payment-service:8080)
        // FIXED blocker-8 (cz-java-0087): Log to stdout instead of custom log provider
        System.out.println("Initializing external API: " + EXTERNAL_API_URL);
        System.out.println("Initializing payment service: " + PAYMENT_SERVICE_URL);
        System.out.println("Note: In AKS deployment, use Kubernetes service DNS for service discovery");
    }
    
    public void executeQuery(String sql) {
        try {
            if (connection != null && !connection.isClosed()) {
                PreparedStatement stmt = connection.prepareStatement(sql);
                // Query timeout can be externalized if needed
                int queryTimeout = Integer.parseInt(System.getenv().getOrDefault("DB_QUERY_TIMEOUT", "30"));
                stmt.setQueryTimeout(queryTimeout);
                
                // FIXED blocker-8 (cz-java-0087): Log to stdout instead of custom log provider
                System.out.println("Executing query: " + sql);
                stmt.execute();
                stmt.close();
            }
        } catch (SQLException e) {
            // FIXED blocker-8 (cz-java-0087): Log to stderr instead of custom log provider
            System.err.println("Query execution failed: " + e.getMessage());
        }
    }
    
    public void disconnect() {
        try {
            if (connection != null && !connection.isClosed()) {
                connection.close();
                // FIXED blocker-8 (cz-java-0087): Log to stdout instead of custom log provider
                System.out.println("Database connection closed");
            }
        } catch (SQLException e) {
            // FIXED blocker-8 (cz-java-0087): Log to stderr instead of custom log provider
            System.err.println("Failed to close database connection: " + e.getMessage());
        }
    }
}
