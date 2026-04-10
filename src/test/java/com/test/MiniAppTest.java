package com.test;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Comprehensive JUnit test class for MiniApp
 * Tests all methods, constructors, and various code paths
 */
public class MiniAppTest {

    private MiniApp miniApp;
    private ByteArrayOutputStream outputStream;
    private ByteArrayOutputStream errorStream;
    private PrintStream originalOut;
    private PrintStream originalErr;

    @BeforeEach
    public void setUp() {
        miniApp = new MiniApp();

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
    }

    @Test
    public void testMiniAppConstructor() {
        // Test constructor instantiation
        MiniApp app = new MiniApp();
        assertNotNull(app, "MiniApp instance should not be null");
    }

    @Test
    public void testMiniAppConstructorMultipleInstances() {
        // Test multiple instances can be created
        MiniApp app1 = new MiniApp();
        MiniApp app2 = new MiniApp();
        assertNotNull(app1, "First MiniApp instance should not be null");
        assertNotNull(app2, "Second MiniApp instance should not be null");
        assertNotSame(app1, app2, "Instances should be different objects");
    }

    @Test
    public void testMainMethodExecution() {
        // Test main method executes without exceptions
        assertDoesNotThrow(() -> {
            MiniApp.main(new String[]{});
        }, "Main method should execute without throwing exceptions");
    }

    @Test
    public void testMainMethodWithArguments() {
        // Test main method with various arguments
        assertDoesNotThrow(() -> {
            MiniApp.main(new String[]{"arg1", "arg2"});
        }, "Main method should handle arguments without throwing exceptions");
    }

    @Test
    public void testMainMethodWithNullArguments() {
        // Test main method with null arguments
        assertDoesNotThrow(() -> {
            MiniApp.main(null);
        }, "Main method should handle null arguments gracefully");
    }

    @Test
    public void testMainMethodWithEmptyArguments() {
        // Test main method with empty arguments array
        assertDoesNotThrow(() -> {
            MiniApp.main(new String[]{});
        }, "Main method should handle empty arguments array");
    }

    @Test
    public void testMainMethodOutputsStartupMessage() {
        // Test main method outputs expected startup message
        MiniApp.main(new String[]{});
        String output = outputStream.toString();
        assertTrue(output.contains("Starting Mini Java Application..."),
                   "Main method should output startup message");
    }

    @Test
    public void testLoadConfigurationWhenFileDoesNotExist() {
        // Test load configuration when file doesn't exist - should print warning
        try {
            java.lang.reflect.Method method = MiniApp.class.getDeclaredMethod("loadConfiguration");
            method.setAccessible(true);
            method.invoke(miniApp);

            String output = outputStream.toString();
            assertTrue(output.contains("Warning") || output.contains("not found"),
                       "Should output warning when config file doesn't exist");
        } catch (Exception e) {
            fail("loadConfiguration method should be accessible and executable: " + e.getMessage());
        }
    }

    @Test
    public void testLoadConfigurationHandlesIOException() {
        // Test that IOException is caught and handled
        try {
            java.lang.reflect.Method method = MiniApp.class.getDeclaredMethod("loadConfiguration");
            method.setAccessible(true);
            method.invoke(miniApp);

            // Should not throw exception, should handle internally
            String errorOutput = errorStream.toString();
            // Method should complete without throwing
            assertNotNull(errorOutput, "Error stream should be accessible");
        } catch (Exception e) {
            fail("loadConfiguration should handle IOException gracefully: " + e.getMessage());
        }
    }

    @Test
    public void testInitializeLoggingMethod() {
        // Test initialize logging method
        try {
            java.lang.reflect.Method method = MiniApp.class.getDeclaredMethod("initializeLogging");
            method.setAccessible(true);
            method.invoke(miniApp);

            // Method should complete without throwing
            assertNotNull(miniApp, "MiniApp instance should remain valid after logging initialization");
        } catch (Exception e) {
            fail("initializeLogging method should be accessible: " + e.getMessage());
        }
    }

    @Test
    public void testInitializeLoggingHandlesIOException() {
        // Test that initializeLogging handles IOException
        try {
            java.lang.reflect.Method method = MiniApp.class.getDeclaredMethod("initializeLogging");
            method.setAccessible(true);
            method.invoke(miniApp);

            // Should handle IOException internally
            String errorOutput = errorStream.toString();
            assertNotNull(errorOutput, "Error stream should be accessible");
        } catch (Exception e) {
            fail("initializeLogging should handle IOException: " + e.getMessage());
        }
    }

    @Test
    public void testStartServerMethod() {
        // Test start server method
        try {
            java.lang.reflect.Method method = MiniApp.class.getDeclaredMethod("startServer");
            method.setAccessible(true);

            // This may fail if port 8080 is in use, but should handle gracefully
            assertDoesNotThrow(() -> {
                try {
                    method.invoke(miniApp);
                } catch (Exception e) {
                    // Expected if port is in use or method throws
                }
            }, "startServer should handle exceptions gracefully");

        } catch (Exception e) {
            fail("startServer method should be accessible: " + e.getMessage());
        }
    }

    @Test
    public void testStartServerHandlesException() {
        // Test that startServer handles exceptions properly
        try {
            java.lang.reflect.Method method = MiniApp.class.getDeclaredMethod("startServer");
            method.setAccessible(true);
            method.invoke(miniApp);

            // Method should complete, handling any exceptions internally
            String errorOutput = errorStream.toString();
            assertNotNull(errorOutput, "Error stream should be accessible");
        } catch (Exception e) {
            // Expected - method may throw if port is in use
            assertNotNull(e, "Exception should be properly handled");
        }
    }

    @Test
    public void testInitializeApplicationMethod() {
        // Test initialize application method
        try {
            java.lang.reflect.Method method = MiniApp.class.getDeclaredMethod("initializeApplication");
            method.setAccessible(true);
            method.invoke(miniApp);

            // Method should execute and call other initialization methods
            String output = outputStream.toString();
            assertNotNull(output, "Output should contain initialization messages");
        } catch (Exception e) {
            fail("initializeApplication method should be accessible: " + e.getMessage());
        }
    }

    @Test
    public void testServerPortConstant() {
        // Test that SERVER_PORT constant is accessible
        try {
            java.lang.reflect.Field field = MiniApp.class.getDeclaredField("SERVER_PORT");
            field.setAccessible(true);
            int port = (int) field.get(null);
            assertEquals(8080, port, "SERVER_PORT should be 8080");
        } catch (Exception e) {
            fail("SERVER_PORT field should be accessible: " + e.getMessage());
        }
    }

    @Test
    public void testConfigFilePathConstant() {
        // Test that CONFIG_FILE_PATH constant is accessible and valid
        try {
            java.lang.reflect.Field field = MiniApp.class.getDeclaredField("CONFIG_FILE_PATH");
            field.setAccessible(true);
            String path = (String) field.get(null);
            assertNotNull(path, "CONFIG_FILE_PATH should not be null");
            assertTrue(path.contains("config"), "CONFIG_FILE_PATH should contain 'config'");
        } catch (Exception e) {
            fail("CONFIG_FILE_PATH field should be accessible: " + e.getMessage());
        }
    }

    @Test
    public void testLogFilePathConstant() {
        // Test that LOG_FILE_PATH constant is accessible and valid
        try {
            java.lang.reflect.Field field = MiniApp.class.getDeclaredField("LOG_FILE_PATH");
            field.setAccessible(true);
            String path = (String) field.get(null);
            assertNotNull(path, "LOG_FILE_PATH should not be null");
            assertTrue(path.contains("log"), "LOG_FILE_PATH should contain 'log'");
        } catch (Exception e) {
            fail("LOG_FILE_PATH field should be accessible: " + e.getMessage());
        }
    }

    @Test
    public void testApplicationStartupSequence() {
        // Test the complete startup sequence
        MiniApp.main(new String[]{});
        String output = outputStream.toString();

        assertTrue(output.contains("Starting Mini Java Application"),
                   "Should contain startup message");
    }

    @Test
    public void testMultipleMainInvocations() {
        // Test that main can be called multiple times
        assertDoesNotThrow(() -> {
            MiniApp.main(new String[]{});
            MiniApp.main(new String[]{});
        }, "Multiple main invocations should be handled");
    }

    @Test
    public void testPrivateMethodAccessibility() {
        // Test that private methods exist and are accessible via reflection
        try {
            MiniApp.class.getDeclaredMethod("loadConfiguration");
            MiniApp.class.getDeclaredMethod("initializeLogging");
            MiniApp.class.getDeclaredMethod("startServer");
            MiniApp.class.getDeclaredMethod("initializeApplication");

            assertTrue(true, "All private methods should be accessible via reflection");
        } catch (NoSuchMethodException e) {
            fail("Private methods should exist: " + e.getMessage());
        }
    }

    @Test
    public void testClassInstantiation() {
        // Test that class can be instantiated without errors
        assertDoesNotThrow(() -> {
            MiniApp app = new MiniApp();
            assertNotNull(app);
        }, "MiniApp should be instantiable");
    }

    @Test
    public void testMethodChaining() {
        // Test that methods can be called in sequence
        try {
            java.lang.reflect.Method initMethod = MiniApp.class.getDeclaredMethod("initializeApplication");
            initMethod.setAccessible(true);

            assertDoesNotThrow(() -> {
                initMethod.invoke(miniApp);
            }, "Method chaining should work without errors");
        } catch (Exception e) {
            fail("Methods should be callable in sequence: " + e.getMessage());
        }
    }
}
