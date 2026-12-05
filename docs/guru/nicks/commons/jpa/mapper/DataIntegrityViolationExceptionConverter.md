# DataIntegrityViolationExceptionConverter

`guru.nicks.commons.jpa.mapper.DataIntegrityViolationExceptionConverter` — module `commons-jpa-starter`.

Exception converter (Spring `Converter`) that maps `org.springframework.dao.DataIntegrityViolationException` — what JPA raises on violated DB constraints — to business exceptions: `AlreadyExistsException` when the driver message reports a duplicate key, `ConflictException` otherwise. It is part of the module's exception-to-HTTP pipeline, so REST callers receive a proper 409 (or "already exists") error instead of a raw 500.

## Overview

- Implements `guru.nicks.commons.exception.ExceptionConverter<DataIntegrityViolationException, ConflictException>`; the target class is derived from the generic parameter.
- `convert(DataIntegrityViolationException cause)` inspects the exception message: containing `duplicate key value` → `new AlreadyExistsException(cause)`; anything else → the interface default, which instantiates `ConflictException` via `guru.nicks.commons.utils.ExceptionUtils.getExceptionFactory(Class)`, wrapping the cause.
- Exception messages are never revealed to the API caller by the underlying converter registry — errors carry translation-ready codes instead.
- Auto-configured as a bean by `CommonsJpaAutoConfiguration` (`@ConditionalOnMissingBean`) — declare your own bean of this type to override it.

## Quick Start

```java
import guru.nicks.commons.exception.BusinessException;
import guru.nicks.commons.jpa.mapper.DataIntegrityViolationExceptionConverter;
import org.springframework.dao.DataIntegrityViolationException;

@RequiredArgsConstructor
@Service
public class UserService {

    private final DataIntegrityViolationExceptionConverter converter;

    public BusinessException describe(DataIntegrityViolationException e) {
        return converter.convert(e);
        // message contains 'duplicate key value' -> AlreadyExistsException
        // otherwise                             -> ConflictException
    }
}
```

In production the conversion normally happens automatically: the exception-converter registry picks up every `ExceptionConverter` bean and applies it to matching exceptions before they reach the REST layer.

## Examples

### Duplicate-key branch

```java
import guru.nicks.commons.exception.AlreadyExistsException;
import guru.nicks.commons.exception.http.ConflictException;
import guru.nicks.commons.jpa.mapper.DataIntegrityViolationExceptionConverter;
import org.springframework.dao.DataIntegrityViolationException;

public class Example {
    public void handle(DataIntegrityViolationException e,
            DataIntegrityViolationExceptionConverter converter) {
        BusinessException mapped = converter.convert(e);

        if (mapped instanceof AlreadyExistsException) {
            // e.g. unique index violation on a natural key
        } else if (mapped instanceof ConflictException) {
            // e.g. foreign-key / check / NOT NULL violation
        }
    }
}
```

### Overriding the bean

```java
@Configuration
public class CustomJpaConfig {
    @Bean
    public DataIntegrityViolationExceptionConverter dataIntegrityViolationExceptionConverter() {
        return new DataIntegrityViolationExceptionConverter(); // or your subclass
    }
}
```

## Notes

- **Message-based detection:** the duplicate-key branch matches the literal substring `duplicate key value` in `getMessage()` (a `null` message or exception falls through to the default `ConflictException`). The wording is driver/dialect-dependent — verify it for your database before relying on the `AlreadyExistsException` branch.
- To find *which* constraint was violated (rather than just converting the exception), use `guru.nicks.commons.jpa.utils.DataIntegrityViolationUtils.isViolationOf(...)` — see [DataIntegrityViolationUtils](../utils/DataIntegrityViolationUtils.md).
- The converter is stateless; a single bean serves the whole application.

## See Also

- [DataIntegrityViolationUtils](../utils/DataIntegrityViolationUtils.md) — identify the violated constraint by name
- [OptimisticLockExceptionConverter](OptimisticLockExceptionConverter.md), [ObjectOptimisticLockingFailureExceptionConverter](ObjectOptimisticLockingFailureExceptionConverter.md) — sibling converters
- [CommonsJpaAutoConfiguration](../config/CommonsJpaAutoConfiguration.md) — registers this bean
- [Module README](../../../../../../README.md)
