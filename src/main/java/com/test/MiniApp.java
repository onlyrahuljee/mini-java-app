package com.test;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;

import java.io.IOException;
import java.io.InputStream;
import java.net.InetSocketAddress;
import java.util.Properties;
import java.util.UUID;

import com.sun.net.httpserver.HttpServer;

/**
 * Cloud-Native Mini Java Application
 */
public class MiniApp {

    private static final Logger logger = LoggerFactory.getLogger(MiniApp.class);

    // Cloud-Native: Use environment variables for configuration
    private static final int SERVER_PORT = Integer.parseInt(System.getenv().getOrDefault("SERVER_PORT", "8080"));
    private static final String SERVER_HOST = System.getenv().getOrDefault("SERVER_HOST", "0.0.0.0");

    // Cloud-Native: Use classpath resources instead of absolute file paths
    private static final String CONFIG_RESOURCE_PATH = "application.properties";
    
    public static void main(String[] args) {
        // Add correlation ID for distributed tracing
        MDC.put("correlationId", UUID.randomUUID().toString());
        MDC.put("environment", System.getenv().getOrDefault("ENVIRONMENT", "development"));

        logger.info("Starting Cloud-Native Mini Java Application...");

        MiniApp app = new MiniApp();
        try {
            app.initializeApplication();
            app.startServer();
        } catch (Exception e) {
            logger.error("Application startup failed", e);
            System.exit(1);
        } finally {
            MDC.clear();
        }
    }
    
    private void initializeApplication() {
        logger.info("Initializing application components...");

        // Cloud-Native: Load configuration from classpath
        loadConfiguration();

        // Cloud-Native: Logging already initialized via Logback
        logger.info("Logging initialized with structured JSON format for cloud monitoring");

        // Cloud-Native: Initialize database connection with environment variables
        DatabaseService dbService = new DatabaseService();
        dbService.connect();

        logger.info("Application initialization complete");
    }
    
    private void loadConfiguration() {
        try {
            // Cloud-Native: Load configuration from classpath resources
            InputStream configStream = getClass().getClassLoader().getResourceAsStream(CONFIG_RESOURCE_PATH);

            if (configStream != null) {
                // Cloud-Native: Use try-with-resources for proper resource management
                try (InputStream stream = configStream) {
                    Properties props = new Properties();
                    props.load(stream);
                    logger.info("Configuration loaded from classpath resource: {}", CONFIG_RESOURCE_PATH);
                    logger.info("Configuration properties loaded: {} entries", props.size());
                }
            } else {
                logger.warn("Configuration file not found in classpath: {}", CONFIG_RESOURCE_PATH);
                logger.info("Using environment variables for configuration");
            }
        } catch (IOException e) {
            logger.error("Failed to load configuration from classpath", e);
            throw new RuntimeException("Configuration loading failed", e);
        }
    }
    
    
    private void startServer() {
        try {
            // Cloud-Native: Use HttpServer instead of raw ServerSocket
            HttpServer server = HttpServer.create(new InetSocketAddress(SERVER_HOST, SERVER_PORT), 0);

            // Create a simple health check endpoint for cloud load balancers
            server.createContext("/health", exchange -> {
                String response = "{\"status\":\"UP\",\"timestamp\":\"" + System.currentTimeMillis() + "\"}";
                exchange.getResponseHeaders().add("Content-Type", "application/json");
                exchange.sendResponseHeaders(200, response.length());
                exchange.getResponseBody().write(response.getBytes());
                exchange.close();
            });

            // Create a simple root endpoint
            server.createContext("/", exchange -> {
                String response = "{\"message\":\"Cloud-Native Mini Java Application\",\"version\":\"1.0.0\"}";
                exchange.getResponseHeaders().add("Content-Type", "application/json");
                exchange.sendResponseHeaders(200, response.length());
                exchange.getResponseBody().write(response.getBytes());
                exchange.close();
            });

            server.setExecutor(null); // Creates a default executor
            server.start();

            logger.info("HTTP Server started successfully");
            logger.info("Server listening on: {}:{}", SERVER_HOST, SERVER_PORT);
            logger.info("Health check endpoint: http://{}:{}/health", SERVER_HOST, SERVER_PORT);
            logger.info("Server ready to accept connections...");

            // Keep server running
            Thread.currentThread().join();

        } catch (Exception e) {
            logger.error("Failed to start HTTP server", e);
            throw new RuntimeException("Server startup failed", e);
        }
    }
}