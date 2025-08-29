# Changelog

All notable changes to this project will be documented in this file.

## [1.0.5] - 2025-08-28
### Added
- Initial release of CancellationToken4J library
- `CancellationToken` - Thread-safe immutable cancellation tokens
- `CancellationTokenSource` - Factory for creating and managing cancellation tokens
- `CancellationException` - Exception for cooperative cancellation (compatible with OnCanceledException pattern)
- `CompositeCancellationToken` - Combines multiple tokens with AND/OR logic
- Static factory methods: `CancellationToken.none()`, `cancelled()`, `fromSupplier()`, `fromCompletableFuture()`
- Timeout-based cancellation via `CancellationTokenSource.create(Duration)`
- Cancellation listener support via `onCancelled(Consumer<CancellationToken>)`
- Integration with `Supplier<Boolean>` patterns via `asSupplier()`
- Integration with `CompletableFuture` cancellation
- AutoCloseable support for automatic resource cleanup
- Thread-safe implementation with lock-free algorithms
- Zero external runtime dependencies
