# AGENTS.md

This file provides guidance to Coding Agents when working with code in this repository.

## Project Overview

This is `CancellationToken4J`, a lightweight Java library providing thread-safe cooperative cancellation tokens for Java applications. It offers seamless integration with existing `Supplier<Boolean>` patterns, `CompletableFuture`, and provides powerful composition capabilities for complex cancellation scenarios.

## Maven Commands

- **Build**: `mvn compile` or `mvn package`
- **Test**: `mvn test`
- **Clean build**: `mvn clean package`
- **Install locally**: `mvn install`
- **Generate sources**: `mvn source:jar`
- **Generate Javadoc**: `mvn javadoc:jar`

## Core Architecture

The library follows a cooperative cancellation model with these key abstractions:

### Main Classes
- **`CancellationToken`**: Immutable, thread-safe token for checking cancellation status. Provides `isCancelled()`, `throwIfCancelled()`, and `onCancelled()` methods.
- **`CancellationTokenSource`**: Factory for creating and managing cancellation tokens. Supports immediate and delayed cancellation.
- **`CancellationException`**: Exception thrown when operations are cancelled. Compatible with existing `OnCanceledException` patterns.
- **`CompositeCancellationToken`**: Combines multiple tokens using AND/OR logic for complex cancellation scenarios.

### Key Patterns
1. **Basic Usage**: Create `CancellationTokenSource`, get token, pass to operations, check `isCancelled()` or call `throwIfCancelled()`
2. **Timeout Cancellation**: Use `CancellationTokenSource.create(Duration)` for automatic timeout-based cancellation
3. **Composite Tokens**: Use `CompositeCancellationToken.anyOf()` or `allOf()` to combine multiple cancellation conditions
4. **Integration**: Use `CancellationToken.fromSupplier()` or `fromCompletableFuture()` for existing API integration

### Thread Safety
- All classes are fully thread-safe without external synchronization
- Uses `AtomicBoolean` for cancellation state management
- `ConcurrentLinkedQueue` for listener callbacks
- Lock-free algorithms for optimal performance

### Design Principles
- **Cooperative**: Operations voluntarily check and respond to cancellation
- **Immutable**: Tokens are immutable once created
- **Composable**: Tokens can be combined using logical operations
- **Compatible**: Integrates with existing `Supplier<Boolean>` patterns
- **Zero Dependencies**: Pure Java implementation

## Dependencies
- **Runtime**: No external dependencies (pure Java)
- **Test**: JUnit 5 for testing (`org.junit.jupiter`)

## Usage Examples

### Basic Token Usage
```java
// Create a token source
CancellationTokenSource source = CancellationTokenSource.create();
CancellationToken token = source.getToken();

// Use in long-running operation
public void doWork(CancellationToken token) throws CancellationException {
    while (!token.isCancelled()) {
        processItem();
        token.throwIfCancelled("Work was cancelled");
    }
}

// Cancel from another thread
source.cancel();
```

### Timeout-Based Cancellation
```java
// Create token with 30-second timeout
CancellationTokenSource source = CancellationTokenSource.create(Duration.ofSeconds(30));
CancellationToken token = source.getToken();

doLongRunningWork(token);
```

### Integration with Existing APIs
```java
// Convert to Supplier<Boolean> for existing APIs
Supplier<Boolean> cancelSupplier = token.asSupplier();
legacyApi.doWork(cancelSupplier);

// Create token from existing supplier
Supplier<Boolean> existingSupplier = () -> someCondition;
CancellationToken token = CancellationToken.fromSupplier(existingSupplier);

// Create token from CompletableFuture
CompletableFuture<String> future = CompletableFuture.supplyAsync(() -> "result");
CancellationToken token = CancellationToken.fromCompletableFuture(future);
```

### Composite Tokens
```java
// ANY logic - cancelled when either token is cancelled
CancellationToken anyToken = CompositeCancellationToken.anyOf(timeoutToken, userToken);

// ALL logic - cancelled when both tokens are cancelled
CancellationToken allToken = CompositeCancellationToken.allOf(condition1Token, condition2Token);
```

## Java Version
Requires Java 21+ (configured with `maven.compiler.release=21`)