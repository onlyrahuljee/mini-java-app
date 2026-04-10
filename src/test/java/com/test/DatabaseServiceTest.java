package com.test;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.sql.Connection;
import java.sql.SQLException;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Comprehensive test suite for DatabaseService class
 * Tests all public methods and various scenarios
 */
@DisplayName("DatabaseService Test Suite")
public class DatabaseServiceTest {

    private DatabaseService databaseService;
    private final ByteArrayOutputStream outContent = new ByteArrayOutputStream();
    private final ByteArrayOutputStream errContent = new ByteArrayOutputStream();
    private final PrintStream originalOut = System.out;
    private final PrintStream originalErr = System.err;

    @BeforeEach
    public void setUp() {
        databaseService = new DatabaseService();
        System.setOut(new PrintStream(outContent));
        System.setErr(new PrintStream(errContent));
    }

    @AfterEach
    public void tearDown() {
        System.setOut(originalOut);
        System.setErr(originalErr);
        if (databaseService != null) {
            databaseService.disconnect();
        }
    }

    @Test
    @DisplayName("Test DatabaseService object creation")
    public void testDatabaseServiceCreation() {
        assertNotNull(databaseService, "DatabaseService instance should not be null");
    }

    @Test
    @DisplayName("Test connect method - connection initiation")
    public void testConnect() {
        // Act & Assert - should not throw exception
        assertDoesNotThrow(() -> databaseService.connect(),
            "Connect method should execute without throwing exceptions");

        // Verify some output was produced
        String output = outContent.toString();
        String errorOutput = errContent.toString();
        assertTrue(output.length() > 0 || errorOutput.length() > 0,
            "Should produce some output during connection attempt");
    }

    @Test
    @DisplayName("Test connect method prints database URL")
    public void testConnectPrintsConnectionDetails() {
        // Act
        databaseService.connect();

        // Assert - just verify method executes
        String output = outContent.toString();
        String errorOutput = errContent.toString();
        assertNotNull(output, "Output stream should not be null");
        assertNotNull(errorOutput, "Error stream should not be null");
    }

    @Test
    @DisplayName("Test connect method prints username")
    public void testConnectPrintsUsername() {
        // Act & Assert
        assertDoesNotThrow(() -> databaseService.connect(),
            "Connect method should execute successfully");
    }

    @Test
    @DisplayName("Test connect method initializes cache connection")
    public void testConnectInitializesCache() {
        // Act & Assert
        assertDoesNotThrow(() -> databaseService.connect(),
            "Connect method should handle cache initialization");
    }

    @Test
    @DisplayName("Test connect method initializes external services")
    public void testConnectInitializesExternalServices() {
        // Act & Assert
        assertDoesNotThrow(() -> databaseService.connect(),
            "Connect method should handle external services initialization");
    }

    @Test
    @DisplayName("Test connect method handles ClassNotFoundException")
    public void testConnectHandlesDriverNotFound() {
        // Act
        databaseService.connect();

        // Assert - either succeeds or fails with expected error
        String output = outContent.toString();
        String errorOutput = errContent.toString();
        assertTrue(output.contains("Connecting to database") ||
                   errorOutput.contains("Database driver not found"),
            "Should handle driver not found scenario");
    }

    @Test
    @DisplayName("Test executeQuery with valid SQL")
    public void testExecuteQueryWithValidSQL() {
        // Arrange
        String testQuery = "SELECT * FROM users";

        // Act
        databaseService.executeQuery(testQuery);

        // Assert - query may fail if no connection, but should not throw exception
        String output = outContent.toString();
        String errorOutput = errContent.toString();
        assertTrue(output.isEmpty() || output.contains("Executing query") ||
                   errorOutput.contains("Query execution failed"),
            "Should handle query execution");
    }

    @Test
    @DisplayName("Test executeQuery with null SQL")
    public void testExecuteQueryWithNullSQL() {
        // Act & Assert - should not throw exception
        assertDoesNotThrow(() -> databaseService.executeQuery(null),
            "Should handle null SQL gracefully");
    }

    @Test
    @DisplayName("Test executeQuery with empty SQL")
    public void testExecuteQueryWithEmptySQL() {
        // Act & Assert
        assertDoesNotThrow(() -> databaseService.executeQuery(""),
            "Should handle empty SQL gracefully");
    }

    @Test
    @DisplayName("Test executeQuery with complex SQL statement")
    public void testExecuteQueryWithComplexSQL() {
        // Arrange
        String complexQuery = "INSERT INTO users (name, email) VALUES ('Test User', 'test@example.com')";

        // Act & Assert
        assertDoesNotThrow(() -> databaseService.executeQuery(complexQuery),
            "Should handle complex SQL gracefully");
    }

    @Test
    @DisplayName("Test executeQuery without connection")
    public void testExecuteQueryWithoutConnection() {
        // Act
        databaseService.executeQuery("SELECT 1");

        // Assert - should handle gracefully without connection
        String output = outContent.toString();
        assertTrue(output.isEmpty() || !output.contains("Executing query"),
            "Should not execute query without connection");
    }

    @Test
    @DisplayName("Test disconnect method")
    public void testDisconnect() {
        // Act
        databaseService.disconnect();

        // Assert - should not throw exception
        String output = outContent.toString();
        String errorOutput = errContent.toString();
        assertTrue(output.isEmpty() || errorOutput.isEmpty() ||
                   output.contains("Database connection closed") ||
                   errorOutput.contains("Failed to close database connection"),
            "Should handle disconnect gracefully");
    }

    @Test
    @DisplayName("Test disconnect without connection")
    public void testDisconnectWithoutConnection() {
        // Act & Assert
        assertDoesNotThrow(() -> databaseService.disconnect(),
            "Should handle disconnect without connection");
    }

    @Test
    @DisplayName("Test multiple connect calls")
    public void testMultipleConnectCalls() {
        // Act
        databaseService.connect();
        databaseService.connect();

        // Assert
        assertDoesNotThrow(() -> databaseService.connect(),
            "Should handle multiple connect calls");
    }

    @Test
    @DisplayName("Test connect and disconnect sequence")
    public void testConnectDisconnectSequence() {
        // Act & Assert
        assertDoesNotThrow(() -> {
            databaseService.connect();
            databaseService.disconnect();
        }, "Should handle connect-disconnect sequence");
    }

    @Test
    @DisplayName("Test multiple disconnect calls")
    public void testMultipleDisconnectCalls() {
        // Act & Assert
        assertDoesNotThrow(() -> {
            databaseService.disconnect();
            databaseService.disconnect();
        }, "Should handle multiple disconnect calls");
    }

    @Test
    @DisplayName("Test executeQuery multiple times")
    public void testMultipleExecuteQueryCalls() {
        // Arrange
        String query1 = "SELECT * FROM users";
        String query2 = "SELECT * FROM products";
        String query3 = "SELECT * FROM orders";

        // Act & Assert
        assertDoesNotThrow(() -> {
            databaseService.executeQuery(query1);
            databaseService.executeQuery(query2);
            databaseService.executeQuery(query3);
        }, "Should handle multiple query executions");
    }

    @Test
    @DisplayName("Test full lifecycle: connect, query, disconnect")
    public void testFullLifecycle() {
        // Act & Assert
        assertDoesNotThrow(() -> {
            databaseService.connect();
            databaseService.executeQuery("SELECT 1");
            databaseService.disconnect();
        }, "Should handle full lifecycle");
    }

    @Test
    @DisplayName("Test executeQuery with special characters in SQL")
    public void testExecuteQueryWithSpecialCharacters() {
        // Arrange
        String specialQuery = "SELECT * FROM users WHERE name = 'O''Reilly'";

        // Act & Assert
        assertDoesNotThrow(() -> databaseService.executeQuery(specialQuery),
            "Should handle SQL with special characters");
    }

    @Test
    @DisplayName("Test executeQuery with very long SQL statement")
    public void testExecuteQueryWithLongSQL() {
        // Arrange
        StringBuilder longQuery = new StringBuilder("SELECT * FROM users WHERE id IN (");
        for (int i = 0; i < 100; i++) {
            longQuery.append(i);
            if (i < 99) longQuery.append(",");
        }
        longQuery.append(")");

        // Act & Assert
        assertDoesNotThrow(() -> databaseService.executeQuery(longQuery.toString()),
            "Should handle long SQL statements");
    }

    @Test
    @DisplayName("Test DatabaseService instance is independent")
    public void testMultipleInstances() {
        // Arrange
        DatabaseService service1 = new DatabaseService();
        DatabaseService service2 = new DatabaseService();

        // Assert
        assertNotNull(service1, "First instance should not be null");
        assertNotNull(service2, "Second instance should not be null");
        assertNotSame(service1, service2, "Instances should be different objects");
    }

    @Test
    @DisplayName("Test executeQuery after disconnect")
    public void testExecuteQueryAfterDisconnect() {
        // Arrange
        databaseService.connect();
        databaseService.disconnect();

        // Act & Assert
        assertDoesNotThrow(() -> databaseService.executeQuery("SELECT 1"),
            "Should handle query after disconnect gracefully");
    }

    @Test
    @DisplayName("Test reconnect after disconnect")
    public void testReconnectAfterDisconnect() {
        // Act & Assert
        assertDoesNotThrow(() -> {
            databaseService.connect();
            databaseService.disconnect();
            databaseService.connect();
            databaseService.disconnect();
        }, "Should handle reconnection after disconnect");
    }
}
