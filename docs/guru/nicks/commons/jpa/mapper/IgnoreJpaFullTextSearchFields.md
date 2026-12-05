# IgnoreJpaFullTextSearchFields

`guru.nicks.commons.jpa.mapper.IgnoreJpaFullTextSearchFields` — module `commons-jpa-starter`.

MapStruct meta-annotation for mapper methods: makes the code generator leave the two full-text search fields of [FullTextSearchAwareEntity](../domain/FullTextSearchAwareEntity.md) unassigned (`fullTextSearchData`, `fullTextSearchDataChecksum`). Apply it to mapping methods touching FTS-capable entities — these fields are maintained by the entity itself on save, never copied from DTOs.

## Overview

- Composed of two `@Mapping(target = ..., ignore = true)` declarations.
- Targets: methods and other annotation types; retention `CLASS` — code-generation time only.
- Works in both directions: entity → DTO (DTO FTS fields stay `null`) and DTO → entity / update (managed FTS data of the entity is preserved).
- Pairs with [IgnoreJpaAuditFields](IgnoreJpaAuditFields.md), which ignores the four audit fields; both stack on the same method.

## Quick Start

```java
import guru.nicks.commons.jpa.mapper.IgnoreJpaFullTextSearchFields;
import guru.nicks.commons.mapper.DefaultMapStructConfig;
import org.mapstruct.Mapper;

@Mapper(config = DefaultMapStructConfig.class)
public interface DocumentMapper {

    @IgnoreJpaFullTextSearchFields
    DocumentDto toDto(DocumentEntity entity);   // dto.fullTextSearchData stays null

    @IgnoreJpaFullTextSearchFields
    DocumentEntity toEntity(DocumentDto dto);   // generated FTS data stays null (rebuilt on insert)
}
```

## Examples

### Stacking with the audit meta-annotation

A typical mapper for an entity that is both auditable and FTS-aware ignores all six managed fields:

```java
import guru.nicks.commons.jpa.mapper.IgnoreJpaAuditFields;
import guru.nicks.commons.jpa.mapper.IgnoreJpaFullTextSearchFields;
import guru.nicks.commons.mapper.DefaultMapStructConfig;
import org.mapstruct.Mapper;
import org.mapstruct.MappingTarget;

@Mapper(config = DefaultMapStructConfig.class)
public interface ProductMapper {

    @IgnoreJpaAuditFields
    @IgnoreJpaFullTextSearchFields
    ProductDto toDto(ProductEntity entity);

    @IgnoreJpaAuditFields
    @IgnoreJpaFullTextSearchFields
    void updateEntity(ProductDto dto, @MappingTarget ProductEntity entity);
}
```

On updates the entity's `fullTextSearchData` / `fullTextSearchDataChecksum` survive the mapping; the `@PreUpdate` callback in [FullTextSearchAwareEntity](../domain/FullTextSearchAwareEntity.md) rebuilds them if the searchable content actually changed.

## Notes

- **Field names are fixed:** ignores exactly `fullTextSearchData` and `fullTextSearchDataChecksum` — the properties declared by [FullTextSearchAwareEntity](../domain/FullTextSearchAwareEntity.md). Plain [AuditableEntity](../domain/AuditableEntity.md) subclasses without FTS don't have these fields, so the annotation is pointless there.
- **Why ignoring matters:** without it, a DTO → entity mapping would overwrite the checksum with `null` (or stale data), forcing an unnecessary (or missing) ngram rebuild on the next flush.
- **Not a runtime annotation:** `@Retention(CLASS)` — consumed by the MapStruct build step only.

## See Also

- [FullTextSearchAwareEntity](../domain/FullTextSearchAwareEntity.md) — owner of the ignored FTS fields
- [IgnoreJpaAuditFields](IgnoreJpaAuditFields.md) — the audit counterpart, stackable with this one
- [EnhancedJpaSearchRepositoryFragmentImpl](../impl/EnhancedJpaSearchRepositoryFragmentImpl.md) — batch reindexing of these fields
- [Module README](../../../../../../README.md)
- Cucumber tests: [IgnoreJpaFieldsMapper.feature](../../../../../../src/test/resources/cucumber/IgnoreJpaFieldsMapper.feature)
