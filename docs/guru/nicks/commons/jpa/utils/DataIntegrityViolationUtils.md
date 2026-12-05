# DataIntegrityViolationUtils

`guru.nicks.commons.jpa.utils.DataIntegrityViolationUtils` — module `commons-jpa-starter`.

Static utility for inspecting `DataIntegrityViolationException`s raised by the persistence layer: find out whether a failed `INSERT`/`UPDATE` was caused by a specific DB constraint, identified by (a fragment of) its name. Use it to translate raw constraint violations into precise business errors.

## Overview

- Single method: `isViolationOf(DataIntegrityViolationException exception, String constraintNameFragment)`.
- Case-insensitive substring match (`org.apache.commons.lang3.Strings.CI.contains`) over **the entire cause chain**, including the exception itself — the driver-reported constraint name may surface in the message of any wrapped layer (commonly `java.sql.SQLException` or a Hibernate `ConstraintViolationException`).
- Designed for rename-stable fragments: `_email` matches any `idx_<table>_email` unique index regardless of the table name — resilient to table renames and multi-tenant schemas.
- `@UtilityClass`: all members static; not instantiable.

## Quick Start

```java
import guru.nicks.commons.jpa.utils.DataIntegrityViolationUtils;
import org.springframework.dao.DataIntegrityViolationException;

try {
    userRepository.save(user);
} catch (DataIntegrityViolationException e) {
    if (DataIntegrityViolationUtils.isViolationOf(e, "_email")) {
        throw new EmailAlreadyRegisteredException(); // unique index idx_users_email (or similar)
    }
    throw e;
}
```

## Examples

### Distinguishing constraints

```java
import guru.nicks.commons.jpa.utils.DataIntegrityViolationUtils;
import org.springframework.dao.DataIntegrityViolationException;

public class Example {
    public void classify(DataIntegrityViolationException e) {
        if (DataIntegrityViolationUtils.isViolationOf(e, "_email")) {
            // unique email violated
        } else if (DataIntegrityViolationUtils.isViolationOf(e, "fk_order_customer")) {
            // foreign key to the customer table violated
        } else {
            // some other constraint (NOT NULL, CHECK, ...)
        }
    }
}
```

### Choosing stable fragments

```java
// constraint: UNIQUE index "idx_2026_users_email"  -> fragment "_email" survives renames
// constraint: CHECK "chk_order_total_positive"     -> fragment "order_total" also works
DataIntegrityViolationUtils.isViolationOf(e, "_email");
```

## Notes

- **Substring, not equality:** the fragment must be unique enough within your constraint names — `_email` would also match a `chk_email_format` CHECK constraint; pick fragments (and naming conventions) accordingly.
- **Message-based detection:** the check relies on the constraint name appearing in some exception message down the cause chain — true for PostgreSQL and most JDBC drivers' constraint violations; an exception with no matching message anywhere in its chain returns `false`.
- **Case-insensitive on purpose:** DB constraint names are case-insensitive identifiers (often uppercased by drivers), so the comparison is too.
- For coarser mapping (duplicate key → `AlreadyExistsException`, everything else → `ConflictException`) see [DataIntegrityViolationExceptionConverter](../mapper/DataIntegrityViolationExceptionConverter.md).

## See Also

- [DataIntegrityViolationExceptionConverter](../mapper/DataIntegrityViolationExceptionConverter.md) — coarse exception-to-business-error mapping
- [CommonsJpaAutoConfiguration](../config/CommonsJpaAutoConfiguration.md) — module wiring overview
- [Module README](../../../../../../README.md)
