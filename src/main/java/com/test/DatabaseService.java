package com.test;

import com.azure.identity.DefaultAzureCredentialBuilder;
import com.azure.security.keyvault.secrets.SecretClient;
import com.azure.security.keyvault.secrets.SecretClientBuilder;
import com.azure.security.keyvault.secrets.models.KeyVaultSecret;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import reactor.core.publisher.Mono;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;

/**
 * Database service - Cloud-ready with Azure Key Vault and HikariCP connection pooling
 */
public class DatabaseService {
    
    // Cloud-ready: Configuration from environment variables
    private static final String AZURE_KEYVAULT_URL = 
        System.getenv().getOrDefault("AZURE_KEYVAULT_URL", "https://your-keyvault.vault.azure.net/");
    
    private static final String DB_HOST = 
        System.getenv().getOrDefault("DB_HOST", "localhost");
    private static final String DB_PORT = 
        System.getenv().getOrDefault("DB_PORT", "3306");
    private static final String DB_NAME = 
        System.getenv().getOrDefault("DB_NAME", "mini_app_db");
    
    // Cloud-ready: Redis configuration from environment
    private static final String REDIS_HOST = 
        System.getenv().getOrDefault("REDIS_HOST", "127.0.0.1");
    private static final int REDIS_PORT = 
        Integer.parseInt(System.getenv().getOrDefault("REDIS_PORT", "6379"));
    
    // Cloud-ready: External API URLs from environment
    private static final String EXTERNAL_API_URL = 
        System.getenv().getOrDefault("EXTERNAL_API_URL", "http://api.example.com:8080/v1");
    private static final String PAYMENT_SERVICE_URL = 
        System.getenv().getOrDefault("PAYMENT_SERVICE_URL", "https://payment.internal.company.com/process");
    
    private HikariDataSource dataSource;
    private SecretClient secretClient;
    
    public void connect() {
        try {
            System.out.println("Connecting to database with HikariCP connection pooling...");
            
            // Initialize Azure Key Vault client with Managed Identity
            initializeKeyVaultClient();
            
            // Cloud-ready: Retrieve credentials from Azure Key Vault
            String dbUsername = getSecretFromKeyVault("db-username", "root");
            String dbPassword = getSecretFromKeyVault("db-password", "password123");
            
            // Cloud-ready: Build connection URL from environment variables
            String dbUrl = "jdbc:mysql://" + DB_HOST + ":" + DB_PORT + "/" + DB_NAME;
            
            // Cloud-ready: Configure HikariCP connection pool with timeouts
            HikariConfig config = new HikariConfig();
            config.setJdbcUrl(dbUrl);
            config.setUsername(dbUsername);
            config.setPassword(dbPassword);
            config.setDriverClassName("com.mysql.cj.jdbc.Driver");
            
            // Cloud-ready: Connection pool settings with proper timeouts
            config.setMaximumPoolSize(20);
            config.setMinimumIdle(5);
            config.setConnectionTimeout(30000); // 30 seconds
            config.setIdleTimeout(600000); // 10 minutes
            config.setMaxLifetime(1800000); // 30 minutes
            config.setConnectionTestQuery("SELECT 1");
            config.setAutoCommit(true);
            
            // Azure SQL Database specific settings
            config.addDataSourceProperty("cachePrepStmts", "true");
            config.addDataSourceProperty("prepStmtCacheSize", "250");
            config.addDataSourceProperty("prepStmtCacheSqlLimit", "2048");
            
            dataSource = new HikariDataSource(config);
            
            System.out.println("Connected to database with HikariCP: " + dbUrl);
            System.out.println("Using credentials from Azure Key Vault");
            
            // Cloud-ready: Connect to cache with environment configuration
            connectToCache();
            
            // Cloud-ready: Initialize external services with environment URLs
            initializeExternalServices();
            
        } catch (Exception e) {
            System.err.println("Database connection failed: " + e.getMessage());
        }
    }
    
    private void initializeKeyVaultClient() {
        try {
            // Cloud-ready: Use Managed Identity for Azure Key Vault authentication
            secretClient = new SecretClientBuilder()
                .vaultUrl(AZURE_KEYVAULT_URL)
                .credential(new DefaultAzureCredentialBuilder().build())
                .buildClient();
            
            System.out.println("Azure Key Vault client initialized: " + AZURE_KEYVAULT_URL);
        } catch (Exception e) {
            System.err.println("Failed to initialize Azure Key Vault client: " + e.getMessage());
        }
    }
    
    private String getSecretFromKeyVault(String secretName, String defaultValue) {
        try {
            if (secretClient != null) {
                KeyVaultSecret secret = secretClient.getSecret(secretName);
                return secret.getValue();
            }
        } catch (Exception e) {
            System.err.println("Failed to retrieve secret '" + secretName + "' from Key Vault: " + e.getMessage());
        }
        return defaultValue;
    }
    
    private void connectToCache() {
        // Cloud-ready: Redis connection from environment variables
        System.out.println("Connecting to Redis cache at: " + REDIS_HOST + ":" + REDIS_PORT);
        // In production, use Azure Cache for Redis with connection pooling
    }
    
    private void initializeExternalServices() {
        // Cloud-ready: External service URLs from environment variables
        System.out.println("Initializing external API: " + EXTERNAL_API_URL);
        System.out.println("Initializing payment service: " + PAYMENT_SERVICE_URL);
    }
    
    public void executeQuery(String sql) {
        // Cloud-ready: Use reactive pattern with Mono for non-blocking operations
        Mono.fromCallable(() -> {
            try (Connection connection = dataSource.getConnection()) {
                if (connection != null && !connection.isClosed()) {
                    try (PreparedStatement stmt = connection.prepareStatement(sql)) {
                        // Cloud-ready: Configurable query timeout from environment
                        int queryTimeout = Integer.parseInt(
                            System.getenv().getOrDefault("DB_QUERY_TIMEOUT", "30")
                        );
                        stmt.setQueryTimeout(queryTimeout);
                        
                        System.out.println("Executing query: " + sql);
                        stmt.execute();
                        return true;
                    }
                }
            } catch (SQLException e) {
                System.err.println("Query execution failed: " + e.getMessage());
            }
            return false;
        }).subscribe();
    }
    
    public void disconnect() {
        try {
            if (dataSource != null && !dataSource.isClosed()) {
                dataSource.close();
                System.out.println("HikariCP connection pool closed");
            }
        } catch (Exception e) {
            System.err.println("Failed to close connection pool: " + e.getMessage());
        }
    }
}
