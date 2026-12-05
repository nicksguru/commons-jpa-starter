# IgnoreJpaAuditFields

`guru.nicks.commons.jpa.mapper.IgnoreJpaAuditFields` — module `commons-jpa-starter`.

MapStruct meta-annotation for mapper methods: makes the code generator leave the four JPA audit fields of [AuditableEntity](../domain/AuditableEntity.md) unassigned (`createdDate`, `createdBy`, `lastModifiedDate`, `lastModifiedBy`). Apply it to any mapping method whose source/target carries audit fields — they are filled by the persistence layer, never copied from DTOs.

## Overview

- Composed of four `@Mapping(target = ..., ignore = true)` declarations, so one annotation replaces the boilerplate.
- Targets: methods and other annotation types (`ElementType.METHOD`, `ElementType.ANNOTATION_TYPE`), retention `CLASS` — it is consumed at code-generation time only, nothing stays on the generated mapper.
- Works in both directions: entity → DTO (DTO audit fields stay `null`) and DTO → entity / update (audit fields of the entity keep their values).
- Pairs with [IgnoreJpaFullTextSearchFields](IgnoreJpaFullTextSearchFields.md), which ignores the two full-text search fields.

## Quick Start

```java
import guru.nicks.commons.jpa.mapper.AuditDetailsMapper;
import guru.nicks.commons.jpa.mapper.IgnoreJpaAuditFields;
import guru.nicks.commons.mapper.DefaultMapStructConfig;
import org.mapstruct.Mapper;

@Mapper(config = DefaultMapStructConfig.class)
public interface DocumentMapper {

    @IgnoreJpaAuditFields
    DocumentDto toDto(DocumentEntity entity);

    @IgnoreJpaAuditFields
    DocumentEntity toEntity(DocumentDto dto);
}
```

## Examples

### Combining with other mappings

A mapping method can carry business-field mappings alongside the meta-annotation:

```java
import guru.nicks.commons.jpa.mapper.IgnoreJpaAuditFields;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(config = DefaultMapStructConfig.class)
public interface ProductMapper {

    @IgnoreJpaAuditFields
    @Mapping(target = "displayName", source = "name")
    ProductDto toDto(ProductEntity entity);
}
```

Generated code simply omits the four audit properties — no warnings, no accidental overwrites on updates.

### Update mappings

For `@MappingTarget` updates, ignored fields are left exactly as the managed entity has them:

```java
@IgnoreJpaAuditFields
void updateEntity(DocumentDto dto, @MappingTarget DocumentEntity entity);
// entity.createdDate / createdBy / lastModifiedDate / lastModifiedBy stay untouched
```

## Notes

- **Field names are fixed:** the annotation ignores exactly `createdDate`, `createdBy`, `lastModifiedDate`, `lastModifiedBy` — the properties declared in [AuditableEntity](../domain/AuditableEntity.md). Entities outside that hierarchy gain nothing from it.
- **Not a runtime annotation:** `@Retention(CLASS)` means it cannot be inspected reflectively at runtime; it only influences the MapStruct build step.
- Full-text search columns need a second annotation — see [IgnoreJpaFullTextSearchFields](IgnoreJpaFullTextSearchFields.md); both can be stacked on the same method.

## See Also

- [AuditableEntity](../domain/AuditableEntity.md) — owner of the ignored audit fields
- [IgnoreJpaFullTextSearchFields](IgnoreJpaFullTextSearchFields.md) — the FTS counterpart, stackable with this one
- [AuditDetailsMapper](AuditDetailsMapper.md), [JtsGeoMapper](JtsGeoMapper.md) — mappers of this package
- [Module README](../../../../../../README.md)
- Cucumber tests: [IgnoreJpaFieldsMapper.feature](../../../../../../src/test/resources/cucumber/IgnoreJpaFieldsMapper.feature)
