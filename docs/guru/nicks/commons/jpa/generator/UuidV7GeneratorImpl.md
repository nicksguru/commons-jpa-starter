# UuidV7GeneratorImpl

`guru.nicks.commons.jpa.generator.UuidV7GeneratorImpl` — module `commons-jpa-starter`.

Hibernate `BeforeExecutionGenerator` behind the [UuidV7Generator](UuidV7Generator.md) annotation. Created by Hibernate at startup — never instantiate it in application code. This page documents construction-time validation and the generation algorithm.

## Overview

- Constructor validates that the ID property type is `UUID`-assignable; a mismatch fails entity bootstrap.
- `getEventTypes()` returns `EventTypeSets.INSERT_ONLY` (IDs never change on update).
- `generate(...)` returns the existing ID if already set; otherwise produces `UuidUtils.generateUuidV7()` (module `commons-utils`) — a time-sortable `java.util.UUID`.
- No DB access: generation is purely in-memory.

## Quick Start

Nothing to wire — the annotation is the entire contract:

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
```

## Examples

### Generation result shape

Conceptually (no need to write this code):

```java
import guru.nicks.commons.utils.UuidUtils;

import java.util.UUID;

UUID uuid = UuidUtils.generateUuidV7();
```

## Notes

- **The `currentValue` argument is not trusted:** Hibernate passes `null` even when the ID was already assigned, so the generator calls the ID getter reflectively; a reflection failure raises `IllegalStateException("Failed to call entity ID getter method '<name>'")`.
- **Startup validation:** the ID property must be `UUID`-assignable; anything else throws *"must be UUID to assign the value generated"* during `SessionFactory` bootstrap.
- **Existing IDs win:** a non-null current ID short-circuits generation (useful for imported/migrated rows).

## See Also

- [UuidV7Generator](UuidV7Generator.md) — the annotation (primary page for users)
- [UuidV7CrockfordBase32GeneratorImpl](UuidV7CrockfordBase32GeneratorImpl.md) — sibling implementation for `String` IDs
- Cucumber tests: [UuidV7Generator.feature](../../../../../../src/test/resources/cucumber/UuidV7Generator.feature)
- [Module README](../../../../../../README.md)
