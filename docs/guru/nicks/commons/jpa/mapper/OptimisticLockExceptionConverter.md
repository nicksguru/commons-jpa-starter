# OptimisticLockExceptionConverter

`guru.nicks.commons.jpa.mapper.OptimisticLockExceptionConverter` — module `commons-jpa-starter`.

Exception converter (Spring `Converter`) that maps `jakarta.persistence.OptimisticLockException` — raised when two transactions try to update the same row and the `@Version` check fails on flush — to `ConflictException` (HTTP 409). This is the exception type JPA itself throws; for the Spring-wrapped variant see [ObjectOptimisticLockingFailureExceptionConverter](ObjectOptimisticLockingFailureExceptionConverter.md).

## Overview

- Implements `guru.nicks.commons.exception.ExceptionConverter<OptimisticLockException, ConflictException>` with no extra logic: the interface's default `convert(...)` instantiates the target exception via `guru.nicks.commons.utils.ExceptionUtils.getExceptionFactory(Class)`, wrapping the cause.
- The generic parameters are read reflectively (`getSourceClass()` / `getTargetClass()`), so the registry knows what to convert into what without additional configuration.
- Auto-configured as a bean by `CommonsJpaAutoConfiguration` (`@ConditionalOnMissingBean`); declare your own bean of this type to override.

## Quick Start

```java
import guru.nicks.commons.exception.http.ConflictException;
import guru.nicks.commons.jpa.mapper.OptimisticLockExceptionConverter;
import jakarta.persistence.OptimisticLockException;

@RequiredArgsConstructor
@Service
public class OrderService {

    private final OptimisticLockExceptionConverter converter;

    public ConflictException describe(OptimisticLockException e) {
        return converter.convert(e); // ready for the REST error pipeline (409)
    }
}
```

Normally no code is needed at all: the exception-converter registry applies this bean automatically whenever an `OptimisticLockException` escapes the persistence layer.

## Examples

### End-to-end effect

```java
import guru.nicks.commons.jpa.mapper.OptimisticLockExceptionConverter;
import jakarta.persistence.OptimisticLockException;
import org.springframework.orm.ObjectOptimisticLockingFailureException;

public class Example {
    // Stale entity (version column out of date) flushed by another transaction -> JPA throws
    // OptimisticLockException (sometimes wrapped by Spring into
    // ObjectOptimisticLockingFailureException, handled by the sibling converter):
    //
    // converter.convert(optimisticLockException) -> ConflictException carrying the cause
}
```

### Overriding the bean

```java
@Configuration
public class CustomJpaConfig {
    @Bean
    public OptimisticLockExceptionConverter optimisticLockExceptionConverter() {
        return new OptimisticLockExceptionConverter(); // or a subclass with custom behavior
    }
}
```

## Notes

- **Two exception types, one scenario:** depending on where the failure surfaces you get either `jakarta.persistence.OptimisticLockException` (this converter) or `org.springframework.orm.ObjectOptimisticLockingFailureException` ([ObjectOptimisticLockingFailureExceptionConverter](ObjectOptimisticLockingFailureExceptionConverter.md)) — both map to `ConflictException`, so callers don't need to distinguish.
- **Stateless bean:** safe for concurrent use; one instance per application.
- The raw exception message is never exposed to API callers — the produced `ConflictException` goes through the standard business-error (translation/code) pipeline.

## See Also

- [ObjectOptimisticLockingFailureExceptionConverter](ObjectOptimisticLockingFailureExceptionConverter.md) — the Spring-wrapped sibling
- [DataIntegrityViolationExceptionConverter](DataIntegrityViolationExceptionConverter.md) — constraint-violation sibling
- [CommonsJpaAutoConfiguration](../config/CommonsJpaAutoConfiguration.md) — registers this bean
- [Module README](../../../../../../README.md)
