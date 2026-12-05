# SequenceBasedTimeSortableIdGenerator

`guru.nicks.commons.jpa.generator.SequenceBasedTimeSortableIdGenerator` — module `commons-jpa-starter`.

Hibernate `@IdGeneratorType` annotation for `String` entity IDs that combine time-sortability with sequence-backed uniqueness: the next value of a DB sequence is converted through `guru.nicks.commons.sortableid.TimeSortableId` (module `commons-utils`). Use it when IDs must sort by creation time (good B-tree locality) but uniqueness must come from the database, not the clock.

## Overview

- Annotates the `@Id` field directly (`@IdGeneratorType(SequenceBasedTimeSortableIdGeneratorImpl.class)` is meta-annotated, so Hibernate picks up the implementation automatically — no `@GenericGenerator` wiring).
- Attribute: `sequenceName()` — the sequence to draw numbers from; it is converted to a `SELECT nextval('...')` statement via the Hibernate `Dialect` at startup.
- The ID property must be `String` (validated at generator construction; the entity is rejected at startup otherwise).
- Runs on `INSERT_ONLY` events: `UPDATE` never touches the ID.
- If the entity already has a non-null ID, it is returned unchanged — the sequence is not consumed.

## Quick Start

```java
import guru.nicks.commons.jpa.generator.SequenceBasedTimeSortableIdGenerator;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;

@Entity
public class Invoice {

    @Id
    @SequenceBasedTimeSortableIdGenerator(sequenceName = "invoice_id_seq")
    private String id;
}
```

On insert, `id` gets a time-sortable string derived from the sequence's next value — no code needed.

## Examples

### Explicitly set IDs are preserved

```java
import guru.nicks.commons.jpa.generator.SequenceBasedTimeSortableIdGenerator;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;

@Entity
public class Invoice {

    @Id
    @SequenceBasedTimeSortableIdGenerator(sequenceName = "invoice_id_seq")
    private String id;
}

invoice.setId("01J...predefined");   // e.g. imported from another system
repository.save(invoice);
// the predefined ID is kept; 'invoice_id_seq' is NOT advanced
```

## Notes

- **Privacy:** the embedded timestamp exposes (approximately) when the record was created; shifting the timestamp by a fixed delta is easy to guess by comparing to real timestamps — consider the business/security risk before exposing such IDs publicly. For public-facing IDs prefer [UuidV4CrockfordBase32Generator](UuidV4CrockfordBase32Generator.md).
- **The ID is a String:** the generated `TimeSortableId.getId()` value is assigned into a `String` property; a non-`String` ID field fails at generator construction with *"must be String to assign the value generated"*.
- **Sequence must exist:** the sequence named in `sequenceName()` has to be created by your migrations (e.g. Liquibase) before the first insert.
- **Existing-ID check reads the getter:** Hibernate's `currentValue` argument is `null` even when the ID was already set, so the generator invokes the entity getter reflectively; a failure there raises `IllegalStateException("Failed to call entity ID getter ...")`.
- **Dialect-aware SQL:** the exact `nextval` SQL is built from the Hibernate `Dialect`, so it follows your database's sequence syntax.

## See Also

- [SequenceBasedTimeSortableIdGeneratorImpl](SequenceBasedTimeSortableIdGeneratorImpl.md) — the generator implementation behind the annotation
- [UuidV7CrockfordBase32Generator](UuidV7CrockfordBase32Generator.md) — clock-based alternative with millisecond precision
- [EnhancedJpaRepository](../repository/EnhancedJpaRepository.md) — repository base this entity typically lives behind
- [Module README](../../../../../../README.md)
