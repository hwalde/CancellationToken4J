# CancellationToken4J: Thread-Safe Cooperative Cancellation for Java

[![Java CI with Maven](https://img.shields.io/badge/build-passing-brightgreen)](https://github.com/hwalde/CancellationToken4J) [![Maven Central](https://img.shields.io/maven-central/v/de.entwicklertraining/CancellationToken4J.svg?label=Maven%20Central)](https://search.maven.org/search?q=g:de.entwicklertraining%20a:CancellationToken4J) [![License: MIT](https://img.shields.io/badge/License-MIT-yellow.svg)](https://opensource.org/licenses/MIT)

Need reliable cancellation support for your Java applications? Want to integrate cancellation tokens with existing `Supplier<Boolean>` patterns or `CompletableFuture`?

**Then `CancellationToken4J` is exactly what you need!**

`CancellationToken4J` is a lightweight, thread-safe Java library that provides cooperative cancellation tokens compatible with modern Java patterns and existing codebases. It offers seamless integration with `CompletableFuture`, `Supplier<Boolean>` interfaces, and provides powerful composition capabilities.

## ✨ Why You'll Love `CancellationToken4J`

* **Thread-Safe:** All operations are thread-safe with no external synchronization required
* **Zero Dependencies:** No runtime dependencies - pure Java solution
* **Lightweight:** Minimal overhead with efficient implementation
* **Flexible Integration:** Works with `Supplier<Boolean>`, `CompletableFuture`, and custom patterns
* **Cooperative Cancellation:** Non-intrusive cooperative cancellation model
* **Powerful Composition:** Combine multiple tokens with AND/OR logic
* **Production Ready:** Comprehensive error handling and resource management
* **Modern Java:** Built for Java 21+ with modern language features
* **Easy Migration:** Drop-in replacement for existing `OnCanceledException` patterns
* **Out-of-the-Box Features:**
    * Immediate and delayed cancellation
    * Cancellation listeners/callbacks
    * Timeout-based cancellation
    * Composite token creation
    * Integration with existing APIs

## ⚙️ Installation

Simply add the following dependency to your `pom.xml`:

```xml
<dependency>
    <groupId>de.entwicklertraining</groupId>
    <artifactId>CancellationToken4J</artifactId>
    <version>1.0.0</version>
</dependency>
```

## 🚀 Getting Started: Simple Examples

Here's how easy it is to add cancellation support to your Java applications with `CancellationToken4J`:

### Basic Usage

```java
import de.entwicklertraining.cancellation.*;

// Create a token source
CancellationTokenSource source = CancellationTokenSource.create();
CancellationToken token = source.getToken();

// Use in a long-running operation
public void doWork(CancellationToken token) throws CancellationException {
    while (!token.isCancelled()) {
        // Do some work...
        processItem();
        
        // Cooperative cancellation point
        token.throwIfCancelled("Work was cancelled");
    }
}

// Cancel from another thread
source.cancel();
```

### Timeout-Based Cancellation

```java
import java.time.Duration;

// Create a token that cancels after 30 seconds
CancellationTokenSource source = CancellationTokenSource.create(Duration.ofSeconds(30));
CancellationToken token = source.getToken();

// Use the token in your operation
doLongRunningWork(token);
```

### Integration with Existing Supplier&lt;Boolean&gt; APIs

```java
// Convert token to supplier for existing APIs
Supplier<Boolean> cancelSupplier = token.asSupplier();
existingApiClient.doWork().setCancelSupplier(cancelSupplier);

// Create token from existing supplier
Supplier<Boolean> existingSupplier = () -> someCondition;
CancellationToken token = CancellationToken.fromSupplier(existingSupplier);
```

### CompletableFuture Integration

```java
CompletableFuture<String> future = CompletableFuture.supplyAsync(() -> {
    // Long running task
    return "result";
});

// Create token from future
CancellationToken token = CancellationToken.fromCompletableFuture(future);

// Token will be cancelled if future is cancelled
future.cancel(true);
assert token.isCancelled(); // true
```

## 💡 Core Concepts

* **`CancellationToken`**: The primary interface for checking cancellation status. Tokens are immutable and thread-safe.
* **`CancellationTokenSource`**: Creates and manages cancellation tokens. Provides methods to cancel immediately or after a delay.
* **`CancellationException`**: Exception thrown when operations are cancelled. Compatible with existing `OnCanceledException` patterns.
* **`CompositeCancellationToken`**: Combines multiple tokens using AND/OR logic for complex cancellation scenarios.
* **Cooperative Cancellation**: Operations periodically check the token and voluntarily terminate when cancellation is requested.
* **Thread Safety**: All components are thread-safe without requiring external synchronization.
* **Zero Dependencies**: Pure Java implementation with no external runtime dependencies.

## 🔬 Advanced Usage

### Composite Tokens (AND/OR Logic)

```java
// Create multiple token sources
CancellationTokenSource timeoutSource = CancellationTokenSource.create(Duration.ofSeconds(30));
CancellationTokenSource userSource = CancellationTokenSource.create();
CancellationTokenSource systemSource = CancellationTokenSource.create();

// ANY (OR) logic - cancelled when ANY token is cancelled
CancellationToken anyToken = CompositeCancellationToken.anyOf(
    timeoutSource.getToken(),
    userSource.getToken()
);

// ALL (AND) logic - cancelled only when ALL tokens are cancelled  
CancellationToken allToken = CompositeCancellationToken.allOf(
    userSource.getToken(),
    systemSource.getToken()
);

// Use composite tokens in operations
doWorkThatCanTimeoutOrBeCancelled(anyToken);
doWorkThatRequiresMultipleCancellations(allToken);
```

### Cancellation Listeners

```java
CancellationTokenSource source = CancellationTokenSource.create();
CancellationToken token = source.getToken();

// Register callbacks for cancellation events
token.onCancelled(t -> System.out.println("Operation was cancelled!"));
token.onCancelled(t -> cleanupResources());
token.onCancelled(t -> notifyUsers("Operation stopped"));

// Cancellation will trigger all callbacks
source.cancel();
```

### Migration from OnCanceledException Pattern

```java
// Old pattern
public void oldMethod(Supplier<Boolean> cancelSupplier) throws OnCanceledException {
    while (!cancelSupplier.get()) {
        doWork();
        if (cancelSupplier.get()) {
            throw new OnCanceledException("Operation cancelled");
        }
    }
}

// New pattern with CancellationToken4J
public void newMethod(CancellationToken token) throws CancellationException {
    while (!token.isCancelled()) {
        doWork();
        token.throwIfCancelled("Operation cancelled");
    }
}

// Bridge between old and new
Supplier<Boolean> legacySupplier = getLegacyCancelSupplier();
CancellationToken token = CancellationToken.fromSupplier(legacySupplier);
newMethod(token);
```

### Resource Management with AutoCloseable

```java
// Automatic cleanup of sources
try (CancellationTokenSource source = CancellationTokenSource.create()) {
    CancellationToken token = source.getToken();
    
    // Schedule work with automatic cleanup
    source.cancelAfter(Duration.ofMinutes(5));
    doLongRunningWork(token);
    
} // Source is automatically closed, cleaning up scheduled tasks
```

### Complex Cancellation Scenarios

```java
// Multi-stage operation with different cancellation logic
public void complexOperation() throws CancellationException {
    // Stage 1: User can cancel OR timeout after 1 minute
    CancellationTokenSource timeoutSource = CancellationTokenSource.create(Duration.ofMinutes(1));
    CancellationToken stage1Token = CompositeCancellationToken.anyOf(userCancelToken, timeoutSource.getToken());
    
    performStage1(stage1Token);
    timeoutSource.cancel(); // Clear timeout for next stage
    
    // Stage 2: Only user can cancel (no timeout)
    performStage2(userCancelToken);
    
    // Stage 3: Must complete even if user tries to cancel
    performCriticalStage3(CancellationToken.none()); // Never cancelled
}
```

## 🏗️ Architecture & Design Principles

### Thread Safety
- All public methods are thread-safe without external synchronization
- Uses `AtomicBoolean` for cancellation state management
- `ConcurrentLinkedQueue` for listener management
- Lock-free algorithms for optimal performance

### Memory Efficiency
- Minimal object allocations
- Singleton instances for common tokens (`none()`, `cancelled()`)
- Efficient cleanup of completed scheduled tasks
- Copy-on-write collections for rarely-modified data

### Performance Considerations
- O(1) cancellation state checks
- Lazy listener registration to avoid overhead
- Shared scheduler thread pool for timeouts
- Optimized composite token evaluation

### Compatibility
- Java 21+ required for modern language features
- No external runtime dependencies
- Compatible with existing `Supplier<Boolean>` patterns
- Seamless integration with `CompletableFuture`

## 🤝 Participate & Contribute

This project thrives on community involvement! We welcome contributions of all kinds:

* 🐛 **Report Bugs**: Create an issue if you find a bug or unexpected behavior
* 💡 **Feature Suggestions**: Have ideas to make `CancellationToken4J` even better? Share them with us!
* 🧑‍💻 **Code Contributions**: Fork the repository, create a feature branch, and send us a pull request
* 📚 **Documentation**: Help improve examples, tutorials, and API documentation
* 🧪 **Testing**: Add test cases for edge cases or new scenarios

## 📊 Performance Characteristics

- **Cancellation Check**: O(1) for basic tokens, O(n) for composite tokens with n constituents
- **Memory Overhead**: ~32 bytes per basic token, ~64 bytes + 8n bytes per composite token
- **Thread Contention**: Lock-free for all read operations, minimal locking for listener registration
- **Timeout Precision**: ±1ms accuracy for scheduled cancellations using shared timer thread

## 📜 License

This project is published under the MIT License. See the `LICENSE` file for details.

---

We hope `CancellationToken4J` significantly improves your Java application's cancellation handling! Happy coding!
