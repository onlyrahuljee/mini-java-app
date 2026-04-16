package com.test;

import com.azure.identity.DefaultAzureCredentialBuilder;
import com.azure.storage.blob.BlobClient;
import com.azure.storage.blob.BlobContainerClient;
import com.azure.storage.blob.BlobServiceClient;
import com.azure.storage.blob.BlobServiceClientBuilder;
import reactor.core.publisher.Mono;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.ServerSocket;
import java.nio.charset.StandardCharsets;
import java.util.Properties;

/**
 * Mini Java Application - Cloud-ready version with Azure integration
 */
public class MiniApp {
    
    // Cloud-ready: Port from environment variable with fallback
    private static final int SERVER_PORT = Integer.parseInt(
        System.getenv().getOrDefault("SERVER_PORT", "8080")
    );
    
    // Cloud-ready: Azure Blob Storage configuration from environment
    private static final String AZURE_STORAGE_CONNECTION_STRING = 
        System.getenv().getOrDefault("AZURE_STORAGE_CONNECTION_STRING", "");
    private static final String BLOB_CONTAINER_NAME = 
        System.getenv().getOrDefault("BLOB_CONTAINER_NAME", "app-config");
    private static final String CONFIG_BLOB_NAME = 
        System.getenv().getOrDefault("CONFIG_BLOB_NAME", "app.properties");
    private static final String LOG_BLOB_NAME = 
        System.getenv().getOrDefault("LOG_BLOB_NAME", "app.log");
    
    private BlobServiceClient blobServiceClient;
    private BlobContainerClient containerClient;
    
    public static void main(String[] args) {
        System.out.println("Starting Mini Java Application (Cloud-Ready)...");
        
        MiniApp app = new MiniApp();
        app.initializeApplication();
        app.startServer();
    }
    
    private void initializeApplication() {
        // Initialize Azure Blob Storage client
        initializeBlobStorage();
        
        // Cloud-ready: Load configuration from Azure Blob Storage
        loadConfiguration();
        
        // Cloud-ready: Initialize logging to Azure Blob Storage
        initializeLogging();
        
        // Initialize database connection with cloud-ready configuration
        DatabaseService dbService = new DatabaseService();
        dbService.connect();
    }
    
    private void initializeBlobStorage() {
        try {
            if (AZURE_STORAGE_CONNECTION_STRING.isEmpty()) {
                System.out.println("Warning: AZURE_STORAGE_CONNECTION_STRING not set, using DefaultAzureCredential");
                // Use Managed Identity for authentication
                String storageAccountUrl = System.getenv().getOrDefault(
                    "AZURE_STORAGE_ACCOUNT_URL", 
                    "https://yourstorageaccount.blob.core.windows.net"
                );
                blobServiceClient = new BlobServiceClientBuilder()
                    .endpoint(storageAccountUrl)
                    .credential(new DefaultAzureCredentialBuilder().build())
                    .buildClient();
            } else {
                blobServiceClient = new BlobServiceClientBuilder()
                    .connectionString(AZURE_STORAGE_CONNECTION_STRING)
                    .buildClient();
            }
            
            containerClient = blobServiceClient.getBlobContainerClient(BLOB_CONTAINER_NAME);
            
            // Create container if it doesn't exist
            if (!containerClient.exists()) {
                containerClient.create();
                System.out.println("Created blob container: " + BLOB_CONTAINER_NAME);
            }
        } catch (Exception e) {
            System.err.println("Failed to initialize Azure Blob Storage: " + e.getMessage());
        }
    }
    
    private void loadConfiguration() {
        // Cloud-ready: Load configuration from Azure Blob Storage using reactive pattern
        Mono.fromCallable(() -> {
            try {
                if (containerClient != null) {
                    BlobClient blobClient = containerClient.getBlobClient(CONFIG_BLOB_NAME);
                    if (blobClient.exists()) {
                        Properties props = new Properties();
                        try (InputStream inputStream = blobClient.openInputStream()) {
                            props.load(inputStream);
                        }
                        System.out.println("Configuration loaded from Azure Blob Storage: " + CONFIG_BLOB_NAME);
                        return props;
                    } else {
                        System.out.println("Warning: Configuration blob not found: " + CONFIG_BLOB_NAME);
                    }
                }
            } catch (Exception e) {
                System.err.println("Failed to load configuration from Azure Blob Storage: " + e.getMessage());
            }
            return null;
        }).subscribe();
    }
    
    private void initializeLogging() {
        try {
            if (containerClient != null) {
                // Cloud-ready: Initialize logging to Azure Blob Storage
                BlobClient logBlobClient = containerClient.getBlobClient(LOG_BLOB_NAME);
                
                String initialLogMessage = "Application started at: " + 
                    java.time.Instant.now().toString() + "\n";
                
                byte[] logData = initialLogMessage.getBytes(StandardCharsets.UTF_8);
                
                if (!logBlobClient.exists()) {
                    logBlobClient.upload(new ByteArrayInputStream(logData), logData.length);
                    System.out.println("Logging initialized in Azure Blob Storage: " + LOG_BLOB_NAME);
                } else {
                    // Append to existing log (simplified - in production use append blob)
                    System.out.println("Log blob already exists: " + LOG_BLOB_NAME);
                }
            }
        } catch (Exception e) {
            System.err.println("Failed to initialize logging in Azure Blob Storage: " + e.getMessage());
        }
    }
    
    private void startServer() {
        try {
            // Cloud-ready: Use port from environment variable
            ServerSocket serverSocket = new ServerSocket(SERVER_PORT);
            System.out.println("Server started on port: " + SERVER_PORT + " (from environment)");
            System.out.println("Server ready to accept connections...");
            
            // Simulate server running
            Thread.sleep(1000);
            serverSocket.close();
            
        } catch (Exception e) {
            System.err.println("Failed to start server: " + e.getMessage());
        }
    }
}
