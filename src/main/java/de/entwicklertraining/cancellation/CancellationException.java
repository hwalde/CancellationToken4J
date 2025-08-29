package de.entwicklertraining.cancellation;

/**
 * Exception thrown when an operation is cancelled through a {@link CancellationToken}.
 * 
 * <p>This exception follows the same pattern as the existing OnCanceledException
 * and is designed to be used in cooperative cancellation scenarios where
 * long-running operations periodically check for cancellation and throw this
 * exception to signal early termination.</p>
 * 
 * <p>This exception extends {@link RuntimeException} to allow for unchecked
 * propagation while still encouraging proper handling of cancellation scenarios.</p>
 * 
 * <h2>Usage Example:</h2>
 * <pre>{@code
 * public void longRunningOperation(CancellationToken token) {
 *     while (hasMoreWork()) {
 *         token.throwIfCancelled(); // Throws CancellationException if cancelled
 *         doSomeWork();
 *     }
 * }
 * 
 * // Caller handles cancellation
 * try {
 *     longRunningOperation(token);
 * } catch (CancellationException e) {
 *     System.out.println("Operation was cancelled: " + e.getMessage());
 * }
 * }</pre>
 * 
 * @since 1.0.0
 * @author Herbert Walde
 * @see CancellationToken#throwIfCancelled()
 * @see CancellationToken#throwIfCancelled(String)
 */
public class CancellationException extends RuntimeException {
    
    private static final long serialVersionUID = 1L;
    
    /**
     * Constructs a new cancellation exception with the specified detail message.
     * 
     * @param message the detail message explaining why the operation was cancelled
     */
    public CancellationException(String message) {
        super(message);
    }
    
    /**
     * Constructs a new cancellation exception with the specified detail message and cause.
     * 
     * @param message the detail message explaining why the operation was cancelled
     * @param cause the cause of the cancellation (which is saved for later retrieval
     *              by the {@link #getCause()} method)
     */
    public CancellationException(String message, Throwable cause) {
        super(message, cause);
    }
    
    /**
     * Constructs a new cancellation exception with a default message.
     */
    public CancellationException() {
        super("Operation was cancelled");
    }
    
    /**
     * Constructs a new cancellation exception with the specified cause.
     * 
     * @param cause the cause of the cancellation (which is saved for later retrieval
     *              by the {@link #getCause()} method)
     */
    public CancellationException(Throwable cause) {
        super("Operation was cancelled", cause);
    }
}