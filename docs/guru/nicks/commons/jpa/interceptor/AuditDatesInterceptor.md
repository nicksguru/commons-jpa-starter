# AuditDatesInterceptor

`guru.nicks.commons.jpa.interceptor.AuditDatesInterceptor` — module `commons-jpa-starter`.

Hibernate `Interceptor` that fills in `createdDate` / `lastModifiedDate` of [AuditableEntity](../domain/AuditableEntity.md) right before `INSERT` and `UPDATE`, but only when the values are still `null`. You normally never touch it: the starter registers it automatically — it exists to restore behavior Hibernate 7.2 lost.

## Overview

- Restores the Hibernate 6 behavior lost in Hibernate 7.2: entities with manually assigned IDs (natural keys) are saved via `merge()`, and Hibernate 7.2 no longer runs the 'save' lifecycle for transient instances on this path — `@PrePersist` never fires, so `createdDate` stays `null` and the `INSERT` violates the `NOT NULL` constraint.
- Hooks `onSave` and `onFlushDirty`, scanning the entity state for the `createdDate` / `lastModifiedDate` properties and replacing `null` values with `Instant.now()`.
- Keeps the in-session state consistent: besides the state array passed by Hibernate, the entity field itself is updated.
- No-op when dates are already set — by `@PrePersist`/`@PreUpdate` callbacks or explicitly.
- Stateless and thread-safe: a single instance is shared by all Hibernate sessions.
- Only touches [AuditableEntity](../domain/AuditableEntity.md) subclasses; all other entities pass through untouched.

## Quick Start

Nothing to do — `CommonsJpaAutoConfiguration` registers the interceptor for the primary `DataSource` via a `HibernatePropertiesCustomizer` (bean name `auditDatesCustomizer`, overridable with `@ConditionalOnMissingBean` semantics):

```java
// AuditableEntity subclass with a manually assigned (natural) ID, saved through merge():
entity.setCode("PRD-001");            // ID assigned manually -> @PrePersist may not fire
repository.save(entity);
// entity.getCreatedDate() != null — filled by this interceptor if @PrePersist was skipped
```

## Examples

### Replacing the bean (custom audit handling)

To customize, define your own `auditDatesCustomizer` bean; the starter's one backs off:

```java
@Bean
public HibernatePropertiesCustomizer auditDatesCustomizer() {
    return hibernateProperties ->
            hibernateProperties.put(SessionEventSettings.INTERCEPTOR, new AuditDatesInterceptor());
}
```

### What it fills

On save/flush-dirty of an [AuditableEntity](../domain/AuditableEntity.md), per property:

- `createdDate == null` → set to `Instant.now()`
- `lastModifiedDate == null` → set to `Instant.now()`

Both the Hibernate state array and the entity bean (`setCreatedDate` / `setLastModifiedDate`) are updated, and Hibernate is told whether anything changed.

## Notes

- **Primary DataSource only:** the auto-configured customizer applies to the primary `DataSource`; multi-tenant `EntityManagerFactory`s built by `guru.nicks.commons` don't get this interceptor automatically.
- **No-op on the happy path:** when `@PrePersist`/`@PreUpdate` callbacks (declared in [AuditableEntity](../domain/AuditableEntity.md)) run normally, the dates are already set and the interceptor changes nothing.
- The property names matched are the literal strings `"createdDate"` and `"lastModifiedDate"` — the property names declared in [AuditableEntity](../domain/AuditableEntity.md).

## See Also

- [AuditableEntity](../domain/AuditableEntity.md) — the entity base class whose dates are filled
- [CommonsJpaAutoConfiguration](../config/CommonsJpaAutoConfiguration.md) — registers this interceptor
- [AuditDetails](../domain/AuditDetails.md) — the embedded "who" counterpart filled by `@PrePersist`/`@PreUpdate`
- [Module README](../../../../../../README.md)
