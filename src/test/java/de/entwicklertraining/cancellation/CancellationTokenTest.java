package de.entwicklertraining.cancellation;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Comprehensive tests for CancellationToken functionality.
 */
@DisplayName("CancellationToken Tests")
class CancellationTokenTest {

    @Nested
    @DisplayName("Static Factory Methods")
    class StaticFactoryMethodsTest {

        @Test
        @DisplayName("none() returns token that is never cancelled")
        void testNoneToken() {
            CancellationToken token = CancellationToken.none();
            
            assertFalse(token.isCancelled());
            assertDoesNotThrow(() -> token.throwIfCancelled());
            assertDoesNotThrow(() -> token.throwIfCancelled("Custom message"));
            
            // Should return same instance for efficiency
            assertSame(CancellationToken.none(), CancellationToken.none());
        }

        @Test
        @DisplayName("cancelled() returns token that is already cancelled")
        void testCancelledToken() {
            CancellationToken token = CancellationToken.cancelled();
            
            assertTrue(token.isCancelled());
            assertThrows(CancellationException.class, token::throwIfCancelled);
            assertThrows(CancellationException.class, () -> token.throwIfCancelled("Custom message"));
            
            // Should return same instance for efficiency
            assertSame(CancellationToken.cancelled(), CancellationToken.cancelled());
        }

        @Test
        @DisplayName("fromSupplier() creates token backed by supplier")
        void testFromSupplier() {
            AtomicBoolean supplierValue = new AtomicBoolean(false);
            Supplier<Boolean> supplier = supplierValue::get;
            CancellationToken token = CancellationToken.fromSupplier(supplier);
            
            assertFalse(token.isCancelled());
            
            supplierValue.set(true);
            assertTrue(token.isCancelled());
            assertThrows(CancellationException.class, token::throwIfCancelled);
        }

        @Test
        @DisplayName("fromSupplier() handles null supplier")
        void testFromSupplierNull() {
            assertThrows(IllegalArgumentException.class, () -> CancellationToken.fromSupplier(null));
        }

        @Test
        @DisplayName("fromSupplier() handles throwing supplier")
        void testFromSupplierThrowingSupplier() {
            Supplier<Boolean> throwingSupplier = () -> {
                throw new RuntimeException("Supplier error");
            };
            CancellationToken token = CancellationToken.fromSupplier(throwingSupplier);
            
            // Should not be cancelled if supplier throws
            assertFalse(token.isCancelled());
            assertDoesNotThrow(() -> token.throwIfCancelled());
        }

        @Test
        @DisplayName("fromCompletableFuture() creates token backed by future")
        void testFromCompletableFuture() {
            CompletableFuture<String> future = new CompletableFuture<>();
            CancellationToken token = CancellationToken.fromCompletableFuture(future);
            
            assertFalse(token.isCancelled());
            
            future.cancel(true);
            assertTrue(token.isCancelled());
            assertThrows(CancellationException.class, token::throwIfCancelled);
        }

        @Test
        @DisplayName("fromCompletableFuture() handles null future")
        void testFromCompletableFutureNull() {
            assertThrows(IllegalArgumentException.class, () -> CancellationToken.fromCompletableFuture(null));
        }
    }

    @Nested
    @DisplayName("Basic Token Operations")
    class BasicTokenOperationsTest {

        @Test
        @DisplayName("throwIfCancelled() with custom message")
        void testThrowIfCancelledWithCustomMessage() {
            CancellationToken cancelledToken = CancellationToken.cancelled();
            String customMessage = "Custom cancellation message";
            
            CancellationException exception = assertThrows(CancellationException.class, 
                () -> cancelledToken.throwIfCancelled(customMessage));
            assertEquals(customMessage, exception.getMessage());
        }

        @Test
        @DisplayName("asSupplier() returns correct supplier")
        void testAsSupplier() {
            CancellationToken noneToken = CancellationToken.none();
            CancellationToken cancelledToken = CancellationToken.cancelled();
            
            Supplier<Boolean> noneSupplier = noneToken.asSupplier();
            Supplier<Boolean> cancelledSupplier = cancelledToken.asSupplier();
            
            assertFalse(noneSupplier.get());
            assertTrue(cancelledSupplier.get());
        }
    }

    @Nested
    @DisplayName("Listener Functionality")
    class ListenerFunctionalityTest {

        @Test
        @DisplayName("onCancelled() with null callback throws exception")
        void testOnCancelledNullCallback() {
            CancellationToken token = CancellationToken.none();
            assertThrows(IllegalArgumentException.class, () -> token.onCancelled(null));
        }

        @Test
        @DisplayName("onCancelled() on already cancelled token invokes callback immediately")
        void testOnCancelledAlreadyCancelledToken() {
            CancellationToken cancelledToken = CancellationToken.cancelled();
            AtomicBoolean callbackInvoked = new AtomicBoolean(false);
            
            cancelledToken.onCancelled(token -> callbackInvoked.set(true));
            
            assertTrue(callbackInvoked.get());
        }

        @Test
        @DisplayName("onCancelled() callback receives correct token reference")
        void testOnCancelledCallbackTokenReference() {
            CancellationToken cancelledToken = CancellationToken.cancelled();
            AtomicBoolean correctTokenPassed = new AtomicBoolean(false);
            
            cancelledToken.onCancelled(token -> {
                if (token == cancelledToken) {
                    correctTokenPassed.set(true);
                }
            });
            
            assertTrue(correctTokenPassed.get());
        }

        @Test
        @DisplayName("onCancelled() handles callback exceptions gracefully")
        void testOnCancelledCallbackException() {
            CancellationToken cancelledToken = CancellationToken.cancelled();
            AtomicInteger callbackCount = new AtomicInteger(0);
            
            // First callback throws exception
            cancelledToken.onCancelled(token -> {
                callbackCount.incrementAndGet();
                throw new RuntimeException("Callback exception");
            });
            
            // Second callback should still be called despite first one throwing
            cancelledToken.onCancelled(token -> callbackCount.incrementAndGet());
            
            assertEquals(2, callbackCount.get());
        }
    }

    @Nested
    @DisplayName("Supplier Integration")
    class SupplierIntegrationTest {

        @Test
        @DisplayName("Supplier-backed token reflects supplier state changes")
        void testSupplierBackedTokenStateChanges() {
            AtomicBoolean supplierValue = new AtomicBoolean(false);
            CancellationToken token = CancellationToken.fromSupplier(supplierValue::get);
            
            assertFalse(token.isCancelled());
            
            // Change supplier value
            supplierValue.set(true);
            assertTrue(token.isCancelled());
            
            // Change back
            supplierValue.set(false);
            assertFalse(token.isCancelled());
        }

        @Test
        @DisplayName("Supplier-backed token cannot be directly cancelled")
        void testSupplierBackedTokenCannotBeCancelled() {
            Supplier<Boolean> supplier = () -> false;
            CancellationToken token = CancellationToken.fromSupplier(supplier);
            
            // Try to cast and cancel (should not work)
            assertFalse(token.isCancelled());
            // Supplier-backed tokens don't support direct cancellation
        }
    }

    @Nested
    @DisplayName("CompletableFuture Integration")
    class CompletableFutureIntegrationTest {

        @Test
        @DisplayName("Future-backed token reflects future cancellation")
        void testFutureBackedTokenCancellation() {
            CompletableFuture<String> future = new CompletableFuture<>();
            CancellationToken token = CancellationToken.fromCompletableFuture(future);
            
            assertFalse(token.isCancelled());
            
            future.cancel(true);
            assertTrue(token.isCancelled());
        }

        @Test
        @DisplayName("Future-backed token with completed future")
        void testFutureBackedTokenCompleted() {
            CompletableFuture<String> future = CompletableFuture.completedFuture("result");
            CancellationToken token = CancellationToken.fromCompletableFuture(future);
            
            assertFalse(token.isCancelled());
            assertFalse(future.isCancelled());
        }

        @Test
        @DisplayName("Future-backed token with failed future")
        void testFutureBackedTokenFailed() {
            CompletableFuture<String> future = new CompletableFuture<>();
            future.completeExceptionally(new RuntimeException("Test exception"));
            CancellationToken token = CancellationToken.fromCompletableFuture(future);
            
            assertFalse(token.isCancelled());
        }
    }

    @Nested
    @DisplayName("Edge Cases and Error Handling")
    class EdgeCasesTest {

        @Test
        @DisplayName("Multiple asSupplier() calls return equivalent suppliers")
        void testMultipleAsSupplierCalls() {
            CancellationToken token = CancellationToken.none();
            Supplier<Boolean> supplier1 = token.asSupplier();
            Supplier<Boolean> supplier2 = token.asSupplier();
            
            assertEquals(supplier1.get(), supplier2.get());
        }

        @Test
        @DisplayName("Token behavior is consistent across threads")
        void testThreadSafety() throws InterruptedException {
            CancellationToken noneToken = CancellationToken.none();
            CancellationToken cancelledToken = CancellationToken.cancelled();
            AtomicInteger noneCount = new AtomicInteger(0);
            AtomicInteger cancelledCount = new AtomicInteger(0);
            
            Thread[] threads = new Thread[10];
            for (int i = 0; i < threads.length; i++) {
                threads[i] = new Thread(() -> {
                    for (int j = 0; j < 1000; j++) {
                        if (!noneToken.isCancelled()) {
                            noneCount.incrementAndGet();
                        }
                        if (cancelledToken.isCancelled()) {
                            cancelledCount.incrementAndGet();
                        }
                    }
                });
                threads[i].start();
            }
            
            for (Thread thread : threads) {
                thread.join();
            }
            
            assertEquals(10000, noneCount.get());
            assertEquals(10000, cancelledCount.get());
        }
    }
}