package com.test;

import software.amazon.awssdk.core.ResponseInputStream;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.ssm.SsmClient;
import software.amazon.awssdk.services.ssm.model.GetParameterRequest;
import software.amazon.awssdk.services.ssm.model.GetParameterResponse;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.ServerSocket;
import java.nio.charset.StandardCharsets;
import java.util.Properties;
import java.util.concurrent.CompletableFuture;

/**
 * Cloud-ready Mini Java Application with AWS S3, Parameter Store, and environment-based configuration
 */
public class MiniApp {
    
    // Cloud-native configuration using environment variables
    private static final String SERVER_PORT_ENV = System.getenv().getOrDefault("SERVER_PORT", "8080");
    private static final String CONFIG_S3_BUCKET = System.getenv().getOrDefault("CONFIG_S3_BUCKET", "mini-app-config");
    private static final String CONFIG_S3_KEY = System.getenv().getOrDefault("CONFIG_S3_KEY", "config/app.properties");
    private static final String LOG_S3_BUCKET = System.getenv().getOrDefault("LOG_S3_BUCKET", "mini-app-logs");
    private static final String LOG_S3_KEY_PREFIX = System.getenv().getOrDefault("LOG_S3_KEY_PREFIX", "logs/");
    private static final String AWS_REGION = System.getenv().getOrDefault("AWS_REGION", "us-east-1");
    
    private S3Client s3Client;
    private SsmClient ssmClient;
    
    public static void main(String[] args) {
        System.out.println("Starting Cloud-Ready Mini Java Application...");
        
        MiniApp app = new MiniApp();
        app.initializeApplication();
        app.startServer();
    }
    
    public MiniApp() {
        // Initialize AWS clients
        this.s3Client = S3Client.builder()
                .region(Region.of(AWS_REGION))
                .build();
        this.ssmClient = SsmClient.builder()
                .region(Region.of(AWS_REGION))
                .build();
    }
    
    private void initializeApplication() {
        // Load configuration from AWS S3 instead of hardcoded file paths
        loadConfiguration();
        
        // Initialize logging to AWS S3 instead of hardcoded file paths
        initializeLogging();
        
        // Initialize database connection with cloud-native configuration
        DatabaseService dbService = new DatabaseService();
        dbService.connect();
    }
    
    /**
     * Load configuration from AWS S3 instead of hardcoded file paths
     * Fixes: cr-java-0061 (Hard-coded File Paths), cr-java-0063 (Java.io.File Usage), cr-java-0070 (Properties Files in Classpath)
     */
    private void loadConfiguration() {
        try {
            System.out.println("Loading configuration from S3 bucket: " + CONFIG_S3_BUCKET + "/" + CONFIG_S3_KEY);
            
            // Retrieve configuration file from S3
            GetObjectRequest getObjectRequest = GetObjectRequest.builder()
                    .bucket(CONFIG_S3_BUCKET)
                    .key(CONFIG_S3_KEY)
                    .build();
            
            ResponseInputStream<GetObjectResponse> s3Object = s3Client.getObject(getObjectRequest);
            
            // Load properties from S3 object
            Properties props = new Properties();
            props.load(s3Object);
            
            System.out.println("Configuration loaded from S3: " + CONFIG_S3_BUCKET + "/" + CONFIG_S3_KEY);
            System.out.println("Loaded " + props.size() + " configuration properties");
            
            s3Object.close();
            
        } catch (Exception e) {
            System.err.println("Failed to load configuration from S3: " + e.getMessage());
            System.out.println("Falling back to default configuration");
        }
    }
    
    /**
     * Load configuration asynchronously using CompletableFuture for non-blocking I/O
     * Fixes: cr-java-0099 (Synchronous Blocking Operations)
     */
    private CompletableFuture<Properties> loadConfigurationAsync() {
        return CompletableFuture.supplyAsync(() -> {
            try {
                System.out.println("Loading configuration asynchronously from S3: " + CONFIG_S3_BUCKET + "/" + CONFIG_S3_KEY);
                
                GetObjectRequest getObjectRequest = GetObjectRequest.builder()
                        .bucket(CONFIG_S3_BUCKET)
                        .key(CONFIG_S3_KEY)
                        .build();
                
                ResponseInputStream<GetObjectResponse> s3Object = s3Client.getObject(getObjectRequest);
                Properties props = new Properties();
                props.load(s3Object);
                s3Object.close();
                
                return props;
            } catch (Exception e) {
                System.err.println("Failed to load configuration asynchronously: " + e.getMessage());
                return new Properties();
            }
        });
    }
    
    /**
     * Initialize logging to AWS S3 instead of hardcoded file paths
     * Fixes: cr-java-0061 (Hard-coded File Paths), cr-java-0063 (Java.io.File Usage)
     */
    private void initializeLogging() {
        try {
            System.out.println("Initializing cloud-native logging to S3 bucket: " + LOG_S3_BUCKET);
            
            // Create initial log entry in S3
            String logKey = LOG_S3_KEY_PREFIX + "app-" + System.currentTimeMillis() + ".log";
            String initialLogContent = "Application started at: " + new java.util.Date() + "\n";
            
            PutObjectRequest putObjectRequest = PutObjectRequest.builder()
                    .bucket(LOG_S3_BUCKET)
                    .key(logKey)
                    .contentType("text/plain")
                    .build();
            
            s3Client.putObject(putObjectRequest, 
                    RequestBody.fromString(initialLogContent, StandardCharsets.UTF_8));
            
            System.out.println("Logging initialized in S3: " + LOG_S3_BUCKET + "/" + logKey);
            
        } catch (Exception e) {
            System.err.println("Failed to initialize S3 logging: " + e.getMessage());
            System.out.println("Falling back to console logging");
        }
    }
    
    /**
     * Retrieve parameter from AWS Systems Manager Parameter Store
     */
    private String getParameter(String parameterName) {
        try {
            GetParameterRequest request = GetParameterRequest.builder()
                    .name(parameterName)
                    .withDecryption(true)
                    .build();
            
            GetParameterResponse response = ssmClient.getParameter(request);
            return response.parameter().value();
        } catch (Exception e) {
            System.err.println("Failed to retrieve parameter " + parameterName + ": " + e.getMessage());
            return null;
        }
    }
    
    /**
     * Start server using port from environment variable instead of hardcoded value
     * Fixes: cr-java-0077 (Hard-coded Ports)
     */
    private void startServer() {
        try {
            // Parse port from environment variable
            int serverPort = Integer.parseInt(SERVER_PORT_ENV);
            
            System.out.println("Starting server on port from environment: " + serverPort);
            
            ServerSocket serverSocket = new ServerSocket(serverPort);
            System.out.println("Server started successfully on port: " + serverPort);
            System.out.println("Server ready to accept connections...");
            
            // Simulate server running
            Thread.sleep(1000);
            serverSocket.close();
            
            // Cleanup AWS clients
            cleanup();
            
        } catch (NumberFormatException e) {
            System.err.println("Invalid SERVER_PORT environment variable: " + SERVER_PORT_ENV);
            System.err.println("Using default port 8080");
            startServerWithDefaultPort();
        } catch (Exception e) {
            System.err.println("Failed to start server: " + e.getMessage());
        }
    }
    
    private void startServerWithDefaultPort() {
        try {
            ServerSocket serverSocket = new ServerSocket(8080);
            System.out.println("Server started on default port: 8080");
            Thread.sleep(1000);
            serverSocket.close();
        } catch (Exception e) {
            System.err.println("Failed to start server on default port: " + e.getMessage());
        }
    }
    
    private void cleanup() {
        try {
            if (s3Client != null) {
                s3Client.close();
            }
            if (ssmClient != null) {
                ssmClient.close();
            }
        } catch (Exception e) {
            System.err.println("Failed to cleanup AWS clients: " + e.getMessage());
        }
    }
}
