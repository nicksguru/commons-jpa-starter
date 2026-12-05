# UuidV7CrockfordBase32Generator

`guru.nicks.commons.jpa.generator.UuidV7CrockfordBase32Generator` — module `commons-jpa-starter`.

Hibernate `@IdGeneratorType` annotation for `String` entity IDs: generates a UUIDv7 (time-sortable, with an intra-millisecond incrementing counter) and encodes it with Crockford Base32 into a compact 26-character lowercase ID. The default choice for internal data — time ordering gives the DB index excellent locality for inserts and range scans.

## Overview

- Annotates the `@Id` field directly (`@IdGeneratorType(UuidV7CrockfordBase32GeneratorImpl.class)` is meta-annotated; no `@GenericGenerator` wiring needed).
- UUIDv7 properties: sortable by the millisecond-precision timestamp prefix, and sortable within the same millisecond thanks to the counter (random initial value each milli).
- ID property must be `String` (validated at generator construction).
- Crockford Base32 output: 26 characters, decimal digits + lowercase letters only (Base64 would be 22 chars but case-sensitive; hex is 36 chars).
- Runs on `INSERT_ONLY`; an already-set non-null ID is returned untouched.

## Quick Start

```java
import guru.nicks.commons.jpa.generator.UuidV7CrockfordBase32Generator;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;

@Entity
public class Customer {

    @Id
    @UuidV7CrockfordBase32Generator
    private String id;   // time-sortable, 26 lowercase chars
}
```

## Examples

### Preserving pre-set IDs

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

customer.setId("01jxxxxximported");
repository.save(customer);
// the imported ID is kept; nothing is regenerated
```

### Sorting by ID ≈ sorting by creation time

Because the millisecond timestamp is the ID's leading part, ordering by the ID column approximates ordering by creation time without keeping a separate sort field:

```java
// newest customers last, just by ID order
List<Customer> newest = customerRepository.findAll(Sort.by(Sort.Order.asc("id")));
```

## Notes

- **Privacy warning:** the timestamp embedded in UUIDv7 reveals (approximately) when the record was created — exposing such IDs publicly may be a security or business risk. For public-facing IDs use [UuidV4CrockfordBase32Generator](UuidV4CrockfordBase32Generator.md).
- **Type check is strict:** a non-`String` ID property fails at generator construction with *"must be String to assign the value generated"*.
- **No DB round-trip:** the value is computed in memory (`UuidUtils.generateUuidV7()` + `UuidUtils.encodeToCrockfordBase32(...)`, module `commons-utils`).
- For `UUID`-typed (non-String) ID columns use [UuidV7Generator](UuidV7Generator.md) instead.

## See Also

- [UuidV7CrockfordBase32GeneratorImpl](UuidV7CrockfordBase32GeneratorImpl.md) — the generator implementation behind the annotation
- [UuidV7Generator](UuidV7Generator.md) — same UUIDv7, but assigned into a `UUID` property
- [UuidV4CrockfordBase32Generator](UuidV4CrockfordBase32Generator.md) — non-time-sortable, safe-to-expose alternative
- Cucumber tests: [UuidV7CrockfordBase32Generator.feature](../../../../../../src/test/resources/cucumber/UuidV7CrockfordBase32Generator.feature)
- [Module README](../../../../../../README.md)
