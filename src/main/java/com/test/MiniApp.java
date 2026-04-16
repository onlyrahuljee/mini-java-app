package com.test;

import software.amazon.awssdk.auth.credentials.DefaultCredentialsProvider;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

import java.io.IOException;
import java.io.InputStream;
import java.net.ServerSocket;
import java.util.Properties;

/**
 * Mini Java Application with containerization fixes applied
 */
public class MiniApp {
    
    // FIXED BLOCKER-7 & BLOCKER-8: Externalized port configuration using environment variables
    private static final int SERVER_PORT = Integer.parseInt(System.getenv().getOrDefault("SERVER_PORT", "8080"));
    
    // FIXED BLOCKER-1 & BLOCKER-2: Replaced absolute file paths with S3 bucket and key configuration
    private static final String CONFIG_S3_BUCKET = System.getenv().getOrDefault("CONFIG_S3_BUCKET", "app-config-bucket");
    private static final String CONFIG_S3_KEY = System.getenv().getOrDefault("CONFIG_S3_KEY", "config/app.properties");
    private static final String LOG_S3_BUCKET = System.getenv().getOrDefault("LOG_S3_BUCKET", "app-logs-bucket");
    private static final String LOG_S3_KEY = System.getenv().getOrDefault("LOG_S3_KEY", "logs/mini-app.log");
    
    // AWS Region configuration
    private static final String AWS_REGION = System.getenv().getOrDefault("AWS_REGION", "us-east-1");
    
    private S3Client s3Client;
    
    public static void main(String[] args) {
        System.out.println("Starting Mini Java Application...");
        
        MiniApp app = new MiniApp();
        app.initializeApplication();
        app.startServer();
    }
    
    private void initializeApplication() {
        // Initialize S3 client for file operations
        initializeS3Client();
        
        // FIXED: Reading from S3 instead of hardcoded absolute path
        loadConfiguration();
        
        // FIXED: Writing to S3 instead of hardcoded absolute path
        initializeLogging();
        
        // Initialize database connection with environment-based configuration
        DatabaseService dbService = new DatabaseService();
        dbService.connect();
    }
    
    private void initializeS3Client() {
        try {
            s3Client = S3Client.builder()
                    .region(Region.of(AWS_REGION))
                    .credentialsProvider(DefaultCredentialsProvider.create())
                    .build();
            System.out.println("S3 client initialized for region: " + AWS_REGION);
        } catch (Exception e) {
            System.err.println("Failed to initialize S3 client: " + e.getMessage());
        }
    }
    
    private void loadConfiguration() {
        try {
            // FIXED BLOCKER-1: Using S3 instead of hardcoded absolute file path
            GetObjectRequest getObjectRequest = GetObjectRequest.builder()
                    .bucket(CONFIG_S3_BUCKET)
                    .key(CONFIG_S3_KEY)
                    .build();
            
            InputStream configStream = s3Client.getObject(getObjectRequest);
            Properties props = new Properties();
            props.load(configStream);
            System.out.println("Configuration loaded from S3: s3://" + CONFIG_S3_BUCKET + "/" + CONFIG_S3_KEY);
            configStream.close();
        } catch (Exception e) {
            System.out.println("Warning: Configuration file not found in S3: " + e.getMessage());
            System.out.println("Using default configuration");
        }
    }
    
    private void initializeLogging() {
        try {
            // FIXED BLOCKER-2 & BLOCKER-3: Using S3 for log storage instead of hardcoded absolute path
            String logMessage = "Application started at: " + System.currentTimeMillis();
            
            PutObjectRequest putObjectRequest = PutObjectRequest.builder()
                    .bucket(LOG_S3_BUCKET)
                    .key(LOG_S3_KEY)
                    .build();
            
            s3Client.putObject(putObjectRequest, RequestBody.fromString(logMessage));
            System.out.println("Logging initialized in S3: s3://" + LOG_S3_BUCKET + "/" + LOG_S3_KEY);
        } catch (Exception e) {
            System.err.println("Failed to initialize logging in S3: " + e.getMessage());
        }
    }
    
    private void startServer() {
        try {
            // FIXED BLOCKER-7: Using environment variable for port configuration
            ServerSocket serverSocket = new ServerSocket(SERVER_PORT);
            System.out.println("Server started on port: " + SERVER_PORT);
            System.out.println("Server ready to accept connections...");
            
            // Simulate server running
            Thread.sleep(1000);
            serverSocket.close();
            
        } catch (Exception e) {
            System.err.println("Failed to start server: " + e.getMessage());
        }
    }
}
