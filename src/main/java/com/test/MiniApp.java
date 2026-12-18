package com.test;

import java.io.IOException;
import java.net.ServerSocket;
import java.util.Properties;

import software.amazon.awssdk.core.exception.SdkException;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.HeadObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.ssm.SsmClient;
import software.amazon.awssdk.services.ssm.model.GetParametersByPathRequest;
import software.amazon.awssdk.services.ssm.model.GetParametersByPathResponse;
import software.amazon.awssdk.services.ssm.model.Parameter;

/**
 * Mini Java Application with intentional containerization blockers for testing
 */
public class MiniApp {

    // BLOCKER: Hardcoded port number
    private static final int SERVER_PORT = 8080;

    // S3 object key the log file is stored under
    private static final String LOG_S3_KEY = "logs/mini-app.log";

    private SsmClient ssmClient;
    private S3Client s3Client;

    public static void main(String[] args) {
        System.out.println("Starting Mini Java Application...");

        MiniApp app = new MiniApp();
        app.initializeApplication();
        app.startServer();
    }

    private void initializeApplication() {
        // Reads configuration from AWS Systems Manager Parameter Store
        loadConfiguration();

        // Writes the log file to Amazon S3
        initializeLogging();

        // Initialize database connection with hardcoded values
        DatabaseService dbService = new DatabaseService();
        dbService.connect();
    }

    private void loadConfiguration() {
        try {
            // Configuration is externalized to AWS Systems Manager Parameter Store
            String paramPath = System.getenv("APP_PARAMETER_PATH");
            if (paramPath == null || paramPath.isEmpty()) {
                throw new IOException("APP_PARAMETER_PATH is not set");
            }

            if (ssmClient == null) {
                ssmClient = SsmClient.create();
            }

            String prefix = paramPath.endsWith("/") ? paramPath : paramPath + "/";
            Properties props = new Properties();
            String nextToken = null;
            do {
                GetParametersByPathRequest request = GetParametersByPathRequest.builder()
                        .path(paramPath)
                        .recursive(true)
                        .withDecryption(true)
                        .nextToken(nextToken)
                        .build();
                GetParametersByPathResponse response = ssmClient.getParametersByPath(request);

                for (Parameter parameter : response.parameters()) {
                    String parameterName = parameter.name();
                    String key = parameterName.startsWith(prefix)
                            ? parameterName.substring(prefix.length())
                            : parameterName;
                    props.setProperty(key, parameter.value());
                }

                nextToken = response.nextToken();
            } while (nextToken != null);

            if (props.isEmpty()) {
                System.out.println("Warning: Configuration not found at: " + paramPath);
            } else {
                System.out.println("Configuration loaded from: " + paramPath);
            }
        } catch (SdkException | IOException e) {
            System.err.println("Failed to load configuration: " + e.getMessage());
        }
    }

    private void initializeLogging() {
        try {
            // The log file lives in Amazon S3 instead of a local /var/log path
            String bucket = System.getenv("LOG_S3_BUCKET");
            if (bucket == null || bucket.isEmpty()) {
                throw new IOException("LOG_S3_BUCKET is not set");
            }

            if (s3Client == null) {
                s3Client = S3Client.create();
            }

            boolean logExists = false;
            try {
                s3Client.headObject(HeadObjectRequest.builder().bucket(bucket).key(LOG_S3_KEY).build());
                logExists = true;
            } catch (SdkException e) {
                logExists = false;
            }

            if (!logExists) {
                s3Client.putObject(PutObjectRequest.builder()
                                .bucket(bucket)
                                .key(LOG_S3_KEY)
                                .build(),
                        RequestBody.fromBytes(new byte[0]));
            }

            System.out.println("Logging initialized at: s3://" + bucket + "/" + LOG_S3_KEY);
        } catch (SdkException | IOException e) {
            System.err.println("Failed to initialize logging: " + e.getMessage());
        }
    }

    private void startServer() {
        try {
            // BLOCKER: Hardcoded port number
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
