# UuidV4CrockfordBase32Generator

`guru.nicks.commons.jpa.generator.UuidV4CrockfordBase32Generator` — module `commons-jpa-starter`.

Hibernate `@IdGeneratorType` annotation for `String` entity IDs: generates a random UUIDv4 and encodes it with Crockford Base32 into a compact 26-character lowercase ID. Use it for IDs exposed to the public — pure randomness means they reveal nothing about record creation time or volume.

## Overview

- Annotates the `@Id` field directly (`@IdGeneratorType(UuidV4CrockfordBase32GeneratorImpl.class)` is meta-annotated; no `@GenericGenerator` wiring needed).
- ID property must be `String` (validated at generator construction).
- Crockford Base32 output: 26 characters, decimal digits + lowercase letters only — unlike Base64 (22 chars but case-sensitive, which can clash with case-insensitive DB columns) or the default hex encoding (36 chars).
- Runs on `INSERT_ONLY`; an already-set non-null ID is returned untouched.
- Time-sortability is deliberately absent: for internal data with better index locality prefer [UuidV7CrockfordBase32Generator](UuidV7CrockfordBase32Generator.md).

## Quick Start

```java
import guru.nicks.commons.jpa.generator.UuidV4CrockfordBase32Generator;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;

@Entity
public class ApiToken {

    @Id
    @UuidV4CrockfordBase32Generator
    private String id;   // e.g. '8f4bh0m3c5e679r2ad1wqkxntz'
}
```

## Examples

### Preserving pre-set IDs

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

token.setId("migrated-from-legacy");
repository.save(token);
// 'migrated-from-legacy' is kept; no random ID is generated
```

## Notes

- **Random quality caveat:** UUIDv4 is just a long random number — its quality depends on the server's random generator.
- **Safe to expose:** because the value carries no timestamp, it can be given to end users/API clients without leaking record creation time (unlike the v7-based generators).
- **Type check is strict:** a non-`String` ID property fails at generator construction with *"must be String to assign the value generated"*.
- **No sequence, no clock:** generation involves no DB round-trip — the value is computed in memory (`UuidUtils.generateUuidV4()` + `UuidUtils.encodeToCrockfordBase32(...)`, module `commons-utils`).

## See Also

- [UuidV4CrockfordBase32GeneratorImpl](UuidV4CrockfordBase32GeneratorImpl.md) — the generator implementation behind the annotation
- [UuidV7CrockfordBase32Generator](UuidV7CrockfordBase32Generator.md) — time-sortable sibling for internal data
- Cucumber tests: [UuidV4CrockfordBase32Generator.feature](../../../../../../src/test/resources/cucumber/UuidV4CrockfordBase32Generator.feature)
- [Module README](../../../../../../README.md)
