package de.entwicklertraining.cancellation;

import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.ScheduledThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

/**
 * Creates and manages {@link CancellationToken} instances.
 * 
 * <p>CancellationTokenSource allows you to create cancellation tokens and control
 * their cancellation state. It provides methods for immediate cancellation as well
 * as scheduled cancellation after a specified delay.</p>
 * 
 * <p>Key features:</p>
 * <ul>
 *   <li>Thread-safe token creation and cancellation</li>
 *   <li>Immediate cancellation via {@link #cancel()}</li>
 *   <li>Delayed cancellation via {@link #cancelAfter(Duration)}</li>
 *   <li>Multiple tokens can share the same source</li>
 *   <li>Automatic cleanup of scheduled cancellation tasks</li>
 * </ul>
 * 
 * <h2>Basic Usage:</h2>
 * <pre>{@code
 * // Create a token source
 * CancellationTokenSource source = CancellationTokenSource.create();
 * CancellationToken token = source.getToken();
 * 
 * // Use token in a background operation
 * CompletableFuture.runAsync(() -> {
 *     try {
 *         while (!token.isCancelled()) {
 *             // Do work...
 *             token.throwIfCancelled();
 *         }
 *     } catch (CancellationException e) {
 *         System.out.println("Operation cancelled");
 *     }
 * });
 * 
 * // Cancel after 5 seconds
 * source.cancelAfter(Duration.ofSeconds(5));
 * }</pre>
 * 
 * <h2>Resource Management:</h2>
 * <p>When using delayed cancellation, the source manages a scheduled executor internally.
 * For applications creating many short-lived sources, consider calling {@link #close()}
 * to ensure timely cleanup of resources.</p>
 * 
 * @since 1.0.0
 * @author Herbert Walde
 * @see CancellationToken
 */
public class CancellationTokenSource implements AutoCloseable {
    
    private static final ScheduledExecutorService SHARED_SCHEDULER = 
        new ScheduledThreadPoolExecutor(1, r -> {
            Thread t = new Thread(r, "CancellationTokenSource-Scheduler");
            t.setDaemon(true);
            return t;
        });
    
    private final MutableCancellationToken token;
    private volatile ScheduledFuture<?> scheduledCancellation;
    private volatile boolean closed = false;
    
    /**
     * Creates a new cancellation token source.
     */
    private CancellationTokenSource() {
        this.token = new MutableCancellationToken(this);
    }
    
    /**
     * Creates a new cancellation token source.
     * 
     * @return a new cancellation token source
     */
    public static CancellationTokenSource create() {
        return new CancellationTokenSource();
    }
    
    /**
     * Creates a new cancellation token source that will be cancelled after the specified delay.
     * 
     * @param delay the delay after which to cancel the token
     * @return a new cancellation token source with scheduled cancellation
     * @throws IllegalArgumentException if delay is null or negative
     */
    public static CancellationTokenSource create(Duration delay) {
        if (delay == null) {
            throw new IllegalArgumentException("Delay cannot be null");
        }
        if (delay.isNegative()) {
            throw new IllegalArgumentException("Delay cannot be negative");
        }
        
        CancellationTokenSource source = new CancellationTokenSource();
        source.cancelAfter(delay);
        return source;
    }
    
    /**
     * Gets the cancellation token managed by this source.
     * 
     * @return the cancellation token
     * @throws IllegalStateException if the source has been closed
     */
    public CancellationToken getToken() {
        checkNotClosed();
        return token;
    }
    
    /**
     * Requests cancellation of the token.
     * 
     * <p>This method is thread-safe and can be called multiple times.
     * Subsequent calls have no effect.</p>
     * 
     * @return true if this call caused the token to be cancelled; false if it was already cancelled
     * @throws IllegalStateException if the source has been closed
     */
    public boolean cancel() {
        checkNotClosed();
        cancelScheduledCancellation();
        return token.cancelInternal();
    }
    
    /**
     * Schedules the token to be cancelled after the specified delay.
     * 
     * <p>If the token is already cancelled, this method has no effect.
     * If a previous delayed cancellation was scheduled, it will be replaced by this one.</p>
     * 
     * @param delay the delay after which to cancel the token
     * @throws IllegalArgumentException if delay is null or negative
     * @throws IllegalStateException if the source has been closed
     */
    public void cancelAfter(Duration delay) {
        if (delay == null) {
            throw new IllegalArgumentException("Delay cannot be null");
        }
        if (delay.isNegative()) {
            throw new IllegalArgumentException("Delay cannot be negative");
        }
        
        checkNotClosed();
        
        if (token.isCancelled()) {
            return; // Already cancelled, no need to schedule
        }
        
        // Cancel any existing scheduled cancellation
        cancelScheduledCancellation();
        
        // Schedule new cancellation
        scheduledCancellation = SHARED_SCHEDULER.schedule(
            this::cancel,
            delay.toMillis(),
            TimeUnit.MILLISECONDS
        );
    }
    
    /**
     * Gets whether the token managed by this source is cancelled.
     * 
     * @return true if the token is cancelled; false otherwise
     * @throws IllegalStateException if the source has been closed
     */
    public boolean isCancelled() {
        checkNotClosed();
        return token.isCancelled();
    }
    
    /**
     * Gets whether this source has been closed.
     * 
     * @return true if the source has been closed; false otherwise
     */
    public boolean isClosed() {
        return closed;
    }
    
    /**
     * Closes this source and cancels any scheduled cancellation.
     * 
     * <p>After closing, the source cannot be used to create new tokens or
     * schedule cancellations. The existing token remains valid and retains
     * its current cancellation state.</p>
     * 
     * <p>This method is idempotent - calling it multiple times has no additional effect.</p>
     */
    @Override
    public void close() {
        closed = true;
        cancelScheduledCancellation();
    }
    
    /**
     * Cancels any scheduled cancellation task.
     */
    private void cancelScheduledCancellation() {
        ScheduledFuture<?> scheduled = scheduledCancellation;
        if (scheduled != null) {
            scheduled.cancel(false);
            scheduledCancellation = null;
        }
    }
    
    /**
     * Checks if the source is closed and throws an exception if it is.
     * 
     * @throws IllegalStateException if the source has been closed
     */
    private void checkNotClosed() {
        if (closed) {
            throw new IllegalStateException("CancellationTokenSource has been closed");
        }
    }
    
    /**
     * A mutable cancellation token that can be cancelled by its source.
     */
    private static class MutableCancellationToken extends CancellationToken {
        
        MutableCancellationToken(CancellationTokenSource source) {
            super(source);
        }
        
        @Override
        protected boolean cancelInternal() {
            return super.cancelInternal();
        }
    }
    
    // Additional utility methods
    
    /**
     * Creates a cancellation token source that will be cancelled at the specified time.
     * 
     * @param cancelAt the instant at which to cancel the token
     * @return a new cancellation token source with scheduled cancellation
     * @throws IllegalArgumentException if cancelAt is null or in the past
     */
    public static CancellationTokenSource createWithTimeout(Instant cancelAt) {
        if (cancelAt == null) {
            throw new IllegalArgumentException("Cancel time cannot be null");
        }
        
        Instant now = Instant.now();
        if (cancelAt.isBefore(now)) {
            throw new IllegalArgumentException("Cancel time cannot be in the past");
        }
        
        Duration delay = Duration.between(now, cancelAt);
        return create(delay);
    }
    
    /**
     * Creates a cancellation token source with a timeout in milliseconds.
     * 
     * @param timeoutMs the timeout in milliseconds
     * @return a new cancellation token source with scheduled cancellation
     * @throws IllegalArgumentException if timeoutMs is negative
     */
    public static CancellationTokenSource createWithTimeoutMs(long timeoutMs) {
        if (timeoutMs < 0) {
            throw new IllegalArgumentException("Timeout cannot be negative");
        }
        return create(Duration.ofMillis(timeoutMs));
    }
    
    /**
     * Combines this source with another token using AND logic.
     * The returned token will be cancelled when either this source is cancelled
     * OR the other token is cancelled.
     * 
     * @param other the other token to combine with
     * @return a composite token that reflects the cancellation state of both tokens
     * @throws IllegalArgumentException if other is null
     * @throws IllegalStateException if this source has been closed
     */
    public CancellationToken combineWith(CancellationToken other) {
        if (other == null) {
            throw new IllegalArgumentException("Other token cannot be null");
        }
        checkNotClosed();
        
        return CompositeCancellationToken.anyOf(getToken(), other);
    }
}