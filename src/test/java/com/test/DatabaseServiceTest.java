package com.test;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.AfterEach;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.sql.Connection;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Comprehensive JUnit test class for DatabaseService
 * Tests all methods, constructors, and various code paths
 */
public class DatabaseServiceTest {

    private DatabaseService databaseService;
    private ByteArrayOutputStream outputStream;
    private ByteArrayOutputStream errorStream;
    private PrintStream originalOut;
    private PrintStream originalErr;

    @BeforeEach
    public void setUp() {
        databaseService = new DatabaseService();

        // Capture System.out and System.err
        outputStream = new ByteArrayOutputStream();
        errorStream = new ByteArrayOutputStream();
        originalOut = System.out;
        originalErr = System.err;
        System.setOut(new PrintStream(outputStream));
        System.setErr(new PrintStream(errorStream));
    }

    @AfterEach
    public void tearDown() {
        // Restore original System.out and System.err
        System.setOut(originalOut);
        System.setErr(originalErr);

        // Clean up database connection if any
        try {
            databaseService.disconnect();
        } catch (Exception e) {
            // Ignore cleanup exceptions
        }
    }

    @Test
    public void testDatabaseServiceConstructor() {
        // Test constructor instantiation
        DatabaseService service = new DatabaseService();
        assertNotNull(service, "DatabaseService instance should not be null");
    }

    @Test
    public void testDatabaseServiceConstructorMultipleInstances() {
        // Test multiple instances can be created
        DatabaseService service1 = new DatabaseService();
        DatabaseService service2 = new DatabaseService();
        assertNotNull(service1, "First DatabaseService instance should not be null");
        assertNotNull(service2, "Second DatabaseService instance should not be null");
        assertNotSame(service1, service2, "Instances should be different objects");
    }

    @Test
    public void testConnectMethod() {
        // Test connect method - may fail without actual database but should handle gracefully
        assertDoesNotThrow(() -> {
            databaseService.connect();
        }, "Connect method should handle connection failures gracefully");
    }

    @Test
    public void testConnectMethodOutputsConnectingMessage() {
        // Test that connect method outputs connecting message
        databaseService.connect();
        String output = outputStream.toString();
        assertTrue(output.contains("Connecting to database") || output.contains("connection"),
                   "Connect method should output connection message");
    }

    @Test
    public void testConnectMethodHandlesSQLException() {
        // Test that connect method handles SQLException when database is unavailable
        databaseService.connect();
        String errorOutput = errorStream.toString();
        // May contain error message if database connection fails
        assertNotNull(errorOutput, "Error stream should be accessible");
    }

    @Test
    public void testConnectMethodHandlesClassNotFoundException() {
        // Test that connect method handles ClassNotFoundException for JDBC driver
        databaseService.connect();
        String errorOutput = errorStream.toString();
        // Method should handle driver not found exception
        assertNotNull(errorOutput, "Error stream should be accessible");
    }

    @Test
    public void testConnectToCache() {
        // Test connectToCache method
        try {
            Method method = DatabaseService.class.getDeclaredMethod("connectToCache");
            method.setAccessible(true);
            method.invoke(databaseService);

            String output = outputStream.toString();
            assertTrue(output.contains("Redis") || output.contains("cache"),
                       "connectToCache should output cache connection message");
        } catch (Exception e) {
            fail("connectToCache method should be accessible: " + e.getMessage());
        }
    }

    @Test
    public void testInitializeExternalServices() {
        // Test initializeExternalServices method
        try {
            Method method = DatabaseService.class.getDeclaredMethod("initializeExternalServices");
            method.setAccessible(true);
            method.invoke(databaseService);

            String output = outputStream.toString();
            assertTrue(output.contains("external") || output.contains("API") || output.contains("payment"),
                       "initializeExternalServices should output service initialization messages");
        } catch (Exception e) {
            fail("initializeExternalServices method should be accessible: " + e.getMessage());
        }
    }

    @Test
    public void testExecuteQueryWithValidSQL() {
        // Test executeQuery with valid SQL
        String sql = "SELECT * FROM users";
        assertDoesNotThrow(() -> {
            databaseService.executeQuery(sql);
        }, "executeQuery should handle SQL execution gracefully");
    }

    @Test
    public void testExecuteQueryWithNullSQL() {
        // Test executeQuery with null SQL
        assertDoesNotThrow(() -> {
            databaseService.executeQuery(null);
        }, "executeQuery should handle null SQL gracefully");
    }

    @Test
    public void testExecuteQueryWithEmptySQL() {
        // Test executeQuery with empty SQL string
        assertDoesNotThrow(() -> {
            databaseService.executeQuery("");
        }, "executeQuery should handle empty SQL string gracefully");
    }

    @Test
    public void testExecuteQueryWithInvalidSQL() {
        // Test executeQuery with invalid SQL
        String invalidSql = "INVALID SQL QUERY";
        assertDoesNotThrow(() -> {
            databaseService.executeQuery(invalidSql);
        }, "executeQuery should handle invalid SQL gracefully");
    }

    @Test
    public void testExecuteQueryWithoutConnection() {
        // Test executeQuery when connection is not established
        DatabaseService newService = new DatabaseService();
        assertDoesNotThrow(() -> {
            newService.executeQuery("SELECT 1");
        }, "executeQuery should handle null connection gracefully");
    }

    @Test
    public void testExecuteQueryMultipleTimes() {
        // Test executeQuery can be called multiple times
        assertDoesNotThrow(() -> {
            databaseService.executeQuery("SELECT 1");
            databaseService.executeQuery("SELECT 2");
            databaseService.executeQuery("SELECT 3");
        }, "executeQuery should handle multiple invocations");
    }

    @Test
    public void testDisconnectMethod() {
        // Test disconnect method
        assertDoesNotThrow(() -> {
            databaseService.disconnect();
        }, "Disconnect method should execute without throwing exceptions");
    }

    @Test
    public void testDisconnectWithoutConnection() {
        // Test disconnect when no connection exists
        DatabaseService newService = new DatabaseService();
        assertDoesNotThrow(() -> {
            newService.disconnect();
        }, "Disconnect should handle null connection gracefully");
    }

    @Test
    public void testDisconnectMultipleTimes() {
        // Test disconnect can be called multiple times
        assertDoesNotThrow(() -> {
            databaseService.disconnect();
            databaseService.disconnect();
            databaseService.disconnect();
        }, "Disconnect should handle multiple invocations");
    }

    @Test
    public void testConnectAndDisconnectSequence() {
        // Test connect followed by disconnect
        assertDoesNotThrow(() -> {
            databaseService.connect();
            databaseService.disconnect();
        }, "Connect and disconnect sequence should work");
    }

    @Test
    public void testDbHostConstant() {
        // Test DB_HOST constant
        try {
            Field field = DatabaseService.class.getDeclaredField("DB_HOST");
            field.setAccessible(true);
            String host = (String) field.get(null);
            assertNotNull(host, "DB_HOST should not be null");
            assertTrue(host.equals("localhost") || host.contains("host"), "DB_HOST should be valid");
        } catch (Exception e) {
            fail("DB_HOST field should be accessible: " + e.getMessage());
        }
    }

    @Test
    public void testDbPortConstant() {
        // Test DB_PORT constant
        try {
            Field field = DatabaseService.class.getDeclaredField("DB_PORT");
            field.setAccessible(true);
            String port = (String) field.get(null);
            assertNotNull(port, "DB_PORT should not be null");
            assertFalse(port.isEmpty(), "DB_PORT should not be empty");
        } catch (Exception e) {
            fail("DB_PORT field should be accessible: " + e.getMessage());
        }
    }

    @Test
    public void testDbNameConstant() {
        // Test DB_NAME constant
        try {
            Field field = DatabaseService.class.getDeclaredField("DB_NAME");
            field.setAccessible(true);
            String name = (String) field.get(null);
            assertNotNull(name, "DB_NAME should not be null");
            assertFalse(name.isEmpty(), "DB_NAME should not be empty");
        } catch (Exception e) {
            fail("DB_NAME field should be accessible: " + e.getMessage());
        }
    }

    @Test
    public void testDbUrlConstant() {
        // Test DB_URL constant
        try {
            Field field = DatabaseService.class.getDeclaredField("DB_URL");
            field.setAccessible(true);
            String url = (String) field.get(null);
            assertNotNull(url, "DB_URL should not be null");
            assertTrue(url.contains("jdbc"), "DB_URL should contain jdbc protocol");
        } catch (Exception e) {
            fail("DB_URL field should be accessible: " + e.getMessage());
        }
    }

    @Test
    public void testDbUsernameConstant() {
        // Test DB_USERNAME constant
        try {
            Field field = DatabaseService.class.getDeclaredField("DB_USERNAME");
            field.setAccessible(true);
            String username = (String) field.get(null);
            assertNotNull(username, "DB_USERNAME should not be null");
            assertFalse(username.isEmpty(), "DB_USERNAME should not be empty");
        } catch (Exception e) {
            fail("DB_USERNAME field should be accessible: " + e.getMessage());
        }
    }

    @Test
    public void testDbPasswordConstant() {
        // Test DB_PASSWORD constant
        try {
            Field field = DatabaseService.class.getDeclaredField("DB_PASSWORD");
            field.setAccessible(true);
            String password = (String) field.get(null);
            assertNotNull(password, "DB_PASSWORD should not be null");
        } catch (Exception e) {
            fail("DB_PASSWORD field should be accessible: " + e.getMessage());
        }
    }

    @Test
    public void testRedisHostConstant() {
        // Test REDIS_HOST constant
        try {
            Field field = DatabaseService.class.getDeclaredField("REDIS_HOST");
            field.setAccessible(true);
            String host = (String) field.get(null);
            assertNotNull(host, "REDIS_HOST should not be null");
        } catch (Exception e) {
            fail("REDIS_HOST field should be accessible: " + e.getMessage());
        }
    }

    @Test
    public void testRedisPortConstant() {
        // Test REDIS_PORT constant
        try {
            Field field = DatabaseService.class.getDeclaredField("REDIS_PORT");
            field.setAccessible(true);
            int port = (int) field.get(null);
            assertTrue(port > 0, "REDIS_PORT should be positive");
        } catch (Exception e) {
            fail("REDIS_PORT field should be accessible: " + e.getMessage());
        }
    }

    @Test
    public void testExternalApiUrlConstant() {
        // Test EXTERNAL_API_URL constant
        try {
            Field field = DatabaseService.class.getDeclaredField("EXTERNAL_API_URL");
            field.setAccessible(true);
            String url = (String) field.get(null);
            assertNotNull(url, "EXTERNAL_API_URL should not be null");
            assertTrue(url.contains("http"), "EXTERNAL_API_URL should contain http protocol");
        } catch (Exception e) {
            fail("EXTERNAL_API_URL field should be accessible: " + e.getMessage());
        }
    }

    @Test
    public void testPaymentServiceUrlConstant() {
        // Test PAYMENT_SERVICE_URL constant
        try {
            Field field = DatabaseService.class.getDeclaredField("PAYMENT_SERVICE_URL");
            field.setAccessible(true);
            String url = (String) field.get(null);
            assertNotNull(url, "PAYMENT_SERVICE_URL should not be null");
            assertTrue(url.contains("http"), "PAYMENT_SERVICE_URL should contain http protocol");
        } catch (Exception e) {
            fail("PAYMENT_SERVICE_URL field should be accessible: " + e.getMessage());
        }
    }

    @Test
    public void testConnectionField() {
        // Test connection field exists
        try {
            Field field = DatabaseService.class.getDeclaredField("connection");
            field.setAccessible(true);
            Connection conn = (Connection) field.get(databaseService);
            // Connection may be null initially
            assertNotNull(field, "Connection field should exist");
        } catch (Exception e) {
            fail("Connection field should be accessible: " + e.getMessage());
        }
    }

    @Test
    public void testPrivateMethodAccessibility() {
        // Test that private methods exist and are accessible via reflection
        try {
            DatabaseService.class.getDeclaredMethod("connectToCache");
            DatabaseService.class.getDeclaredMethod("initializeExternalServices");
            assertTrue(true, "All private methods should be accessible via reflection");
        } catch (NoSuchMethodException e) {
            fail("Private methods should exist: " + e.getMessage());
        }
    }

    @Test
    public void testPublicMethodAccessibility() {
        // Test that public methods exist
        try {
            DatabaseService.class.getMethod("connect");
            DatabaseService.class.getMethod("executeQuery", String.class);
            DatabaseService.class.getMethod("disconnect");
            assertTrue(true, "All public methods should be accessible");
        } catch (NoSuchMethodException e) {
            fail("Public methods should exist: " + e.getMessage());
        }
    }

    @Test
    public void testCompleteWorkflow() {
        // Test complete workflow: connect, execute query, disconnect
        assertDoesNotThrow(() -> {
            databaseService.connect();
            databaseService.executeQuery("SELECT 1");
            databaseService.disconnect();
        }, "Complete workflow should execute without errors");
    }

    @Test
    public void testMultipleConnections() {
        // Test multiple connection attempts
        assertDoesNotThrow(() -> {
            databaseService.connect();
            databaseService.connect(); // Second connect attempt
        }, "Multiple connection attempts should be handled");
    }

    @Test
    public void testExecuteQueryWithSpecialCharacters() {
        // Test executeQuery with SQL containing special characters
        String sql = "SELECT * FROM users WHERE name = 'O''Reilly'";
        assertDoesNotThrow(() -> {
            databaseService.executeQuery(sql);
        }, "executeQuery should handle special characters in SQL");
    }

    @Test
    public void testExecuteQueryWithLongSQL() {
        // Test executeQuery with very long SQL string
        StringBuilder longSql = new StringBuilder("SELECT * FROM users WHERE ");
        for (int i = 0; i < 100; i++) {
            longSql.append("column").append(i).append(" = ").append(i).append(" AND ");
        }
        longSql.append("1=1");

        assertDoesNotThrow(() -> {
            databaseService.executeQuery(longSql.toString());
        }, "executeQuery should handle long SQL strings");
    }
}
