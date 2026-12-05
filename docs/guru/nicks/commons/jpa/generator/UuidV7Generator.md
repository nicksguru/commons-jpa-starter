# UuidV7Generator

`guru.nicks.commons.jpa.generator.UuidV7Generator` — module `commons-jpa-starter`.

Hibernate `@IdGeneratorType` annotation for `UUID`-typed entity ID columns: generates a UUIDv7 that is time-sortable (millisecond timestamp prefix) and sortable within the same millisecond (incrementing counter with a random initial value each milli). Use it when the ID column is a native `uuid` type rather than a `String`.

## Overview

- Annotates the `@Id` field directly (`@IdGeneratorType(UuidV7GeneratorImpl.class)` is meta-annotated; no `@GenericGenerator` wiring needed).
- ID property must be `java.util.UUID` (validated at generator construction — unlike the Crockford variants, which require `String`).
- Runs on `INSERT_ONLY`; an already-set non-null ID is returned untouched.
- Time-sortability gives B-tree indexes good insert locality; the counter keeps values ordered even for rows created in the same millisecond.

## Quick Start

```java
import guru.nicks.commons.jpa.generator.UuidV7Generator;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;

import java.util.UUID;

@Entity
public class Order {

    @Id
    @UuidV7Generator
    private UUID id;   // native uuid column (e.g. Postgres)
}
```

## Examples

### Preserving pre-set IDs

```java
import guru.nicks.commons.jpa.generator.UuidV7Generator;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;

import java.util.UUID;

@Entity
public class Order {

    @Id
    @UuidV7Generator
    private UUID id;
}

order.setId(UUID.fromString("01987654-3210-7abc-9def-0123456789ab"));
repository.save(order);
// the pre-set UUID is kept; nothing is regenerated
```

## Notes

- **Privacy warning:** the timestamp embedded in UUIDv7 reveals (approximately) when the record was created — exposing such IDs publicly may be a security or business risk.
- **`UUID` type required:** a `String` or other ID property fails at generator construction with *"must be UUID to assign the value generated"*. For string IDs use [UuidV7CrockfordBase32Generator](UuidV7CrockfordBase32Generator.md).
- **No DB round-trip:** the value comes from `UuidUtils.generateUuidV7()` (module `commons-utils`), computed in memory.

## See Also

- [UuidV7GeneratorImpl](UuidV7GeneratorImpl.md) — the generator implementation behind the annotation
- [UuidV7CrockfordBase32Generator](UuidV7CrockfordBase32Generator.md) — the `String`-encoded sibling
- Cucumber tests: [UuidV7Generator.feature](../../../../../../src/test/resources/cucumber/UuidV7Generator.feature)
- [Module README](../../../../../../README.md)
