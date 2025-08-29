package de.entwicklertraining.cancellation;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.BeforeEach;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Comprehensive tests for CompositeCancellationToken functionality.
 */
@DisplayName("CompositeCancellationToken Tests")
class CompositeCancellationTokenTest {

    @Nested
    @DisplayName("Factory Methods")
    class FactoryMethodsTest {

        @Test
        @DisplayName("anyOf(tokens...) creates composite with ANY logic")
        void testAnyOfVarArgs() {
            CancellationTokenSource source1 = CancellationTokenSource.create();
            CancellationTokenSource source2 = CancellationTokenSource.create();
            
            CompositeCancellationToken composite = CompositeCancellationToken.anyOf(
                source1.getToken(), source2.getToken()
            );
            
            assertEquals(CompositeCancellationToken.LogicalOperation.ANY, composite.getOperation());
            assertEquals(2, composite.getTokenCount());
            assertFalse(composite.isCancelled());
        }

        @Test
        @DisplayName("anyOf(Collection) creates composite with ANY logic")
        void testAnyOfCollection() {
            CancellationTokenSource source1 = CancellationTokenSource.create();
            CancellationTokenSource source2 = CancellationTokenSource.create();
            List<CancellationToken> tokens = Arrays.asList(source1.getToken(), source2.getToken());
            
            CompositeCancellationToken composite = CompositeCancellationToken.anyOf(tokens);
            
            assertEquals(CompositeCancellationToken.LogicalOperation.ANY, composite.getOperation());
            assertEquals(2, composite.getTokenCount());
            assertFalse(composite.isCancelled());
        }

        @Test
        @DisplayName("allOf(tokens...) creates composite with ALL logic")
        void testAllOfVarArgs() {
            CancellationTokenSource source1 = CancellationTokenSource.create();
            CancellationTokenSource source2 = CancellationTokenSource.create();
            
            CompositeCancellationToken composite = CompositeCancellationToken.allOf(
                source1.getToken(), source2.getToken()
            );
            
            assertEquals(CompositeCancellationToken.LogicalOperation.ALL, composite.getOperation());
            assertEquals(2, composite.getTokenCount());
            assertFalse(composite.isCancelled());
        }

        @Test
        @DisplayName("allOf(Collection) creates composite with ALL logic")
        void testAllOfCollection() {
            CancellationTokenSource source1 = CancellationTokenSource.create();
            CancellationTokenSource source2 = CancellationTokenSource.create();
            List<CancellationToken> tokens = Arrays.asList(source1.getToken(), source2.getToken());
            
            CompositeCancellationToken composite = CompositeCancellationToken.allOf(tokens);
            
            assertEquals(CompositeCancellationToken.LogicalOperation.ALL, composite.getOperation());
            assertEquals(2, composite.getTokenCount());
            assertFalse(composite.isCancelled());
        }

        @Test
        @DisplayName("anyOf with null tokens throws exception")
        void testAnyOfNullTokens() {
            assertThrows(IllegalArgumentException.class, () -> 
                CompositeCancellationToken.anyOf((CancellationToken[]) null));
            
            assertThrows(IllegalArgumentException.class, () -> 
                CompositeCancellationToken.anyOf((List<CancellationToken>) null));
        }

        @Test
        @DisplayName("anyOf with empty tokens throws exception")
        void testAnyOfEmptyTokens() {
            assertThrows(IllegalArgumentException.class, () -> 
                CompositeCancellationToken.anyOf(new CancellationToken[0]));
            
            assertThrows(IllegalArgumentException.class, () -> 
                CompositeCancellationToken.anyOf(Collections.emptyList()));
        }

        @Test
        @DisplayName("anyOf with null token element throws exception")
        void testAnyOfWithNullElement() {
            CancellationToken validToken = CancellationToken.none();
            
            assertThrows(IllegalArgumentException.class, () -> 
                CompositeCancellationToken.anyOf(validToken, null));
            
            List<CancellationToken> tokensWithNull = Arrays.asList(validToken, null);
            assertThrows(IllegalArgumentException.class, () -> 
                CompositeCancellationToken.anyOf(tokensWithNull));
        }

        @Test
        @DisplayName("Convenience any() method works correctly")
        void testConvenienceAnyMethod() {
            CancellationToken token1 = CancellationToken.none();
            CancellationToken token2 = CancellationToken.none();
            CancellationToken token3 = CancellationToken.none();
            
            CompositeCancellationToken composite = CompositeCancellationToken.any(token1, token2, token3);
            
            assertEquals(CompositeCancellationToken.LogicalOperation.ANY, composite.getOperation());
            assertEquals(3, composite.getTokenCount());
        }

        @Test
        @DisplayName("Convenience all() method works correctly")
        void testConvenienceAllMethod() {
            CancellationToken token1 = CancellationToken.none();
            CancellationToken token2 = CancellationToken.none();
            CancellationToken token3 = CancellationToken.none();
            
            CompositeCancellationToken composite = CompositeCancellationToken.all(token1, token2, token3);
            
            assertEquals(CompositeCancellationToken.LogicalOperation.ALL, composite.getOperation());
            assertEquals(3, composite.getTokenCount());
        }

        @Test
        @DisplayName("Convenience methods with null tokens throw exception")
        void testConvenienceMethodsNullTokens() {
            CancellationToken validToken = CancellationToken.none();
            
            assertThrows(IllegalArgumentException.class, () -> 
                CompositeCancellationToken.any(null, validToken));
            
            assertThrows(IllegalArgumentException.class, () -> 
                CompositeCancellationToken.any(validToken, null));
            
            assertThrows(IllegalArgumentException.class, () -> 
                CompositeCancellationToken.all(null, validToken));
            
            assertThrows(IllegalArgumentException.class, () -> 
                CompositeCancellationToken.all(validToken, null));
        }
    }

    @Nested
    @DisplayName("ANY Logic Operations")
    class AnyLogicOperationsTest {

        private CancellationTokenSource source1;
        private CancellationTokenSource source2;
        private CancellationTokenSource source3;
        private CompositeCancellationToken composite;

        @BeforeEach
        void setUp() {
            source1 = CancellationTokenSource.create();
            source2 = CancellationTokenSource.create();
            source3 = CancellationTokenSource.create();
            composite = CompositeCancellationToken.anyOf(
                source1.getToken(), source2.getToken(), source3.getToken()
            );
        }

        @Test
        @DisplayName("ANY composite is cancelled when first token is cancelled")
        void testAnyCompositeFirstTokenCancelled() {
            assertFalse(composite.isCancelled());
            
            source1.cancel();
            assertTrue(composite.isCancelled());
        }

        @Test
        @DisplayName("ANY composite is cancelled when any token is cancelled")
        void testAnyCompositeAnyTokenCancelled() {
            assertFalse(composite.isCancelled());
            
            source2.cancel();
            assertTrue(composite.isCancelled());
            
            // Should remain cancelled even if other tokens are cancelled
            source1.cancel();
            source3.cancel();
            assertTrue(composite.isCancelled());
        }

        @Test
        @DisplayName("ANY composite remains uncancelled until any token is cancelled")
        void testAnyCompositeRemainsUncancelled() {
            assertFalse(composite.isCancelled());
            
            // Check multiple times - should remain false
            for (int i = 0; i < 10; i++) {
                assertFalse(composite.isCancelled());
            }
        }

        @Test
        @DisplayName("ANY composite with already cancelled token is immediately cancelled")
        void testAnyCompositeWithCancelledToken() {
            CancellationToken cancelledToken = CancellationToken.cancelled();
            CompositeCancellationToken composite = CompositeCancellationToken.anyOf(
                source1.getToken(), cancelledToken, source2.getToken()
            );
            
            assertTrue(composite.isCancelled());
        }
    }

    @Nested
    @DisplayName("ALL Logic Operations")
    class AllLogicOperationsTest {

        private CancellationTokenSource source1;
        private CancellationTokenSource source2;
        private CancellationTokenSource source3;
        private CompositeCancellationToken composite;

        @BeforeEach
        void setUp() {
            source1 = CancellationTokenSource.create();
            source2 = CancellationTokenSource.create();
            source3 = CancellationTokenSource.create();
            composite = CompositeCancellationToken.allOf(
                source1.getToken(), source2.getToken(), source3.getToken()
            );
        }

        @Test
        @DisplayName("ALL composite is not cancelled when only one token is cancelled")
        void testAllCompositeOneTokenCancelled() {
            assertFalse(composite.isCancelled());
            
            source1.cancel();
            assertFalse(composite.isCancelled());
            assertEquals(1, composite.getCancelledTokenCount());
        }

        @Test
        @DisplayName("ALL composite is not cancelled when some tokens are cancelled")
        void testAllCompositeSomeTokensCancelled() {
            assertFalse(composite.isCancelled());
            
            source1.cancel();
            source2.cancel();
            assertFalse(composite.isCancelled());
            assertEquals(2, composite.getCancelledTokenCount());
        }

        @Test
        @DisplayName("ALL composite is cancelled when all tokens are cancelled")
        void testAllCompositeAllTokensCancelled() {
            assertFalse(composite.isCancelled());
            
            source1.cancel();
            source2.cancel();
            assertFalse(composite.isCancelled());
            
            source3.cancel();
            assertTrue(composite.isCancelled());
            assertEquals(3, composite.getCancelledTokenCount());
        }

        @Test
        @DisplayName("ALL composite with all pre-cancelled tokens is immediately cancelled")
        void testAllCompositeWithAllCancelledTokens() {
            CancellationToken cancelled1 = CancellationToken.cancelled();
            CancellationToken cancelled2 = CancellationToken.cancelled();
            CompositeCancellationToken composite = CompositeCancellationToken.allOf(cancelled1, cancelled2);
            
            assertTrue(composite.isCancelled());
            assertEquals(2, composite.getCancelledTokenCount());
        }
    }

    @Nested
    @DisplayName("Listener Functionality")
    class ListenerFunctionalityTest {

        @Test
        @DisplayName("Composite token triggers listeners on cancellation")
        void testCompositeTriggersListeners() {
            CancellationTokenSource source1 = CancellationTokenSource.create();
            CancellationTokenSource source2 = CancellationTokenSource.create();
            CompositeCancellationToken composite = CompositeCancellationToken.anyOf(
                source1.getToken(), source2.getToken()
            );
            
            AtomicBoolean listenerCalled = new AtomicBoolean(false);
            composite.onCancelled(token -> listenerCalled.set(true));
            
            source1.cancel();
            assertTrue(listenerCalled.get());
        }

        @Test
        @DisplayName("Multiple listeners are triggered on cancellation")
        void testMultipleListenersTriggered() {
            CancellationTokenSource source1 = CancellationTokenSource.create();
            CancellationTokenSource source2 = CancellationTokenSource.create();
            CompositeCancellationToken composite = CompositeCancellationToken.anyOf(
                source1.getToken(), source2.getToken()
            );
            
            AtomicInteger listenerCount = new AtomicInteger(0);
            composite.onCancelled(token -> listenerCount.incrementAndGet());
            composite.onCancelled(token -> listenerCount.incrementAndGet());
            composite.onCancelled(token -> listenerCount.incrementAndGet());
            
            source1.cancel();
            assertEquals(3, listenerCount.get());
        }

        @Test
        @DisplayName("Listener registered on already cancelled composite is called immediately")
        void testListenerOnAlreadyCancelledComposite() {
            CancellationToken cancelledToken = CancellationToken.cancelled();
            CancellationToken noneToken = CancellationToken.none();
            CompositeCancellationToken composite = CompositeCancellationToken.anyOf(cancelledToken, noneToken);
            
            AtomicBoolean listenerCalled = new AtomicBoolean(false);
            composite.onCancelled(token -> listenerCalled.set(true));
            
            assertTrue(listenerCalled.get());
        }

        @Test
        @DisplayName("Listener exceptions do not affect composite operation")
        void testListenerExceptionsHandled() {
            CancellationTokenSource source = CancellationTokenSource.create();
            CompositeCancellationToken composite = CompositeCancellationToken.anyOf(source.getToken());
            
            AtomicInteger goodListenerCount = new AtomicInteger(0);
            
            composite.onCancelled(token -> {
                throw new RuntimeException("Bad listener");
            });
            composite.onCancelled(token -> goodListenerCount.incrementAndGet());
            
            source.cancel();
            
            assertTrue(composite.isCancelled());
            assertEquals(1, goodListenerCount.get());
        }
    }

    @Nested
    @DisplayName("Information Methods")
    class InformationMethodsTest {

        @Test
        @DisplayName("getOperation() returns correct operation")
        void testGetOperation() {
            CancellationToken token = CancellationToken.none();
            
            CompositeCancellationToken anyComposite = CompositeCancellationToken.anyOf(token);
            CompositeCancellationToken allComposite = CompositeCancellationToken.allOf(token);
            
            assertEquals(CompositeCancellationToken.LogicalOperation.ANY, anyComposite.getOperation());
            assertEquals(CompositeCancellationToken.LogicalOperation.ALL, allComposite.getOperation());
        }

        @Test
        @DisplayName("getTokens() returns immutable view of constituent tokens")
        void testGetTokens() {
            CancellationToken token1 = CancellationToken.none();
            CancellationToken token2 = CancellationToken.cancelled();
            CompositeCancellationToken composite = CompositeCancellationToken.anyOf(token1, token2);
            
            List<CancellationToken> tokens = composite.getTokens();
            assertEquals(2, tokens.size());
            assertTrue(tokens.contains(token1));
            assertTrue(tokens.contains(token2));
            
            // Should be immutable
            assertThrows(UnsupportedOperationException.class, () -> tokens.add(CancellationToken.none()));
        }

        @Test
        @DisplayName("getTokenCount() returns correct count")
        void testGetTokenCount() {
            CancellationToken token1 = CancellationToken.none();
            CancellationToken token2 = CancellationToken.none();
            CancellationToken token3 = CancellationToken.none();
            
            CompositeCancellationToken composite = CompositeCancellationToken.anyOf(token1, token2, token3);
            assertEquals(3, composite.getTokenCount());
        }

        @Test
        @DisplayName("getCancelledTokenCount() returns correct count")
        void testGetCancelledTokenCount() {
            CancellationTokenSource source1 = CancellationTokenSource.create();
            CancellationTokenSource source2 = CancellationTokenSource.create();
            CancellationToken cancelledToken = CancellationToken.cancelled();
            
            CompositeCancellationToken composite = CompositeCancellationToken.allOf(
                source1.getToken(), source2.getToken(), cancelledToken
            );
            
            assertEquals(1, composite.getCancelledTokenCount());
            
            source1.cancel();
            assertEquals(2, composite.getCancelledTokenCount());
            
            source2.cancel();
            assertEquals(3, composite.getCancelledTokenCount());
        }

        @Test
        @DisplayName("toString() provides meaningful information")
        void testToString() {
            CancellationTokenSource source1 = CancellationTokenSource.create();
            CancellationToken cancelledToken = CancellationToken.cancelled();
            CompositeCancellationToken composite = CompositeCancellationToken.anyOf(
                source1.getToken(), cancelledToken
            );
            
            String toString = composite.toString();
            assertTrue(toString.contains("CompositeCancellationToken"));
            assertTrue(toString.contains("ANY"));
            assertTrue(toString.contains("tokens=2"));
            assertTrue(toString.contains("cancelled=1"));
            assertTrue(toString.contains("isCancelled=true"));
        }
    }

    @Nested
    @DisplayName("Integration and Compatibility")
    class IntegrationAndCompatibilityTest {

        @Test
        @DisplayName("Composite token works with asSupplier()")
        void testCompositeAsSupplier() {
            CancellationTokenSource source1 = CancellationTokenSource.create();
            CancellationTokenSource source2 = CancellationTokenSource.create();
            CompositeCancellationToken composite = CompositeCancellationToken.anyOf(
                source1.getToken(), source2.getToken()
            );
            
            var supplier = composite.asSupplier();
            assertFalse(supplier.get());
            
            source1.cancel();
            assertTrue(supplier.get());
        }

        @Test
        @DisplayName("Composite token works with throwIfCancelled()")
        void testCompositeThrowIfCancelled() {
            CancellationTokenSource source1 = CancellationTokenSource.create();
            CancellationTokenSource source2 = CancellationTokenSource.create();
            CompositeCancellationToken composite = CompositeCancellationToken.anyOf(
                source1.getToken(), source2.getToken()
            );
            
            assertDoesNotThrow(() -> composite.throwIfCancelled());
            
            source1.cancel();
            assertThrows(CancellationException.class, () -> composite.throwIfCancelled());
        }

        @Test
        @DisplayName("Nested composite tokens work correctly")
        void testNestedCompositeTokens() {
            CancellationTokenSource source1 = CancellationTokenSource.create();
            CancellationTokenSource source2 = CancellationTokenSource.create();
            CancellationTokenSource source3 = CancellationTokenSource.create();
            CancellationTokenSource source4 = CancellationTokenSource.create();
            
            // Create nested structure: (source1 OR source2) AND (source3 OR source4)
            CompositeCancellationToken anyComposite1 = CompositeCancellationToken.anyOf(
                source1.getToken(), source2.getToken()
            );
            CompositeCancellationToken anyComposite2 = CompositeCancellationToken.anyOf(
                source3.getToken(), source4.getToken()
            );
            CompositeCancellationToken allComposite = CompositeCancellationToken.allOf(
                anyComposite1, anyComposite2
            );
            
            assertFalse(allComposite.isCancelled());
            
            // Cancel first group
            source1.cancel();
            assertFalse(allComposite.isCancelled()); // Need both groups
            
            // Cancel second group
            source3.cancel();
            assertTrue(allComposite.isCancelled()); // Now both groups are cancelled
        }

        @Test
        @DisplayName("Composite token cannot be directly cancelled")
        void testCompositeCannotBeDirectlyCancelled() {
            CancellationToken token = CancellationToken.none();
            CompositeCancellationToken composite = CompositeCancellationToken.anyOf(token);
            
            // Composite tokens don't support direct cancellation
            // They only become cancelled when their logical condition is met
            assertFalse(composite.isCancelled());
        }
    }

    @Nested
    @DisplayName("Performance and Threading")
    class PerformanceAndThreadingTest {

        @Test
        @DisplayName("Composite token is thread-safe")
        void testThreadSafety() throws InterruptedException {
            CancellationTokenSource source1 = CancellationTokenSource.create();
            CancellationTokenSource source2 = CancellationTokenSource.create();
            CompositeCancellationToken composite = CompositeCancellationToken.anyOf(
                source1.getToken(), source2.getToken()
            );
            
            AtomicInteger checkCount = new AtomicInteger(0);
            
            Thread[] threads = new Thread[10];
            for (int i = 0; i < threads.length; i++) {
                threads[i] = new Thread(() -> {
                    for (int j = 0; j < 1000; j++) {
                        if (!composite.isCancelled()) {
                            checkCount.incrementAndGet();
                        }
                    }
                });
                threads[i].start();
            }
            
            // Cancel after a short delay
            Thread.sleep(50);
            source1.cancel();
            
            for (Thread thread : threads) {
                thread.join();
            }
            
            assertTrue(composite.isCancelled());
            assertTrue(checkCount.get() > 0);
        }

        @Test
        @DisplayName("Large composite token handles many constituents efficiently")
        void testLargeComposite() {
            CancellationToken[] tokens = new CancellationToken[100];
            for (int i = 0; i < tokens.length; i++) {
                tokens[i] = CancellationToken.none();
            }
            tokens[50] = CancellationToken.cancelled(); // One cancelled token
            
            CompositeCancellationToken composite = CompositeCancellationToken.anyOf(tokens);
            
            assertEquals(100, composite.getTokenCount());
            assertTrue(composite.isCancelled()); // Should be cancelled due to the one cancelled token
            assertEquals(1, composite.getCancelledTokenCount());
        }
    }
}