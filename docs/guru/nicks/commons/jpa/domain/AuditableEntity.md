# AuditableEntity

`guru.nicks.commons.jpa.domain.AuditableEntity` — module `commons-jpa-starter`.

Abstract `@MappedSuperclass` for JPA entities that keeps track of who and when created/modified them. Extend it when
records need `createdDate` / `lastModifiedDate` timestamps and `createdBy` / `lastModifiedBy` user + trace IDs —
everything is filled automatically at the Hibernate level, without Spring's `@EnableJpaAuditing` machinery.

## Overview

- Four audit properties: `Instant createdDate`, `AuditDetails createdBy`, `Instant lastModifiedDate`,
  `AuditDetails lastModifiedBy` (embedded, `AuditDetails` holds `userId` + `traceId`).
- Filled via `@PrePersist` / `@PreUpdate` JPA callbacks: on insert both creation and modification stamps are set (Spring
  Data's `modifyOnCreate` convention); on update only the modification ones.
- The user principal is read from `SecurityContextHolder`; only `UserDetails` principals are used, others are silently
  skipped.
- Implements `Persistable<ID>`: `isNew()` returns `true` when `getId()` is `null`.
- Convenience helpers `addToCollection(...)` / `removeFromCollection(...)` maintain bidirectional links transparently.
- Lombok `@SuperBuilder` / `@FieldNameConstants` (fetch graphs) / `@EqualsAndHashCode`.

## Quick Start

```java
import guru.nicks.commons.jpa.domain.AuditableEntity;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.FieldNameConstants;

import java.util.UUID;

@Entity
@Table(name = "products")
// goes to _class, excludes package name
@TypeAlias("product")
// avoid overwriting unchanged fields possibly updated by concurrent transactions
@DynamicUpdate
//
@NoArgsConstructor
@Getter
@Setter
// WARNING: associations may not be available; bidirectional ones may cause infinite recursion
@ToString(callSuper = true)
@EqualsAndHashCode(onlyExplicitlyIncluded = true, callSuper = false)
// for fetch graphs
@FieldNameConstants
@SuperBuilder
public class Product extends AuditableEntity<String> {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @EqualsAndHashCode.Include
    @Getter(onMethod_ = @Override)
    private UUID id;

    private String title;
}
```

After saving, `getCreatedDate()`, `getCreatedByUserId()`, `getLastModifiedDate()`, etc. are populated without any code
on your side.

## Examples

### Bidirectional collection links

Instead of manually keeping both sides of a one-to-many in sync, use the protected helpers — the back-reference setter
is invoked only when the collection actually changed:

```java
import guru.nicks.commons.jpa.domain.AuditableEntity;

import java.util.ArrayList;
import java.util.List;

public class Order extends AuditableEntity<Long> {

    private final List<OrderItem> items = new ArrayList<>();

    public void addItem(OrderItem item) {
        addToCollection(items, item, OrderItem::setOrder);
    }

    public void removeItem(OrderItem item) {
        removeFromCollection(items, item, OrderItem::setOrder);
    }
}
```

### Reading audit info

Fluent accessors return `null` (not an exception) when the embedded `AuditDetails` is absent — e.g. for entities saved
without an authenticated principal:

```java
String who = order.getCreatedByUserId();       // e.g. "42", or null if unknown
String trace = order.getCreatedByTraceId();    // trace ID captured at creation time
Instant modified = order.getLastModifiedDate();
```

## Notes

- **How the user is resolved:** `SecurityContextHolder.getContext().getAuthentication().getPrincipal()` must be a
  `UserDetails`; the `userId` is then read from its `id` property (via `AuditDetails`,
  see [AuditDetails](AuditDetails.md)). Non-`UserDetails` principals (anonymous, OAuth2 claims) yield no audit row
  values.
- **No full history:** only creation and last-update info is kept. For a complete audit trail use Hibernate Envers.
- **Timestamps work without `@EnableJpaAuditing`:** Spring's `@CreatedDate` / `@LastModifiedDate` and Hibernate's
  `@CreationTimestamp` / `@UpdateTimestamp` are deliberately not used — with Hibernate 6, Spring auditing rewrites
  `createdDate` whenever a persistent object is referenced by a new non-persistent one, and Hibernate's annotations
  don't support `Instant`.
- **Microsecond precision:** in Postgres, timestamps have microsecond precision, which makes `createdDate` a good
  default sorting field when the primary key is not time-sortable (UUID v7 keys are time-sortable, but exposing creation
  time may be a security/business risk).
- **Don't mark audit fields `@NotNull`:** they are assigned *after* entity validation, so a validation constraint would
  fail on insert.
- **`@ToString` is enabled** and unrolls JPA relationship graphs — handy for debugging, but keep it in mind for
  lazy-loading sessions.
- **Subclasses** should annotate only the primary key with
  `@EqualsAndHashCode(onlyExplicitlyIncluded = true, callSuper = false)`.

## See Also

- [AuditDetails](AuditDetails.md) — the embedded `userId` + `traceId` value object
- [FullTextSearchAwareEntity](FullTextSearchAwareEntity.md) — subclass of this class adding full-text search columns
- [JpaConstants](JpaConstants.md) — handy constants for entity declarations
- `AuditDatesInterceptor` (package `interceptor`) — registered by the auto-configuration;
  see [CommonsJpaAutoConfiguration](../config/CommonsJpaAutoConfiguration.md)
- [Module README](../../../../../../README.md)
