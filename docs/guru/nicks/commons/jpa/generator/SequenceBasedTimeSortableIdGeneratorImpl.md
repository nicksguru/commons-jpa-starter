# SequenceBasedTimeSortableIdGeneratorImpl

`guru.nicks.commons.jpa.generator.SequenceBasedTimeSortableIdGeneratorImpl` — module `commons-jpa-starter`.

Hibernate `BeforeExecutionGenerator` behind the [SequenceBasedTimeSortableIdGenerator](SequenceBasedTimeSortableIdGenerator.md) annotation. You never instantiate it yourself — Hibernate creates it at startup when it discovers the annotation on an `@Id` field. This page documents construction-time validation and the generation algorithm.

## Overview

- Constructor receives the annotation, the ID `Member` (field or method), and Hibernate's `GeneratorCreationContext`; there are no Spring beans involved.
- Validates at startup that the ID property type is `String`-assignable and that `sequenceName()` is not blank — a misconfigured entity fails fast.
- Pre-builds and caches the `SELECT nextval('...')` SQL from the Hibernate `Dialect` (`JdbcEnvironment`).
- `getEventTypes()` returns `EventTypeSets.INSERT_ONLY`.
- `generate(...)` returns the existing ID if already set, otherwise fetches the sequence's next `Long` and returns `new TimeSortableId(nextValue).getId()`.

## Quick Start

Nothing to wire — using the annotation is all it takes:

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

## Examples

### Generation result shape

For each insert the generator conceptually does the following (simplified, no need to write this code):

```java
import guru.nicks.commons.sortableid.TimeSortableId;

long nextValue = session.createQuery("SELECT nextval('invoice_id_seq')", Long.class).uniqueResult();
String generatedId = new TimeSortableId(nextValue).getId();
```

The sequence value is turned into a time-sortable ID string; identical sequence numbers always map to identical IDs.

## Notes

- **`currentValue` is not trusted:** even when the entity already has an ID, Hibernate passes `null` as `currentValue`, so the generator calls the ID getter reflectively (`ReflectHelper.getGetterOrNull`). If that call fails, it throws `IllegalStateException("Failed to call entity ID getter <name>")`.
- **Fail-fast validation:** the ID property must be `String`-assignable (`ReflectHelper.getPropertyType`) and the sequence name must not be blank (`ValiDsl.checkNotBlank`); violations surface during `SessionFactory` bootstrap.
- **One SQL per insert:** the sequence value is read with a typed query (`session.createQuery(sql, Long.class).uniqueResult()`) using the dialect-cached SQL, not a separate JDBC connection.
- **Existing IDs win:** a non-null current ID short-circuits the sequence query entirely (no sequence value is consumed).

## See Also

- [SequenceBasedTimeSortableIdGenerator](SequenceBasedTimeSortableIdGenerator.md) — the annotation (primary page for users)
- [UuidV7GeneratorImpl](UuidV7GeneratorImpl.md) — sibling generator for `UUID`-typed IDs
- [Module README](../../../../../../README.md)
