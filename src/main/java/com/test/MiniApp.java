package com.test;

import java.io.IOException;
import java.io.InputStream;
import java.net.ServerSocket;
import java.time.Duration;
import java.util.Properties;

import software.amazon.awssdk.core.client.config.ClientOverrideConfiguration;
import software.amazon.awssdk.core.exception.SdkException;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.HeadObjectRequest;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.ssm.SsmClient;
import software.amazon.awssdk.services.ssm.model.GetParametersByPathRequest;
import software.amazon.awssdk.services.ssm.model.GetParametersByPathResponse;
import software.amazon.awssdk.services.ssm.model.Parameter;

/**
 * Mini Java Application with intentional containerization blockers for testing
 */
public class MiniApp {
    
    // The listen port comes from the PORT environment variable (default 8080)
    private static final int SERVER_PORT = portFromEnv("PORT", 8080);
    
    // Config and log files live in Amazon S3: bucket from APP_S3_BUCKET, keys from CONFIG_S3_KEY and LOG_S3_KEY
    private static final String DEFAULT_CONFIG_S3_KEY = "config/app.properties";
    private static final String DEFAULT_LOG_S3_KEY = "logs/mini-app.log";
    
    // Timeouts for the AWS SDK clients
    private static final Duration AWS_API_CALL_TIMEOUT = Duration.ofSeconds(60);
    private static final Duration AWS_API_ATTEMPT_TIMEOUT = Duration.ofSeconds(20);
    
    // Clients are created lazily on first use, inside the old try blocks
    private S3Client s3Client;
    private SsmClient ssmClient;
    
    public static void main(String[] args) {
        System.out.println("Starting Mini Java Application...");
        
        MiniApp app = new MiniApp();
        try {
            app.initializeApplication();
            app.startServer();
        } finally {
            app.closeAwsClients();
        }
    }
    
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
    
    private static ClientOverrideConfiguration clientOverrideConfig() {
        return ClientOverrideConfiguration.builder()
                .apiCallTimeout(AWS_API_CALL_TIMEOUT)
                .apiCallAttemptTimeout(AWS_API_ATTEMPT_TIMEOUT)
                .build();
    }
    
    private S3Client s3() {
        if (s3Client == null) {
            s3Client = S3Client.builder().overrideConfiguration(clientOverrideConfig()).build();
        }
        return s3Client;
    }
    
    private SsmClient ssm() {
        if (ssmClient == null) {
            ssmClient = SsmClient.builder().overrideConfiguration(clientOverrideConfig()).build();
        }
        return ssmClient;
    }
    
    private void closeAwsClients() {
        if (s3Client != null) {
            s3Client.close();
            s3Client = null;
        }
        if (ssmClient != null) {
            ssmClient.close();
            ssmClient = null;
        }
    }
    
    private static String s3Location(String bucket, String key) {
        return "s3://" + (bucket == null ? "(APP_S3_BUCKET not set)" : bucket) + "/" + key;
    }
    
    private boolean s3ObjectExists(String bucket, String key) {
        try {
            s3().headObject(HeadObjectRequest.builder().bucket(bucket).key(key).build());
            return true;
        } catch (NoSuchKeyException e) {
            return false;
        }
    }
    
    private void initializeApplication() {
        // Reading the configuration from S3 and Parameter Store
        loadConfiguration();
        
        // Initializing the log object in S3
        initializeLogging();
        
        // Initialize database connection with hardcoded values
        DatabaseService dbService = new DatabaseService();
        dbService.connect();
    }
    
    /**
     * Loads the configuration properties from AWS Systems Manager Parameter Store
     * (under APP_PARAMETER_PATH, read recursively with decryption).
     */
    private Properties loadParameterStoreProperties() {
        Properties props = new Properties();
        String path = System.getenv("APP_PARAMETER_PATH");
        if (path == null || path.trim().isEmpty()) {
            return props;
        }
        String prefix = path.endsWith("/") ? path : path + "/";
        GetParametersByPathRequest request = GetParametersByPathRequest.builder()
                .path(path)
                .recursive(true)
                .withDecryption(true)
                .build();
        for (GetParametersByPathResponse page : ssm().getParametersByPathPaginator(request)) {
            for (Parameter parameter : page.parameters()) {
                String name = parameter.name();
                String key = name.startsWith(prefix) ? name.substring(prefix.length()) : name;
                props.setProperty(key, parameter.value());
            }
        }
        return props;
    }
    
    private void loadConfiguration() {
        String bucket = System.getenv("APP_S3_BUCKET");
        String configKey = System.getenv().getOrDefault("CONFIG_S3_KEY", DEFAULT_CONFIG_S3_KEY);
        String location = s3Location(bucket, configKey);
        try {
            Properties props = loadParameterStoreProperties();
            if (bucket != null && !bucket.trim().isEmpty() && s3ObjectExists(bucket, configKey)) {
                Properties fromObject = new Properties();
                try (InputStream in = s3().getObject(
                        GetObjectRequest.builder().bucket(bucket).key(configKey).build())) {
                    fromObject.load(in);
                }
                // Parameter Store values take precedence over the values of the S3 object
                fromObject.forEach(props::putIfAbsent);
                System.out.println("Configuration loaded from: " + location);
            } else {
                System.out.println("Warning: Configuration file not found at: " + location);
            }
        } catch (IOException e) {
            System.err.println("Failed to load configuration: " + e.getMessage());
        } catch (SdkException e) {
            System.err.println("Failed to load configuration: " + e.getMessage());
        }
    }
    
    private void initializeLogging() {
        try {
            String bucket = System.getenv("APP_S3_BUCKET");
            if (bucket == null || bucket.trim().isEmpty()) {
                throw new IOException("APP_S3_BUCKET is not set");
            }
            String logKey = System.getenv().getOrDefault("LOG_S3_KEY", DEFAULT_LOG_S3_KEY);
            
            if (!s3ObjectExists(bucket, logKey)) {
                s3().putObject(
                        PutObjectRequest.builder().bucket(bucket).key(logKey).contentType("text/plain").build(),
                        RequestBody.empty());
            }
            
            System.out.println("Logging initialized at: " + s3Location(bucket, logKey));
        } catch (IOException e) {
            System.err.println("Failed to initialize logging: " + e.getMessage());
        } catch (SdkException e) {
            System.err.println("Failed to initialize logging: " + e.getMessage());
        }
    }
    
    private void startServer() {
        try {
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
