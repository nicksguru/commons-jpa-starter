# ObjectOptimisticLockingFailureExceptionConverter

`guru.nicks.commons.jpa.mapper.ObjectOptimisticLockingFailureExceptionConverter` — module `commons-jpa-starter`.

Exception converter (Spring `Converter`) that maps `org.springframework.orm.ObjectOptimisticLockingFailureException` — Spring's translation of a failed JPA `@Version` check, typically when `save()` is called on an entity whose version column is stale — to `ConflictException` (HTTP 409). For the raw `jakarta.persistence` variant see [OptimisticLockExceptionConverter](OptimisticLockExceptionConverter.md).

## Overview

- Implements `guru.nicks.commons.exception.ExceptionConverter<ObjectOptimisticLockingFailureException, ConflictException>` with no extra logic: the interface's default `convert(...)` instantiates the target via `guru.nicks.commons.utils.ExceptionUtils.getExceptionFactory(Class)`, wrapping the cause.
- Generic parameters (`getSourceClass()` / `getTargetClass()`) are resolved reflectively, so the exception-converter registry applies it without extra wiring.
- Auto-configured as a bean by `CommonsJpaAutoConfiguration` (`@ConditionalOnMissingBean`); declare your own bean of this type to override.

## Quick Start

```java
import guru.nicks.commons.exception.http.ConflictException;
import guru.nicks.commons.jpa.mapper.ObjectOptimisticLockingFailureExceptionConverter;
import org.springframework.orm.ObjectOptimisticLockingFailureException;

@RequiredArgsConstructor
@Service
public class OrderService {

    private final ObjectOptimisticLockingFailureExceptionConverter converter;

    public ConflictException describe(ObjectOptimisticLockingFailureException e) {
        return converter.convert(e); // ready for the REST error pipeline (409)
    }
}
```

No application code is usually required: the registry picks up the bean and converts the exception wherever Spring's optimistic-locking failure escapes a service method.

## Examples

### When it fires

```java
import org.springframework.orm.ObjectOptimisticLockingFailureException;

public class Example {
    // Two requests load the same entity, both save it. The second save() finds the DB
    // version column already advanced -> Spring Data throws
    // ObjectOptimisticLockingFailureException, which this converter maps to
    // ConflictException. Retry by reloading the entity and reapplying the change.
}
```

### Overriding the bean

```java
@Configuration
public class CustomJpaConfig {
    @Bean
    public ObjectOptimisticLockingFailureExceptionConverter
            objectOptimisticLockingFailureExceptionConverter() {
        return new ObjectOptimisticLockingFailureExceptionConverter(); // or a subclass
    }
}
```

## Notes

- **Version-annotated entities only:** the failure requires an entity with a `@Version` column; without one, last-write-wins and this exception never occurs.
- **Redundant-looking pair is deliberate:** the same logical failure reaches applications as either `jakarta.persistence.OptimisticLockException` or this Spring type depending on the code path; both converters map to `ConflictException` so the REST outcome is identical.
- **Stateless bean:** safe for concurrent use.

## See Also

- [OptimisticLockExceptionConverter](OptimisticLockExceptionConverter.md) — the JPA-native sibling
- [DataIntegrityViolationExceptionConverter](DataIntegrityViolationExceptionConverter.md) — constraint-violation sibling
- [CommonsJpaAutoConfiguration](../config/CommonsJpaAutoConfiguration.md) — registers this bean
- [Module README](../../../../../../README.md)
