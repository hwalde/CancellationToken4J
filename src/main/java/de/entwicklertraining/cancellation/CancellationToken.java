package de.entwicklertraining.cancellation;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * A thread-safe cancellation token that provides cooperative cancellation support.
 * 
 * <p>CancellationToken follows the cooperative cancellation model where operations
 * periodically check the token's cancellation state and voluntarily stop execution
 * when cancellation is requested.</p>
 * 
 * <p>Key features:</p>
 * <ul>
 *   <li>Thread-safe cancellation state management</li>
 *   <li>Listener callbacks for cancellation notifications</li>
 *   <li>Integration with {@link Supplier}&lt;{@link Boolean}&gt; patterns</li>
 *   <li>Integration with {@link CompletableFuture}</li>
 *   <li>Static factory methods for various integration scenarios</li>
 * </ul>
 * 
 * <h2>Basic Usage:</h2>
 * <pre>{@code
 * // Create a token source
 * CancellationTokenSource source = CancellationTokenSource.create();
 * CancellationToken token = source.getToken();
 * 
 * // Use in a long-running operation
 * while (!token.isCancelled()) {
 *     // Do work...
 *     token.throwIfCancelled(); // Throws CancellationException if cancelled
 * }
 * 
 * // Cancel from another thread
 * source.cancel();
 * }</pre>
 * 
 * <h2>Integration with Supplier&lt;Boolean&gt;:</h2>
 * <pre>{@code
 * // Convert to supplier
 * Supplier<Boolean> cancelSupplier = token.asSupplier();
 * 
 * // Use with APIs that expect Supplier<Boolean>
 * apiClient.doWork().setCancelSupplier(cancelSupplier);
 * 
 * // Create token from existing supplier
 * Supplier<Boolean> existingSupplier = () -> someCondition;
 * CancellationToken token = CancellationToken.fromSupplier(existingSupplier);
 * }</pre>
 * 
 * <h2>Integration with CompletableFuture:</h2>
 * <pre>{@code
 * CompletableFuture<String> future = CompletableFuture.supplyAsync(() -> "result");
 * CancellationToken token = CancellationToken.fromCompletableFuture(future);
 * 
 * // Token will be cancelled if future is cancelled
 * future.cancel(true);
 * assert token.isCancelled();
 * }</pre>
 * 
 * @since 1.0.0
 * @author Herbert Walde
 */
public class CancellationToken {
    
    private final AtomicBoolean cancelled = new AtomicBoolean(false);
    private final ConcurrentLinkedQueue<Consumer<CancellationToken>> listeners = new ConcurrentLinkedQueue<>();
    private final Object source; // Reference to the source for debugging
    
    /**
     * Creates a new cancellation token.
     * 
     * @param source optional source reference for debugging purposes
     */
    protected CancellationToken(Object source) {
        this.source = source;
    }
    
    /**
     * Gets whether cancellation has been requested for this token.
     * 
     * @return true if cancellation has been requested; false otherwise
     */
    public boolean isCancelled() {
        return cancelled.get();
    }
    
    /**
     * Throws a {@link CancellationException} if cancellation has been requested.
     * 
     * @throws CancellationException if cancellation has been requested
     */
    public void throwIfCancelled() {
        if (isCancelled()) {
            throw new CancellationException("Operation was cancelled");
        }
    }
    
    /**
     * Throws a {@link CancellationException} with a custom message if cancellation has been requested.
     * 
     * @param message the custom message for the exception
     * @throws CancellationException if cancellation has been requested
     */
    public void throwIfCancelled(String message) {
        if (isCancelled()) {
            throw new CancellationException(message);
        }
    }
    
    /**
     * Registers a callback to be invoked when cancellation is requested.
     * 
     * <p>If the token is already cancelled, the callback will be invoked immediately
     * on the current thread.</p>
     * 
     * @param callback the callback to invoke when cancellation is requested
     * @throws IllegalArgumentException if callback is null
     */
    public void onCancelled(Consumer<CancellationToken> callback) {
        if (callback == null) {
            throw new IllegalArgumentException("Callback cannot be null");
        }
        
        if (isCancelled()) {
            // Token is already cancelled, invoke callback immediately
            try {
                callback.accept(this);
            } catch (Exception e) {
                // Swallow callback exceptions to prevent them from propagating
                // In a production environment, you might want to log this
            }
        } else {
            listeners.offer(callback);
            // Double-check pattern to handle race condition
            if (isCancelled()) {
                // Token was cancelled between the first check and adding the listener
                // Try to invoke the callback, but it might have already been called
                try {
                    callback.accept(this);
                } catch (Exception e) {
                    // Swallow callback exceptions
                }
            }
        }
    }
    
    /**
     * Returns a {@link Supplier}&lt;{@link Boolean}&gt; that returns true when this token is cancelled.
     * 
     * <p>This is useful for integration with APIs that use the {@code Supplier<Boolean>}
     * pattern for cancellation, such as HTTP clients or background task frameworks.</p>
     * 
     * @return a supplier that returns the cancellation state
     */
    public Supplier<Boolean> asSupplier() {
        return this::isCancelled;
    }
    
    /**
     * Requests cancellation of this token and notifies all registered listeners.
     * 
     * <p>This method is thread-safe and can be called multiple times.
     * Subsequent calls have no effect. Note that not all token implementations
     * support direct cancellation (e.g., supplier-backed tokens).</p>
     * 
     * @return true if this call caused the token to be cancelled; false if it was already cancelled or cannot be cancelled
     */
    public boolean cancel() {
        return cancelInternal();
    }
    
    /**
     * Internal method to cancel this token and notify all registered listeners.
     * 
     * <p>This method is thread-safe and can be called multiple times.
     * Subsequent calls have no effect.</p>
     * 
     * @return true if this call caused the token to be cancelled; false if it was already cancelled
     */
    protected boolean cancelInternal() {
        if (cancelled.compareAndSet(false, true)) {
            // Token was successfully cancelled, notify all listeners
            notifyListeners();
            return true;
        }
        return false;
    }
    
    /**
     * Notifies all registered listeners that cancellation has been requested.
     */
    private void notifyListeners() {
        Consumer<CancellationToken> listener;
        while ((listener = listeners.poll()) != null) {
            try {
                listener.accept(this);
            } catch (Exception e) {
                // Swallow callback exceptions to prevent them from affecting other listeners
                // In a production environment, you might want to log this
            }
        }
    }
    
    /**
     * Gets the source reference for this token, if any.
     * 
     * @return the source reference, or null if none was provided
     */
    protected Object getSource() {
        return source;
    }
    
    // Static factory methods
    
    /**
     * Creates a cancellation token that is never cancelled.
     * 
     * @return a token that will never be cancelled
     */
    public static CancellationToken none() {
        return NeverCancelledToken.INSTANCE;
    }
    
    /**
     * Creates a cancellation token that is already cancelled.
     * 
     * @return a token that is already cancelled
     */
    public static CancellationToken cancelled() {
        return PreCancelledToken.INSTANCE;
    }
    
    /**
     * Creates a cancellation token from a {@link Supplier}&lt;{@link Boolean}&gt;.
     * 
     * <p>The token will be considered cancelled when the supplier returns true.</p>
     * 
     * @param cancelSupplier the supplier that indicates cancellation state
     * @return a cancellation token backed by the supplier
     * @throws IllegalArgumentException if cancelSupplier is null
     */
    public static CancellationToken fromSupplier(Supplier<Boolean> cancelSupplier) {
        if (cancelSupplier == null) {
            throw new IllegalArgumentException("Cancel supplier cannot be null");
        }
        return new SupplierBackedToken(cancelSupplier);
    }
    
    /**
     * Creates a cancellation token from a {@link CompletableFuture}.
     * 
     * <p>The token will be cancelled when the future is cancelled.</p>
     * 
     * @param future the future to monitor for cancellation
     * @return a cancellation token that reflects the future's cancellation state
     * @throws IllegalArgumentException if future is null
     */
    public static CancellationToken fromCompletableFuture(CompletableFuture<?> future) {
        if (future == null) {
            throw new IllegalArgumentException("Future cannot be null");
        }
        return new FutureBackedToken(future);
    }
    
    /**
     * A cancellation token that is never cancelled.
     */
    private static class NeverCancelledToken extends CancellationToken {
        static final NeverCancelledToken INSTANCE = new NeverCancelledToken();
        
        private NeverCancelledToken() {
            super("NeverCancelled");
        }
        
        @Override
        public boolean isCancelled() {
            return false;
        }
        
        @Override
        public void throwIfCancelled() throws CancellationException {
            // Never throws
        }
        
        @Override
        public void throwIfCancelled(String message) throws CancellationException {
            // Never throws
        }
        
        @Override
        public void onCancelled(Consumer<CancellationToken> callback) {
            // Never invokes callback since token is never cancelled
            if (callback == null) {
                throw new IllegalArgumentException("Callback cannot be null");
            }
        }
        
        @Override
        protected boolean cancelInternal() {
            return false; // Cannot be cancelled
        }
    }
    
    /**
     * A cancellation token that is already cancelled.
     */
    private static class PreCancelledToken extends CancellationToken {
        static final PreCancelledToken INSTANCE = new PreCancelledToken();
        
        private PreCancelledToken() {
            super("PreCancelled");
            super.cancelInternal(); // Mark as cancelled during construction
        }
        
        @Override
        public void onCancelled(Consumer<CancellationToken> callback) {
            if (callback == null) {
                throw new IllegalArgumentException("Callback cannot be null");
            }
            // Always invoke callback immediately since token is already cancelled
            try {
                callback.accept(this);
            } catch (Exception e) {
                // Swallow callback exceptions
            }
        }
    }
    
    /**
     * A cancellation token backed by a supplier.
     */
    private static class SupplierBackedToken extends CancellationToken {
        private final Supplier<Boolean> cancelSupplier;
        
        SupplierBackedToken(Supplier<Boolean> cancelSupplier) {
            super(cancelSupplier);
            this.cancelSupplier = cancelSupplier;
        }
        
        @Override
        public boolean isCancelled() {
            try {
                return Boolean.TRUE.equals(cancelSupplier.get());
            } catch (Exception e) {
                // If supplier throws, assume not cancelled
                return false;
            }
        }
        
        @Override
        protected boolean cancelInternal() {
            // Cannot directly cancel supplier-backed tokens
            return false;
        }
    }
    
    /**
     * A cancellation token backed by a CompletableFuture.
     */
    private static class FutureBackedToken extends CancellationToken {
        private final CompletableFuture<?> future;
        
        FutureBackedToken(CompletableFuture<?> future) {
            super(future);
            this.future = future;
        }
        
        @Override
        public boolean isCancelled() {
            return future.isCancelled();
        }
        
        @Override
        protected boolean cancelInternal() {
            return future.cancel(true);
        }
    }
}