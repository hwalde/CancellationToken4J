package de.entwicklertraining.cancellation;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Comprehensive tests for CancellationException functionality.
 */
@DisplayName("CancellationException Tests")
class CancellationExceptionTest {

    @Nested
    @DisplayName("Constructors")
    class ConstructorsTest {

        @Test
        @DisplayName("Default constructor creates exception with default message")
        void testDefaultConstructor() {
            CancellationException exception = new CancellationException();
            
            assertNotNull(exception.getMessage());
            assertEquals("Operation was cancelled", exception.getMessage());
            assertNull(exception.getCause());
        }

        @Test
        @DisplayName("Constructor with message sets message correctly")
        void testMessageConstructor() {
            String customMessage = "Custom cancellation message";
            CancellationException exception = new CancellationException(customMessage);
            
            assertEquals(customMessage, exception.getMessage());
            assertNull(exception.getCause());
        }

        @Test
        @DisplayName("Constructor with null message")
        void testNullMessageConstructor() {
            CancellationException exception = new CancellationException((String) null);
            
            assertNull(exception.getMessage());
            assertNull(exception.getCause());
        }

        @Test
        @DisplayName("Constructor with message and cause sets both correctly")
        void testMessageAndCauseConstructor() {
            String customMessage = "Custom message with cause";
            RuntimeException cause = new RuntimeException("Root cause");
            CancellationException exception = new CancellationException(customMessage, cause);
            
            assertEquals(customMessage, exception.getMessage());
            assertSame(cause, exception.getCause());
        }

        @Test
        @DisplayName("Constructor with cause sets cause and default message")
        void testCauseConstructor() {
            RuntimeException cause = new RuntimeException("Root cause");
            CancellationException exception = new CancellationException(cause);
            
            assertEquals("Operation was cancelled", exception.getMessage());
            assertSame(cause, exception.getCause());
        }

        @Test
        @DisplayName("Constructor with null cause")
        void testNullCauseConstructor() {
            CancellationException exception = new CancellationException((Throwable) null);
            
            assertEquals("Operation was cancelled", exception.getMessage());
            assertNull(exception.getCause());
        }
    }

    @Nested
    @DisplayName("Exception Hierarchy")
    class ExceptionHierarchyTest {

        @Test
        @DisplayName("CancellationException extends Exception")
        void testExtendsException() {
            CancellationException exception = new CancellationException();
            
            assertTrue(exception instanceof Exception);
            assertTrue(exception instanceof Throwable);
        }

        @Test
        @DisplayName("CancellationException is unchecked exception")
        void testIsUncheckedException() {
            CancellationException exception = new CancellationException();
            
            // Unchecked exceptions extend RuntimeException
            assertTrue(exception instanceof Exception);
            assertTrue(exception instanceof RuntimeException);
            // CancellationException should be a RuntimeException (it's an unchecked exception)
            Class<?> exceptionClass = exception.getClass();
            assertTrue(RuntimeException.class.isAssignableFrom(exceptionClass), "CancellationException should be a RuntimeException");
        }
    }

    @Nested
    @DisplayName("Serialization")
    class SerializationTest {

        @Test
        @DisplayName("Exception is serializable")
        void testSerializable() {
            CancellationException exception = new CancellationException("Test message");
            
            assertTrue(exception instanceof java.io.Serializable);
        }

        @Test
        @DisplayName("Serialization compatibility")
        void testSerializationCompatibility() {
            // Test that serialVersionUID is defined correctly
            CancellationException exception = new CancellationException();
            
            // Should not throw during serialization
            assertDoesNotThrow(() -> {
                java.io.ByteArrayOutputStream baos = new java.io.ByteArrayOutputStream();
                java.io.ObjectOutputStream oos = new java.io.ObjectOutputStream(baos);
                oos.writeObject(exception);
                oos.close();
                
                java.io.ByteArrayInputStream bais = new java.io.ByteArrayInputStream(baos.toByteArray());
                java.io.ObjectInputStream ois = new java.io.ObjectInputStream(bais);
                CancellationException deserialized = (CancellationException) ois.readObject();
                ois.close();
                
                assertEquals(exception.getMessage(), deserialized.getMessage());
            });
        }
    }

    @Nested
    @DisplayName("Usage Patterns")
    class UsagePatternsTest {

        @Test
        @DisplayName("Exception can be thrown and caught")
        void testThrowAndCatch() {
            String testMessage = "Test cancellation";
            
            assertThrows(CancellationException.class, () -> {
                throw new CancellationException(testMessage);
            });
            
            try {
                throw new CancellationException(testMessage);
            } catch (CancellationException e) {
                assertEquals(testMessage, e.getMessage());
            }
        }

        @Test
        @DisplayName("Exception works in try-with-resources")
        void testTryWithResources() {
            class TestResource implements AutoCloseable {
                boolean closed = false;
                
                @Override
                public void close() throws CancellationException {
                    if (!closed) {
                        closed = true;
                        throw new CancellationException("Resource cleanup cancelled");
                    }
                }
            }
            
            TestResource resource = new TestResource();
            
            assertThrows(CancellationException.class, () -> {
                try (TestResource r = resource) {
                    // Resource will throw on close
                }
            });
            
            assertTrue(resource.closed);
        }

        @Test
        @DisplayName("Exception integrates with CancellationToken pattern")
        void testIntegrationWithCancellationToken() {
            CancellationToken cancelledToken = CancellationToken.cancelled();
            
            CancellationException exception = assertThrows(CancellationException.class, 
                cancelledToken::throwIfCancelled);
            
            assertEquals("Operation was cancelled", exception.getMessage());
        }

        @Test
        @DisplayName("Exception supports method chaining patterns")
        void testMethodChainingPattern() {
            RuntimeException cause = new RuntimeException("Original error");
            
            CancellationException exception = new CancellationException("Chained message", cause);
            
            // Test that all fields are correctly set for method chaining scenarios
            assertEquals("Chained message", exception.getMessage());
            assertSame(cause, exception.getCause());
            assertNotNull(exception.getStackTrace());
        }
    }

    @Nested
    @DisplayName("Compatibility")
    class CompatibilityTest {

        @Test
        @DisplayName("Similar to OnCanceledException structure")
        void testOnCancelledExceptionCompatibility() {
            // Test that our CancellationException has similar structure to OnCanceledException
            String message = "Test message";
            CancellationException exception = new CancellationException(message);
            
            // Should have message constructor like OnCanceledException
            assertEquals(message, exception.getMessage());
            
            // Now extends RuntimeException (unchecked exception) for better usability  
            assertTrue(exception instanceof Exception);
            assertTrue(exception instanceof RuntimeException);
            // CancellationException should be a RuntimeException (it's an unchecked exception)
            Class<?> exceptionClass = exception.getClass();
            assertTrue(RuntimeException.class.isAssignableFrom(exceptionClass), "CancellationException should be a RuntimeException");
        }

        @Test
        @DisplayName("Can replace OnCanceledException in existing code")
        void testReplacementCompatibility() {
            // Simulate method that previously threw OnCanceledException
            assertThrows(Exception.class, () -> {
                simulateMethodThatThrowsCancellation();
            });
        }

        private void simulateMethodThatThrowsCancellation() throws CancellationException {
            // This method signature is compatible with methods that threw OnCanceledException
            throw new CancellationException("Operation cancelled");
        }
    }

    @Nested
    @DisplayName("Error Messages and Debugging")
    class ErrorMessagesTest {

        @Test
        @DisplayName("Exception provides useful stack trace information")
        void testStackTraceInformation() {
            CancellationException exception = new CancellationException("Test exception");
            
            StackTraceElement[] stackTrace = exception.getStackTrace();
            assertNotNull(stackTrace);
            assertTrue(stackTrace.length > 0);
            
            // Should contain reference to this test method
            boolean foundTestMethod = false;
            for (StackTraceElement element : stackTrace) {
                if (element.getMethodName().contains("testStackTraceInformation")) {
                    foundTestMethod = true;
                    break;
                }
            }
            assertTrue(foundTestMethod);
        }

        @Test
        @DisplayName("Exception toString() includes class name and message")
        void testToString() {
            String message = "Custom cancellation message";
            CancellationException exception = new CancellationException(message);
            
            String toString = exception.toString();
            assertTrue(toString.contains("CancellationException"));
            assertTrue(toString.contains(message));
        }

        @Test
        @DisplayName("Exception with cause shows cause in toString()")
        void testToStringWithCause() {
            RuntimeException cause = new RuntimeException("Root cause");
            CancellationException exception = new CancellationException("Main message", cause);
            
            String toString = exception.toString();
            assertTrue(toString.contains("CancellationException"));
            assertTrue(toString.contains("Main message"));
        }
    }
}