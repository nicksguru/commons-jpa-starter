# JpaInference

`guru.nicks.commons.jpa.JpaInference` — module `commons-jpa-starter`.

Utility bean for inferring JPA table and column names from entity metadata (respecting `@Table` / `@Column` annotations and Hibernate's camelCase-to-snake_case fallback), plus a helper to run code with auto-flush disabled. Reach for it when writing raw SQL (reports, projections, native queries) and you need the real DB table/column names without hard-coding them.

## Overview

- Instantiated as a bean by [CommonsJpaAutoConfiguration](config/CommonsJpaAutoConfiguration.md) with a shared `EntityManager` and Spring `Environment` (Spring Boot 4 no longer exposes the shared `EntityManager` as a bean, so the starter creates it).
- `getTableName(Class<?>)` — explicit `@Table(name)` (honoring SQL quoting) or the JPA metamodel entity name converted to snake_case.
- `getColumnName(Class<?>, String)` — explicit `@Column(name)` searched through the class hierarchy (superclasses, not interfaces), else snake_case of the field name.
- `toEscapedSnakeCaseColumnName(String)` — camelCase → snake_case (matches the Hibernate 6 default naming), escaped/backtick-quoted when needed via Hibernate's `Identifier`.
- `withoutAutoFlushMode(Supplier<T>)` — temporarily sets the Hibernate session flush mode to `COMMIT`, preventing unintended flushes before a specific operation.
- Active SQL dialect: `getSqlDialect()` returns an [EnhancedSqlDialect](domain/EnhancedSqlDialect.md), configured via the property `app.database.dialect` (`SQL_DIALECT_PROPERTY_NAME`), default `EnhancedSqlDialect.POSTGRES` (`DEFAULT_SQL_DIALECT`).

## Quick Start

```java
import guru.nicks.commons.jpa.JpaInference;
import guru.nicks.commons.jpa.domain.EnhancedSqlDialect;

import guru.nicks.commons.jpa.domain.Product;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class ProductReportDao {

    private final JpaInference jpaInference;

    public String buildCountSql() {
        String table = jpaInference.getTableName(Product.class);
        String column = jpaInference.getColumnName(Product.class, "createdDate");

        return "SELECT COUNT(*) FROM " + table + " WHERE " + column + " >= ?";
        // -> SELECT COUNT(*) FROM product WHERE created_date >= ?
    }
}
```

## Examples

### Table name with an explicit `@Table`

```java
import guru.nicks.commons.jpa.JpaInference;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;

@Entity
@Table(name = "order_items")
class OrderItem {
}

// jpaInference.getTableName(OrderItem.class)
// -> "order_items"   (rendered through Hibernate's Identifier, quoting applied if needed)
```

Without `@Table`, the JPA metamodel entity name (the class name, or the `@Entity(name = ...)` value) is converted to snake_case: a class named `OrderItem` yields `order_item`.

### Column lookup through the hierarchy

`@Column` declared on a parent class is found too — the search walks `getSuperclass()` until the field is declared:

```java
import guru.nicks.commons.jpa.JpaInference;
import guru.nicks.commons.jpa.domain.AuditableEntity;

public class User extends AuditableEntity<Long> {
    private String email;
}

// jpaInference.getColumnName(User.class, "createdDate")  -> "created_date"
//   (field comes from AuditableEntity, no explicit @Column -> snake_case fallback)
```

### Name inference for native SQL

`toEscapedSnakeCaseColumnName` is the same conversion the fallback uses, handy when building SQL fragments from DTO field names:

```java
import guru.nicks.commons.jpa.JpaInference;

String col = jpaInference.toEscapedSnakeCaseColumnName("shippingAddressLine1");
// -> "shipping_address_line1"
```

### Skipping auto-flush before a pre-check

Flush mode `AUTO` flushes pending changes before *any* query — so checking "does this email already exist?" before saving would flush (and violate the unique constraint) before your code can map the failure to a meaningful `EmailAlreadyExistsException`. Disable auto-flush for the pre-check:

```java
import guru.nicks.commons.jpa.JpaInference;

import guru.nicks.commons.exception.user.EmailAlreadyExistsException;
import guru.nicks.commons.utils.TransformUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class RegistrationService {

    private final JpaInference jpaInference;
    private final UserRepository userRepository;

    public User register(User newUser) {
        Boolean exists = jpaInference.withoutAutoFlushMode(
                () -> userRepository.existsByEmail(newUser.getEmail()));

        if (exists) {
            throw new EmailAlreadyExistsException();
        }

        return userRepository.save(newUser);
    }
}
```

`TransformUtils.toSupplier(Runnable)` converts a no-result lambda if you don't need a return value.

## Notes

- **Dialect selection happens once:** `sqlDialect` is read from `app.database.dialect` in a `@PostConstruct` hook and logged (`"Using SQL dialect ..."`); pass the enum *name* (e.g. `POSTGRES`) as the property value. `JpaInference.DEFAULT_SQL_DIALECT` is what entities typically use when they need `EnhancedSqlDialect.getMaxFullTextSearchDataLength()` without DI.
- **Entity name, not class name:** `getTableName` falls back to the JPA metamodel entity name, which differs from the class name when `@Entity(name = ...)` is set.
- **Interfaces are skipped:** `getColumnName` walks superclasses only — interface default fields cannot exist, so they are not searched.
- **Flush mode is always restored:** `withoutAutoFlushMode` resets the previous flush mode in a `finally` block, even if the supplier threw.
- **Quoting:** inferred and explicit names are rendered through Hibernate's `Identifier.toIdentifier(...).render()`, which quotes when the name requires it (reserved words, mixed case).

## See Also

- [EnhancedSqlDialect](domain/EnhancedSqlDialect.md) — the dialect enum returned by `getSqlDialect()`
- [CommonsJpaAutoConfiguration](config/CommonsJpaAutoConfiguration.md) — how this bean is constructed
- [FullTextSearchAwareEntity](domain/FullTextSearchAwareEntity.md) — uses `DEFAULT_SQL_DIALECT` for its data-length cap
- [EnhancedJpaRepository](repository/EnhancedJpaRepository.md) — repositories that rely on name inference
- [Module README](../../../../../README.md)
