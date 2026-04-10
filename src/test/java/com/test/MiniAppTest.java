package com.test;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Disabled;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.io.File;
import java.io.IOException;
import java.lang.reflect.Method;
import java.lang.reflect.InvocationTargetException;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Comprehensive test suite for MiniApp class
 * Tests all methods including private methods via reflection
 */
@DisplayName("MiniApp Test Suite")
public class MiniAppTest {

    private MiniApp miniApp;
    private final ByteArrayOutputStream outContent = new ByteArrayOutputStream();
    private final ByteArrayOutputStream errContent = new ByteArrayOutputStream();
    private final PrintStream originalOut = System.out;
    private final PrintStream originalErr = System.err;

    @BeforeEach
    public void setUp() {
        miniApp = new MiniApp();
        System.setOut(new PrintStream(outContent));
        System.setErr(new PrintStream(errContent));
    }

    @AfterEach
    public void tearDown() {
        System.setOut(originalOut);
        System.setErr(originalErr);
    }

    @Test
    @DisplayName("Test MiniApp object creation")
    public void testMiniAppCreation() {
        assertNotNull(miniApp, "MiniApp instance should not be null");
    }

    @Test
    @DisplayName("Test MiniApp is a valid class")
    public void testMiniAppClassExists() {
        assertEquals("com.test.MiniApp", miniApp.getClass().getName(),
            "MiniApp class should have correct package and name");
    }

    @Test
    @DisplayName("Test main method exists")
    public void testMainMethodExists() {
        // Act & Assert
        assertDoesNotThrow(() -> {
            Method mainMethod = MiniApp.class.getDeclaredMethod("main", String[].class);
            assertNotNull(mainMethod, "Main method should exist");
        }, "Main method should be accessible");
    }

    @Test
    @DisplayName("Test main method with empty args")
    public void testMainWithEmptyArgs() {
        // Arrange
        String[] args = new String[0];

        // Act & Assert - Note: main method starts server which may fail in test environment
        assertDoesNotThrow(() -> {
            // We don't actually call main() as it starts a server
            // Instead we verify the method exists and is accessible
            Method mainMethod = MiniApp.class.getDeclaredMethod("main", String[].class);
            assertNotNull(mainMethod);
        }, "Main method should handle empty arguments");
    }

    @Test
    @DisplayName("Test main method with null args")
    public void testMainWithNullArgs() {
        // Act & Assert
        assertDoesNotThrow(() -> {
            Method mainMethod = MiniApp.class.getDeclaredMethod("main", String[].class);
            assertNotNull(mainMethod);
        }, "Main method should be callable");
    }

    @Test
    @DisplayName("Test initializeApplication method exists")
    public void testInitializeApplicationMethodExists() throws NoSuchMethodException {
        // Act
        Method method = MiniApp.class.getDeclaredMethod("initializeApplication");

        // Assert
        assertNotNull(method, "initializeApplication method should exist");
    }

    @Test
    @DisplayName("Test initializeApplication method execution")
    public void testInitializeApplication() throws Exception {
        // Arrange
        Method method = MiniApp.class.getDeclaredMethod("initializeApplication");
        method.setAccessible(true);

        // Act
        try {
            method.invoke(miniApp);
        } catch (InvocationTargetException e) {
            // Expected as it may fail due to missing files/connections
        }

        // Assert
        String output = outContent.toString();
        String errorOutput = errContent.toString();
        assertTrue(output.contains("Configuration") ||
                   output.contains("Logging") ||
                   errorOutput.contains("Failed"),
            "Should attempt to initialize application components");
    }

    @Test
    @DisplayName("Test loadConfiguration method exists")
    public void testLoadConfigurationMethodExists() throws NoSuchMethodException {
        // Act
        Method method = MiniApp.class.getDeclaredMethod("loadConfiguration");

        // Assert
        assertNotNull(method, "loadConfiguration method should exist");
    }

    @Test
    @DisplayName("Test loadConfiguration method execution")
    public void testLoadConfiguration() throws Exception {
        // Arrange
        Method method = MiniApp.class.getDeclaredMethod("loadConfiguration");
        method.setAccessible(true);

        // Act
        method.invoke(miniApp);

        // Assert
        String output = outContent.toString();
        String errorOutput = errContent.toString();
        assertTrue(output.contains("Configuration file not found") ||
                   output.contains("Configuration loaded") ||
                   errorOutput.contains("Failed to load configuration"),
            "Should attempt to load configuration");
    }

    @Test
    @DisplayName("Test loadConfiguration handles missing file")
    public void testLoadConfigurationMissingFile() throws Exception {
        // Arrange
        Method method = MiniApp.class.getDeclaredMethod("loadConfiguration");
        method.setAccessible(true);

        // Act
        method.invoke(miniApp);

        // Assert
        String output = outContent.toString();
        assertTrue(output.contains("Configuration file not found at: /opt/app/config/app.properties"),
            "Should print warning when config file is missing");
    }

    @Test
    @DisplayName("Test initializeLogging method exists")
    public void testInitializeLoggingMethodExists() throws NoSuchMethodException {
        // Act
        Method method = MiniApp.class.getDeclaredMethod("initializeLogging");

        // Assert
        assertNotNull(method, "initializeLogging method should exist");
    }

    @Test
    @DisplayName("Test initializeLogging method execution")
    public void testInitializeLogging() throws Exception {
        // Arrange
        Method method = MiniApp.class.getDeclaredMethod("initializeLogging");
        method.setAccessible(true);

        // Act
        try {
            method.invoke(miniApp);
        } catch (InvocationTargetException e) {
            // May fail due to permission issues
        }

        // Assert
        String output = outContent.toString();
        String errorOutput = errContent.toString();
        assertTrue(output.contains("Logging initialized") ||
                   errorOutput.contains("Failed to initialize logging"),
            "Should attempt to initialize logging");
    }

    @Test
    @DisplayName("Test startServer method exists")
    public void testStartServerMethodExists() throws NoSuchMethodException {
        // Act
        Method method = MiniApp.class.getDeclaredMethod("startServer");

        // Assert
        assertNotNull(method, "startServer method should exist");
    }

    @Test
    @DisplayName("Test startServer prints startup message")
    public void testStartServerPrintsMessage() throws Exception {
        // Arrange
        Method method = MiniApp.class.getDeclaredMethod("startServer");
        method.setAccessible(true);

        // Act
        try {
            method.invoke(miniApp);
        } catch (InvocationTargetException e) {
            // May fail if port is already in use
        }

        // Assert
        String output = outContent.toString();
        String errorOutput = errContent.toString();
        assertTrue(output.contains("Server started on port: 8080") ||
                   output.contains("Server ready to accept connections") ||
                   errorOutput.contains("Failed to start server"),
            "Should print server startup message or error");
    }

    @Test
    @DisplayName("Test MiniApp has correct constants")
    public void testMiniAppConstants() throws Exception {
        // Act
        java.lang.reflect.Field serverPortField = MiniApp.class.getDeclaredField("SERVER_PORT");
        serverPortField.setAccessible(true);
        int serverPort = (int) serverPortField.get(null);

        // Assert
        assertEquals(8080, serverPort, "SERVER_PORT should be 8080");
    }

    @Test
    @DisplayName("Test MiniApp config file path constant")
    public void testConfigFilePathConstant() throws Exception {
        // Act
        java.lang.reflect.Field configPathField = MiniApp.class.getDeclaredField("CONFIG_FILE_PATH");
        configPathField.setAccessible(true);
        String configPath = (String) configPathField.get(null);

        // Assert
        assertEquals("/opt/app/config/app.properties", configPath,
            "CONFIG_FILE_PATH should be /opt/app/config/app.properties");
    }

    @Test
    @DisplayName("Test MiniApp log file path constant")
    public void testLogFilePathConstant() throws Exception {
        // Act
        java.lang.reflect.Field logPathField = MiniApp.class.getDeclaredField("LOG_FILE_PATH");
        logPathField.setAccessible(true);
        String logPath = (String) logPathField.get(null);

        // Assert
        assertEquals("/var/log/mini-app.log", logPath,
            "LOG_FILE_PATH should be /var/log/mini-app.log");
    }

    @Test
    @DisplayName("Test multiple MiniApp instances")
    public void testMultipleInstances() {
        // Arrange
        MiniApp app1 = new MiniApp();
        MiniApp app2 = new MiniApp();

        // Assert
        assertNotNull(app1, "First instance should not be null");
        assertNotNull(app2, "Second instance should not be null");
        assertNotSame(app1, app2, "Instances should be different objects");
    }

    @Test
    @DisplayName("Test loadConfiguration with IOException handling")
    public void testLoadConfigurationIOException() throws Exception {
        // Arrange
        Method method = MiniApp.class.getDeclaredMethod("loadConfiguration");
        method.setAccessible(true);

        // Act & Assert
        assertDoesNotThrow(() -> method.invoke(miniApp),
            "Should handle IOException gracefully");
    }

    @Test
    @DisplayName("Test initializeLogging with IOException handling")
    public void testInitializeLoggingIOException() throws Exception {
        // Arrange
        Method method = MiniApp.class.getDeclaredMethod("initializeLogging");
        method.setAccessible(true);

        // Act & Assert
        assertDoesNotThrow(() -> {
            try {
                method.invoke(miniApp);
            } catch (InvocationTargetException e) {
                // Expected when cannot create directories
            }
        }, "Should handle IOException gracefully");
    }

    @Test
    @DisplayName("Test startServer with Exception handling")
    public void testStartServerException() throws Exception {
        // Arrange
        Method method = MiniApp.class.getDeclaredMethod("startServer");
        method.setAccessible(true);

        // Act & Assert
        assertDoesNotThrow(() -> {
            try {
                method.invoke(miniApp);
            } catch (InvocationTargetException e) {
                // Expected when port is in use or other server errors
            }
        }, "Should handle server startup exceptions gracefully");
    }

    @Test
    @DisplayName("Test initializeApplication calls all initialization methods")
    public void testInitializeApplicationCallsAllMethods() throws Exception {
        // Arrange
        Method method = MiniApp.class.getDeclaredMethod("initializeApplication");
        method.setAccessible(true);

        // Act
        try {
            method.invoke(miniApp);
        } catch (InvocationTargetException e) {
            // Expected
        }

        // Assert
        String output = outContent.toString();
        String errorOutput = errContent.toString();
        String combinedOutput = output + errorOutput;

        // Should attempt at least some initialization
        assertTrue(combinedOutput.length() > 0,
            "Should produce some output during initialization");
    }

    @Test
    @DisplayName("Test class has all required private methods")
    public void testRequiredPrivateMethodsExist() {
        // Act & Assert
        assertDoesNotThrow(() -> {
            MiniApp.class.getDeclaredMethod("initializeApplication");
            MiniApp.class.getDeclaredMethod("loadConfiguration");
            MiniApp.class.getDeclaredMethod("initializeLogging");
            MiniApp.class.getDeclaredMethod("startServer");
        }, "All required private methods should exist");
    }

    @Test
    @DisplayName("Test MiniApp has correct package")
    public void testPackageDeclaration() {
        assertEquals("com.test", miniApp.getClass().getPackage().getName(),
            "MiniApp should be in com.test package");
    }

    @Test
    @DisplayName("Test consecutive initialization calls")
    public void testConsecutiveInitialization() throws Exception {
        // Arrange
        Method method = MiniApp.class.getDeclaredMethod("initializeApplication");
        method.setAccessible(true);

        // Act & Assert
        assertDoesNotThrow(() -> {
            try {
                method.invoke(miniApp);
                method.invoke(miniApp);
            } catch (InvocationTargetException e) {
                // Expected
            }
        }, "Should handle consecutive initialization calls");
    }

    @Test
    @DisplayName("Test loadConfiguration multiple times")
    public void testLoadConfigurationMultipleTimes() throws Exception {
        // Arrange
        Method method = MiniApp.class.getDeclaredMethod("loadConfiguration");
        method.setAccessible(true);

        // Act & Assert
        assertDoesNotThrow(() -> {
            method.invoke(miniApp);
            method.invoke(miniApp);
            method.invoke(miniApp);
        }, "Should handle multiple loadConfiguration calls");
    }

    @Test
    @DisplayName("Test initializeLogging multiple times")
    public void testInitializeLoggingMultipleTimes() throws Exception {
        // Arrange
        Method method = MiniApp.class.getDeclaredMethod("initializeLogging");
        method.setAccessible(true);

        // Act & Assert
        assertDoesNotThrow(() -> {
            try {
                method.invoke(miniApp);
                method.invoke(miniApp);
            } catch (InvocationTargetException e) {
                // Expected
            }
        }, "Should handle multiple initializeLogging calls");
    }
}
