package de.entwicklertraining.cancellation;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.BeforeEach;

import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Comprehensive tests for CancellationTokenSource functionality.
 */
@DisplayName("CancellationTokenSource Tests")
class CancellationTokenSourceTest {

    @Nested
    @DisplayName("Creation and Basic Operations")
    class CreationAndBasicOperationsTest {

        @Test
        @DisplayName("create() returns new source with non-cancelled token")
        void testCreateBasic() {
            CancellationTokenSource source = CancellationTokenSource.create();
            CancellationToken token = source.getToken();
            
            assertNotNull(source);
            assertNotNull(token);
            assertFalse(source.isCancelled());
            assertFalse(token.isCancelled());
            assertFalse(source.isClosed());
        }

        @Test
        @DisplayName("create(Duration) schedules cancellation after delay")
        void testCreateWithDuration() throws InterruptedException {
            Duration delay = Duration.ofMillis(100);
            CancellationTokenSource source = CancellationTokenSource.create(delay);
            CancellationToken token = source.getToken();
            
            assertFalse(token.isCancelled());
            
            // Wait for cancellation to occur
            Thread.sleep(150);
            assertTrue(token.isCancelled());
        }

        @Test
        @DisplayName("create(Duration) with null duration throws exception")
        void testCreateWithNullDuration() {
            assertThrows(IllegalArgumentException.class, () -> CancellationTokenSource.create(null));
        }

        @Test
        @DisplayName("create(Duration) with negative duration throws exception")
        void testCreateWithNegativeDuration() {
            assertThrows(IllegalArgumentException.class, () -> CancellationTokenSource.create(Duration.ofMillis(-1)));
        }

        @Test
        @DisplayName("Multiple getToken() calls return same token")
        void testMultipleGetTokenCalls() {
            CancellationTokenSource source = CancellationTokenSource.create();
            CancellationToken token1 = source.getToken();
            CancellationToken token2 = source.getToken();
            
            assertSame(token1, token2);
        }
    }

    @Nested
    @DisplayName("Cancellation Operations")
    class CancellationOperationsTest {

        private CancellationTokenSource source;
        private CancellationToken token;

        @BeforeEach
        void setUp() {
            source = CancellationTokenSource.create();
            token = source.getToken();
        }

        @Test
        @DisplayName("cancel() changes token state to cancelled")
        void testCancel() {
            assertFalse(token.isCancelled());
            
            boolean result = source.cancel();
            
            assertTrue(result);
            assertTrue(token.isCancelled());
            assertTrue(source.isCancelled());
        }

        @Test
        @DisplayName("Multiple cancel() calls return false after first")
        void testMultipleCancelCalls() {
            assertTrue(source.cancel());
            assertFalse(source.cancel());
            assertFalse(source.cancel());
        }

        @Test
        @DisplayName("cancel() triggers token listeners")
        void testCancelTriggersListeners() {
            AtomicBoolean listenerCalled = new AtomicBoolean(false);
            token.onCancelled(t -> listenerCalled.set(true));
            
            source.cancel();
            
            assertTrue(listenerCalled.get());
        }

        @Test
        @DisplayName("cancel() triggers multiple listeners")
        void testCancelTriggersMultipleListeners() {
            AtomicInteger listenerCount = new AtomicInteger(0);
            
            token.onCancelled(t -> listenerCount.incrementAndGet());
            token.onCancelled(t -> listenerCount.incrementAndGet());
            token.onCancelled(t -> listenerCount.incrementAndGet());
            
            source.cancel();
            
            assertEquals(3, listenerCount.get());
        }
    }

    @Nested
    @DisplayName("Delayed Cancellation")
    class DelayedCancellationTest {

        @Test
        @DisplayName("cancelAfter() schedules cancellation")
        void testCancelAfter() throws InterruptedException {
            CancellationTokenSource source = CancellationTokenSource.create();
            CancellationToken token = source.getToken();
            
            source.cancelAfter(Duration.ofMillis(50));
            assertFalse(token.isCancelled());
            
            Thread.sleep(100);
            assertTrue(token.isCancelled());
        }

        @Test
        @DisplayName("cancelAfter() with null duration throws exception")
        void testCancelAfterNullDuration() {
            CancellationTokenSource source = CancellationTokenSource.create();
            assertThrows(IllegalArgumentException.class, () -> source.cancelAfter(null));
        }

        @Test
        @DisplayName("cancelAfter() with negative duration throws exception")
        void testCancelAfterNegativeDuration() {
            CancellationTokenSource source = CancellationTokenSource.create();
            assertThrows(IllegalArgumentException.class, () -> source.cancelAfter(Duration.ofMillis(-1)));
        }

        @Test
        @DisplayName("cancelAfter() on already cancelled token has no effect")
        void testCancelAfterAlreadyCancelled() {
            CancellationTokenSource source = CancellationTokenSource.create();
            source.cancel();
            
            // Should not throw or cause issues
            assertDoesNotThrow(() -> source.cancelAfter(Duration.ofMillis(100)));
        }

        @Test
        @DisplayName("Multiple cancelAfter() calls replace previous schedule")
        void testMultipleCancelAfterCalls() throws InterruptedException {
            CancellationTokenSource source = CancellationTokenSource.create();
            CancellationToken token = source.getToken();
            
            // Schedule for 200ms
            source.cancelAfter(Duration.ofMillis(200));
            
            // Wait a bit, then reschedule for 50ms
            Thread.sleep(50);
            source.cancelAfter(Duration.ofMillis(50));
            
            // Should be cancelled after 50ms from the second schedule
            Thread.sleep(100);
            assertTrue(token.isCancelled());
        }

        @Test
        @DisplayName("Immediate cancel() cancels scheduled cancellation")
        void testImmediateCancelCancelsScheduled() throws InterruptedException {
            CancellationTokenSource source = CancellationTokenSource.create();
            CancellationToken token = source.getToken();
            
            source.cancelAfter(Duration.ofMillis(100));
            
            // Cancel immediately
            source.cancel();
            assertTrue(token.isCancelled());
            
            // Wait to ensure scheduled cancellation doesn't interfere
            Thread.sleep(150);
            assertTrue(token.isCancelled()); // Should still be cancelled
        }
    }

    @Nested
    @DisplayName("Utility Factory Methods")
    class UtilityFactoryMethodsTest {

        @Test
        @DisplayName("createWithTimeout() schedules cancellation at specific time")
        void testCreateWithTimeout() throws InterruptedException {
            Instant cancelAt = Instant.now().plusMillis(100);
            CancellationTokenSource source = CancellationTokenSource.createWithTimeout(cancelAt);
            CancellationToken token = source.getToken();
            
            assertFalse(token.isCancelled());
            
            Thread.sleep(150);
            assertTrue(token.isCancelled());
        }

        @Test
        @DisplayName("createWithTimeout() with null instant throws exception")
        void testCreateWithTimeoutNull() {
            assertThrows(IllegalArgumentException.class, () -> CancellationTokenSource.createWithTimeout(null));
        }

        @Test
        @DisplayName("createWithTimeout() with past time throws exception")
        void testCreateWithTimeoutPast() {
            Instant pastTime = Instant.now().minusSeconds(1);
            assertThrows(IllegalArgumentException.class, () -> CancellationTokenSource.createWithTimeout(pastTime));
        }

        @Test
        @DisplayName("createWithTimeoutMs() creates source with timeout")
        void testCreateWithTimeoutMs() throws InterruptedException {
            CancellationTokenSource source = CancellationTokenSource.createWithTimeoutMs(100);
            CancellationToken token = source.getToken();
            
            assertFalse(token.isCancelled());
            
            Thread.sleep(150);
            assertTrue(token.isCancelled());
        }

        @Test
        @DisplayName("createWithTimeoutMs() with negative timeout throws exception")
        void testCreateWithTimeoutMsNegative() {
            assertThrows(IllegalArgumentException.class, () -> CancellationTokenSource.createWithTimeoutMs(-1));
        }

        @Test
        @DisplayName("createWithTimeoutMs() with zero timeout")
        void testCreateWithTimeoutMsZero() throws InterruptedException {
            CancellationTokenSource source = CancellationTokenSource.createWithTimeoutMs(0);
            CancellationToken token = source.getToken();
            
            // Should be cancelled almost immediately
            Thread.sleep(50);
            assertTrue(token.isCancelled());
        }
    }

    @Nested
    @DisplayName("Resource Management")
    class ResourceManagementTest {

        @Test
        @DisplayName("close() marks source as closed")
        void testClose() {
            CancellationTokenSource source = CancellationTokenSource.create();
            assertFalse(source.isClosed());
            
            source.close();
            assertTrue(source.isClosed());
        }

        @Test
        @DisplayName("Operations on closed source throw exception")
        void testOperationsOnClosedSource() {
            CancellationTokenSource source = CancellationTokenSource.create();
            source.close();
            
            assertThrows(IllegalStateException.class, source::getToken);
            assertThrows(IllegalStateException.class, source::cancel);
            assertThrows(IllegalStateException.class, source::isCancelled);
            assertThrows(IllegalStateException.class, () -> source.cancelAfter(Duration.ofMillis(100)));
        }

        @Test
        @DisplayName("close() is idempotent")
        void testCloseIsIdempotent() {
            CancellationTokenSource source = CancellationTokenSource.create();
            
            source.close();
            assertTrue(source.isClosed());
            
            // Should not throw
            assertDoesNotThrow(source::close);
            assertTrue(source.isClosed());
        }

        @Test
        @DisplayName("close() cancels scheduled cancellation")
        void testCloseCancelsScheduledCancellation() throws InterruptedException {
            CancellationTokenSource source = CancellationTokenSource.create();
            CancellationToken token = source.getToken();
            
            source.cancelAfter(Duration.ofMillis(100));
            source.close();
            
            // Wait longer than the scheduled time
            Thread.sleep(150);
            
            // Token should not be cancelled since source was closed
            assertFalse(token.isCancelled());
        }

        @Test
        @DisplayName("AutoCloseable support works correctly")
        void testAutoCloseable() {
            CancellationToken[] tokenRef = new CancellationToken[1];
            
            try (CancellationTokenSource source = CancellationTokenSource.create()) {
                tokenRef[0] = source.getToken();
                assertFalse(source.isClosed());
            }
            
            // Token should still be accessible after close
            assertNotNull(tokenRef[0]);
            assertFalse(tokenRef[0].isCancelled());
        }
    }

    @Nested
    @DisplayName("Token Combination")
    class TokenCombinationTest {

        @Test
        @DisplayName("combineWith() creates composite token")
        void testCombineWith() {
            CancellationTokenSource source1 = CancellationTokenSource.create();
            CancellationTokenSource source2 = CancellationTokenSource.create();
            
            CancellationToken combinedToken = source1.combineWith(source2.getToken());
            
            assertFalse(combinedToken.isCancelled());
            
            // Cancel first source
            source1.cancel();
            assertTrue(combinedToken.isCancelled());
        }

        @Test
        @DisplayName("combineWith() with null token throws exception")
        void testCombineWithNull() {
            CancellationTokenSource source = CancellationTokenSource.create();
            assertThrows(IllegalArgumentException.class, () -> source.combineWith(null));
        }

        @Test
        @DisplayName("combineWith() on closed source throws exception")
        void testCombineWithClosedSource() {
            CancellationTokenSource source = CancellationTokenSource.create();
            CancellationToken otherToken = CancellationToken.none();
            
            source.close();
            assertThrows(IllegalStateException.class, () -> source.combineWith(otherToken));
        }
    }

    @Nested
    @DisplayName("Concurrent Operations")
    class ConcurrentOperationsTest {

        @Test
        @DisplayName("Concurrent cancel() calls are thread-safe")
        void testConcurrentCancel() throws InterruptedException {
            CancellationTokenSource source = CancellationTokenSource.create();
            AtomicInteger successfulCancels = new AtomicInteger(0);
            
            Thread[] threads = new Thread[10];
            for (int i = 0; i < threads.length; i++) {
                threads[i] = new Thread(() -> {
                    if (source.cancel()) {
                        successfulCancels.incrementAndGet();
                    }
                });
            }
            
            for (Thread thread : threads) {
                thread.start();
            }
            
            for (Thread thread : threads) {
                thread.join();
            }
            
            // Only one thread should succeed in cancelling
            assertEquals(1, successfulCancels.get());
            assertTrue(source.isCancelled());
        }

        @Test
        @DisplayName("Concurrent getToken() calls return same instance")
        void testConcurrentGetToken() throws InterruptedException {
            CancellationTokenSource source = CancellationTokenSource.create();
            CancellationToken[] tokens = new CancellationToken[10];
            
            Thread[] threads = new Thread[10];
            for (int i = 0; i < threads.length; i++) {
                final int index = i;
                threads[i] = new Thread(() -> tokens[index] = source.getToken());
            }
            
            for (Thread thread : threads) {
                thread.start();
            }
            
            for (Thread thread : threads) {
                thread.join();
            }
            
            // All tokens should be the same instance
            for (int i = 1; i < tokens.length; i++) {
                assertSame(tokens[0], tokens[i]);
            }
        }
    }
}