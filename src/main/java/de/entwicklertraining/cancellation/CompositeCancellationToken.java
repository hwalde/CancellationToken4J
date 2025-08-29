package de.entwicklertraining.cancellation;

import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

/**
 * A composite cancellation token that combines multiple tokens using logical operations.
 * 
 * <p>CompositeCancellationToken allows you to create complex cancellation scenarios
 * by combining multiple tokens with AND or OR logic:</p>
 * <ul>
 *   <li><strong>ANY (OR)</strong>: Cancelled when any of the constituent tokens is cancelled</li>
 *   <li><strong>ALL (AND)</strong>: Cancelled when all of the constituent tokens are cancelled</li>
 * </ul>
 * 
 * <p>The composite token monitors all constituent tokens and automatically updates
 * its cancellation state when the logical condition is met.</p>
 * 
 * <h2>Usage Examples:</h2>
 * 
 * <h3>ANY (OR) Logic:</h3>
 * <pre>{@code
 * CancellationTokenSource timeoutSource = CancellationTokenSource.create(Duration.ofSeconds(30));
 * CancellationTokenSource userSource = CancellationTokenSource.create();
 * 
 * // Cancelled when EITHER timeout occurs OR user cancels
 * CancellationToken anyToken = CompositeCancellationToken.anyOf(
 *     timeoutSource.getToken(),
 *     userSource.getToken()
 * );
 * 
 * // Use in operation - will stop if timeout OR user cancellation occurs
 * doLongRunningOperation(anyToken);
 * }</pre>
 * 
 * <h3>ALL (AND) Logic:</h3>
 * <pre>{@code
 * CancellationTokenSource source1 = CancellationTokenSource.create();
 * CancellationTokenSource source2 = CancellationTokenSource.create();
 * CancellationTokenSource source3 = CancellationTokenSource.create();
 * 
 * // Cancelled only when ALL three tokens are cancelled
 * CancellationToken allToken = CompositeCancellationToken.allOf(
 *     source1.getToken(),
 *     source2.getToken(),
 *     source3.getToken()
 * );
 * 
 * // Will continue until all three sources are cancelled
 * doOperation(allToken);
 * }</pre>
 * 
 * <h2>Thread Safety:</h2>
 * <p>CompositeCancellationToken is thread-safe and handles concurrent updates
 * from multiple constituent tokens correctly.</p>
 * 
 * <h2>Performance Considerations:</h2>
 * <p>The composite token registers listeners with all constituent tokens.
 * For better performance with many tokens, consider using a hierarchical
 * approach rather than a flat structure.</p>
 * 
 * @since 1.0.0
 * @author Herbert Walde
 * @see CancellationToken
 * @see CancellationTokenSource
 */
public class CompositeCancellationToken extends CancellationToken {
    
    /**
     * The logical operation to apply to constituent tokens.
     */
    public enum LogicalOperation {
        /** Cancelled when ANY (at least one) of the constituent tokens is cancelled */
        ANY,
        /** Cancelled when ALL of the constituent tokens are cancelled */
        ALL
    }
    
    private final List<CancellationToken> tokens;
    private final LogicalOperation operation;
    private volatile boolean listenerRegistered = false;
    
    /**
     * Creates a composite cancellation token.
     * 
     * @param operation the logical operation to apply
     * @param tokens the constituent tokens
     */
    private CompositeCancellationToken(LogicalOperation operation, Collection<CancellationToken> tokens) {
        super("Composite-" + operation + "-" + tokens.size() + "tokens");
        this.operation = operation;
        this.tokens = new CopyOnWriteArrayList<>(tokens);
        
        // Register listeners on constituent tokens
        registerListeners();
    }
    
    /**
     * Creates a composite token that is cancelled when ANY of the provided tokens is cancelled.
     * 
     * @param tokens the tokens to combine with OR logic
     * @return a composite token using ANY (OR) logic
     * @throws IllegalArgumentException if tokens is null, empty, or contains null elements
     */
    public static CompositeCancellationToken anyOf(CancellationToken... tokens) {
        if (tokens == null || tokens.length == 0) {
            throw new IllegalArgumentException("At least one token must be provided");
        }
        return anyOf(Arrays.asList(tokens));
    }
    
    /**
     * Creates a composite token that is cancelled when ANY of the provided tokens is cancelled.
     * 
     * @param tokens the tokens to combine with OR logic
     * @return a composite token using ANY (OR) logic
     * @throws IllegalArgumentException if tokens is null, empty, or contains null elements
     */
    public static CompositeCancellationToken anyOf(Collection<CancellationToken> tokens) {
        validateTokens(tokens);
        return new CompositeCancellationToken(LogicalOperation.ANY, tokens);
    }
    
    /**
     * Creates a composite token that is cancelled when ALL of the provided tokens are cancelled.
     * 
     * @param tokens the tokens to combine with AND logic
     * @return a composite token using ALL (AND) logic
     * @throws IllegalArgumentException if tokens is null, empty, or contains null elements
     */
    public static CompositeCancellationToken allOf(CancellationToken... tokens) {
        if (tokens == null || tokens.length == 0) {
            throw new IllegalArgumentException("At least one token must be provided");
        }
        return allOf(Arrays.asList(tokens));
    }
    
    /**
     * Creates a composite token that is cancelled when ALL of the provided tokens are cancelled.
     * 
     * @param tokens the tokens to combine with AND logic
     * @return a composite token using ALL (AND) logic
     * @throws IllegalArgumentException if tokens is null, empty, or contains null elements
     */
    public static CompositeCancellationToken allOf(Collection<CancellationToken> tokens) {
        validateTokens(tokens);
        return new CompositeCancellationToken(LogicalOperation.ALL, tokens);
    }
    
    /**
     * Validates the provided tokens collection.
     * 
     * @param tokens the tokens to validate
     * @throws IllegalArgumentException if validation fails
     */
    private static void validateTokens(Collection<CancellationToken> tokens) {
        if (tokens == null || tokens.isEmpty()) {
            throw new IllegalArgumentException("At least one token must be provided");
        }
        
        for (CancellationToken token : tokens) {
            if (token == null) {
                throw new IllegalArgumentException("Token collection cannot contain null elements");
            }
        }
    }
    
    @Override
    public boolean isCancelled() {
        return evaluateLogicalOperation();
    }
    
    @Override
    public void onCancelled(Consumer<CancellationToken> callback) {
        if (callback == null) {
            throw new IllegalArgumentException("Callback cannot be null");
        }
        
        // Use the parent implementation for consistency
        super.onCancelled(callback);
        
        // Ensure listeners are registered to detect state changes
        ensureListenersRegistered();
    }
    
    /**
     * Registers listeners on all constituent tokens.
     */
    private void registerListeners() {
        for (CancellationToken token : tokens) {
            token.onCancelled(this::onConstituentTokenCancelled);
        }
        listenerRegistered = true;
    }
    
    /**
     * Ensures that listeners are registered (thread-safe).
     */
    private void ensureListenersRegistered() {
        if (!listenerRegistered) {
            synchronized (this) {
                if (!listenerRegistered) {
                    registerListeners();
                }
            }
        }
    }
    
    /**
     * Called when any constituent token is cancelled.
     * 
     * @param cancelledToken the token that was cancelled
     */
    private void onConstituentTokenCancelled(CancellationToken cancelledToken) {
        // Check if our logical condition is now met
        if (evaluateLogicalOperation()) {
            // We are now cancelled, trigger our own cancellation
            super.cancel();
        }
    }
    
    /**
     * Evaluates the logical operation on all constituent tokens.
     * 
     * @return true if the logical condition is met; false otherwise
     */
    private boolean evaluateLogicalOperation() {
        switch (operation) {
            case ANY:
                return tokens.stream().anyMatch(CancellationToken::isCancelled);
            case ALL:
                return tokens.stream().allMatch(CancellationToken::isCancelled);
            default:
                throw new IllegalStateException("Unknown operation: " + operation);
        }
    }
    
    /**
     * Gets the logical operation used by this composite token.
     * 
     * @return the logical operation
     */
    public LogicalOperation getOperation() {
        return operation;
    }
    
    /**
     * Gets the constituent tokens in this composite.
     * 
     * @return an unmodifiable view of the constituent tokens
     */
    public List<CancellationToken> getTokens() {
        return List.copyOf(tokens);
    }
    
    /**
     * Gets the number of constituent tokens.
     * 
     * @return the number of constituent tokens
     */
    public int getTokenCount() {
        return tokens.size();
    }
    
    /**
     * Gets the number of constituent tokens that are currently cancelled.
     * 
     * @return the number of cancelled constituent tokens
     */
    public int getCancelledTokenCount() {
        return (int) tokens.stream().mapToInt(token -> token.isCancelled() ? 1 : 0).sum();
    }
    
    @Override
    public boolean cancel() {
        // CompositeCancellationToken cannot be directly cancelled
        // It only becomes cancelled when its logical condition is met
        return false;
    }
    
    // Additional utility methods
    
    /**
     * Creates a composite token from a variable number of tokens using ANY logic.
     * This is a convenience method equivalent to {@link #anyOf(CancellationToken...)}.
     * 
     * @param token1 the first token
     * @param token2 the second token
     * @param additionalTokens any additional tokens
     * @return a composite token using ANY (OR) logic
     * @throws IllegalArgumentException if any token is null
     */
    public static CompositeCancellationToken any(CancellationToken token1, CancellationToken token2, CancellationToken... additionalTokens) {
        if (token1 == null || token2 == null) {
            throw new IllegalArgumentException("Tokens cannot be null");
        }
        
        CancellationToken[] allTokens = new CancellationToken[2 + additionalTokens.length];
        allTokens[0] = token1;
        allTokens[1] = token2;
        System.arraycopy(additionalTokens, 0, allTokens, 2, additionalTokens.length);
        
        return anyOf(allTokens);
    }
    
    /**
     * Creates a composite token from a variable number of tokens using ALL logic.
     * This is a convenience method equivalent to {@link #allOf(CancellationToken...)}.
     * 
     * @param token1 the first token
     * @param token2 the second token
     * @param additionalTokens any additional tokens
     * @return a composite token using ALL (AND) logic
     * @throws IllegalArgumentException if any token is null
     */
    public static CompositeCancellationToken all(CancellationToken token1, CancellationToken token2, CancellationToken... additionalTokens) {
        if (token1 == null || token2 == null) {
            throw new IllegalArgumentException("Tokens cannot be null");
        }
        
        CancellationToken[] allTokens = new CancellationToken[2 + additionalTokens.length];
        allTokens[0] = token1;
        allTokens[1] = token2;
        System.arraycopy(additionalTokens, 0, allTokens, 2, additionalTokens.length);
        
        return allOf(allTokens);
    }
    
    @Override
    public String toString() {
        return String.format("CompositeCancellationToken{operation=%s, tokens=%d, cancelled=%d, isCancelled=%s}",
                operation, getTokenCount(), getCancelledTokenCount(), isCancelled());
    }
}