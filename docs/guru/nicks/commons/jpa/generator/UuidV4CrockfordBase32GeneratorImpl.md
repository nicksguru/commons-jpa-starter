# UuidV4CrockfordBase32GeneratorImpl

`guru.nicks.commons.jpa.generator.UuidV4CrockfordBase32GeneratorImpl` — module `commons-jpa-starter`.

Hibernate `BeforeExecutionGenerator` behind the [UuidV4CrockfordBase32Generator](UuidV4CrockfordBase32Generator.md) annotation. Created by Hibernate at startup — never instantiate it in application code. This page documents construction-time validation and the generation algorithm.

## Overview

- Constructor validates that the ID property type is `String`-assignable; a mismatch fails entity bootstrap.
- `getEventTypes()` returns `EventTypeSets.INSERT_ONLY` (IDs never change on update).
- `generate(...)` returns the existing ID if already set; otherwise produces `UuidUtils.encodeToCrockfordBase32(UuidUtils.generateUuidV4())` (module `commons-utils`) — a 26-char lowercase Crockford Base32 string.
- No DB access: generation is purely in-memory.

## Quick Start

Nothing to wire — the annotation is the entire contract:

```java
import guru.nicks.commons.jpa.generator.UuidV4CrockfordBase32Generator;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;

@Entity
public class ApiToken {

    @Id
    @UuidV4CrockfordBase32Generator
    private String id;
}
```

## Examples

### Generation result shape

Conceptually (no need to write this code):

```java
import guru.nicks.commons.utils.UuidUtils;

import java.util.UUID;

UUID uuid = UuidUtils.generateUuidV4();
String id = UuidUtils.encodeToCrockfordBase32(uuid);
```

## Notes

- **The `currentValue` argument is not trusted:** Hibernate passes `null` even when the ID was already assigned, so the generator calls the ID getter reflectively; a reflection failure raises `IllegalStateException("Failed to call entity ID getter <name>")`.
- **Startup validation:** the ID property must be `String`-assignable; anything else throws *"must be String to assign the value generated"* while the `SessionFactory` is being built.
- **Existing IDs win:** a non-null current ID short-circuits generation (useful for imported/migrated rows).

## See Also

- [UuidV4CrockfordBase32Generator](UuidV4CrockfordBase32Generator.md) — the annotation (primary page for users)
- [UuidV7CrockfordBase32GeneratorImpl](UuidV7CrockfordBase32GeneratorImpl.md) — time-sortable sibling implementation
- Cucumber tests: [UuidV4CrockfordBase32Generator.feature](../../../../../../src/test/resources/cucumber/UuidV4CrockfordBase32Generator.feature)
- [Module README](../../../../../../README.md)
