# AuditDetails

`guru.nicks.commons.jpa.domain.AuditDetails` — module `commons-jpa-starter`.

`@Embeddable` value object holding audit authorship: `userId` and `traceId`. It is embedded four times per [AuditableEntity](AuditableEntity.md) (`createdBy`, `lastModifiedBy`), but can also be used standalone wherever "who did it, with which trace" needs persisting.

## Overview

- `userId` — may reference a user that has since been deleted; not recommended for a DB foreign-key constraint.
- `traceId` — taken from the logging MDC (`LogContext.TRACE_ID`) at construction time, so audit rows are correlate-able with log output.
- Constructor from `UserDetails`: reads `traceId` from the MDC and `userId` from the `id` property of the `UserDetails` (reflectively, via Commons BeanUtils).
- Lombok `@Getter` / `@Setter` / `@ToString`, `@FieldNameConstants` (for entity graphs), `Serializable`.

## Quick Start

```java
import guru.nicks.commons.jpa.domain.AuditDetails;

import org.springframework.security.core.userdetails.UserDetails;

AuditDetails details = new AuditDetails(userDetails);
// details.getUserId()    -> 'id' property of the UserDetails (as String), or null
// details.getTraceId()   -> current LogContext.TRACE_ID value, or null
```

You rarely construct it yourself: `AuditableEntity` fills its embedded instances automatically on insert/update.

## Examples

### Embedded in a custom entity

```java
import guru.nicks.commons.jpa.domain.AuditDetails;

import jakarta.persistence.AttributeOverride;
import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;

@Entity
public class Document {

    @Embedded
    @AttributeOverride(name = "userId", column = @Column(name = "uploaded_by_user_id"))
    @AttributeOverride(name = "traceId", column = @Column(name = "uploaded_by_trace_id"))
    private AuditDetails uploadedBy;
}
```

The `@AttributeOverride` pattern is exactly what `AuditableEntity` uses internally to map `created_by_user_id`, `created_by_trace_id`, `last_modified_by_user_id`, `last_modified_by_trace_id`.

### From a `UserDetails` without an `id` property

`UserDetails` itself has no `id` property, but subclasses usually do. Missing property / read errors are logged and ignored — the object is still constructed, with `userId` left `null`:

```java
import guru.nicks.commons.jpa.domain.AuditDetails;

import org.springframework.security.core.userdetails.User;

AuditDetails details = new AuditDetails(
        User.withUsername("admin").password("x").roles("ADMIN").build());
// details.getUserId() -> null: Spring's User has no 'id' property
```

## Notes

- **No foreign key on `userId`:** the ID is kept even when the user has been deleted (it is a historical record, not a live reference).
- **`userId` comes from reflection:** the constructor calls `PropertyUtils.getProperty(userDetails, "id")`; the value is converted with `Objects.toString(..., null)`. Only the property literally named `id` is looked up.
- **`traceId` vs `userId` failure modes differ:** a missing MDC value just yields `null`, while a reflection failure is logged with `log.error` and still yields `null` — neither throws.
- **Column mapping is the embedder's job:** as an `@Embeddable` it has no column names of its own; use `@AttributeOverride` (as `AuditableEntity` does) when embedding more than once.

## See Also

- [AuditableEntity](AuditableEntity.md) — embeds four instances of this class and fills them automatically
- [CommonsJpaAutoConfiguration](../config/CommonsJpaAutoConfiguration.md) — exposes the `AuditDetailsMapper` bean
- [AuditDetailsMapper](../mapper/AuditDetailsMapper.md) — MapStruct mapper for this type
- Cucumber tests: [AuditDetails.feature](../../../../../../src/test/resources/cucumber/AuditDetails.feature)
- [Module README](../../../../../../README.md)
