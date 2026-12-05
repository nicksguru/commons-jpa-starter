# UuidV7CrockfordBase32GeneratorImpl

`guru.nicks.commons.jpa.generator.UuidV7CrockfordBase32GeneratorImpl` — module `commons-jpa-starter`.

Hibernate `BeforeExecutionGenerator` behind the [UuidV7CrockfordBase32Generator](UuidV7CrockfordBase32Generator.md) annotation. Created by Hibernate at startup — never instantiate it in application code. This page documents construction-time validation and the generation algorithm.

## Overview

- Constructor validates that the ID property type is `String`-assignable; a mismatch fails entity bootstrap.
- `getEventTypes()` returns `EventTypeSets.INSERT_ONLY` (IDs never change on update).
- `generate(...)` returns the existing ID if already set; otherwise produces `UuidUtils.encodeToCrockfordBase32(UuidUtils.generateUuidV7())` (module `commons-utils`) — a 26-char lowercase Crockford Base32 encoding of a time-sortable UUIDv7.
- No DB access: generation is purely in-memory.

## Quick Start

Nothing to wire — the annotation is the entire contract:

```java
import guru.nicks.commons.jpa.generator.UuidV7CrockfordBase32Generator;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;

@Entity
public class Customer {

    @Id
    @UuidV7CrockfordBase32Generator
    private String id;
}
```

## Examples

### Generation result shape

Conceptually (no need to write this code):

```java
import guru.nicks.commons.utils.UuidUtils;

import java.util.UUID;

UUID uuid = UuidUtils.generateUuidV7();
String id = UuidUtils.encodeToCrockfordBase32(uuid);
```

## Notes

- **The `currentValue` argument is not trusted:** Hibernate passes `null` even when the ID was already assigned, so the generator calls the ID getter reflectively; a reflection failure raises `IllegalStateException("Failed to call entity ID getter <name>")`.
- **Startup validation:** the ID property must be `String`-assignable; anything else throws *"must be String to assign the value generated"* during `SessionFactory` bootstrap.
- **Existing IDs win:** a non-null current ID short-circuits generation (useful for imported/migrated rows).

## See Also

- [UuidV7CrockfordBase32Generator](UuidV7CrockfordBase32Generator.md) — the annotation (primary page for users)
- [UuidV7GeneratorImpl](UuidV7GeneratorImpl.md) — sibling implementation assigning raw `UUID` values
- Cucumber tests: [UuidV7CrockfordBase32Generator.feature](../../../../../../src/test/resources/cucumber/UuidV7CrockfordBase32Generator.feature)
- [Module README](../../../../../../README.md)
