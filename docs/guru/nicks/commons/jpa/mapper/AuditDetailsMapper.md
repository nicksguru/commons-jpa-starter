# AuditDetailsMapper

`guru.nicks.commons.jpa.mapper.AuditDetailsMapper` — module `commons-jpa-starter`.

MapStruct mapper that converts the audit bookkeeping of any [AuditableEntity](../domain/AuditableEntity.md) into an `AuditDetailsDto` (`guru.nicks.commons.rest.dto.AuditDetailsDto`). Reach for it when building REST responses that expose *who* created/modified an entity without exposing the entity itself.

## Overview

- Single method: `AuditDetailsDto toDto(AuditableEntity<?> source)` — accepts any auditable entity regardless of its ID type.
- The embedded `AuditDetails` values (`createdBy`, `lastModifiedBy`) are mapped into the nested `DetailsDto` records (`userId`, `traceId`); missing details map to `null` fields.
- Built on the shared `guru.nicks.commons.mapper.DefaultMapStructConfig` (Spring component model, constructor injection, no narrowing conversions, no null-copying from source).
- Auto-configured as a bean by `CommonsJpaAutoConfiguration` (via `Mappers.getMapper(AuditDetailsMapper.class)`), backed off when you declare your own `AuditDetailsMapper` bean.

## Quick Start

```java
import guru.nicks.commons.jpa.mapper.AuditDetailsMapper;
import guru.nicks.commons.rest.dto.AuditDetailsDto;

@RequiredArgsConstructor
@Service
public class DocumentDtoAssembler {

    private final AuditDetailsMapper auditDetailsMapper;

    public DocumentDto toDto(DocumentEntity entity) {
        AuditDetailsDto audit = auditDetailsMapper.toDto(entity);
        // audit.createdBy().userId(), audit.lastModifiedBy().traceId(), ...
    }
}
```

The bean is also injectable directly wherever `AuditDetailsDto` data is needed:

```java
AuditDetailsDto dto = auditDetailsMapper.toDto(anyAuditableEntity);
```

## Examples

### Mapping an entity to its audit DTO

```java
import guru.nicks.commons.jpa.mapper.AuditDetailsMapper;
import guru.nicks.commons.rest.dto.AuditDetailsDto;

public class Example {
    public AuditDetailsDto describe(AuditableEntity<?> entity) {
        return AuditDetailsMapperHolder.MAPPER.toDto(entity);
    }

    // without the auto-configured bean, obtain the MapStruct-generated implementation directly
    private static final class AuditDetailsMapperHolder {
        private static final AuditDetailsMapper MAPPER = Mappers.getMapper(AuditDetailsMapper.class);
    }
}
```

Result shape: `AuditDetailsDto(createdBy = DetailsDto(userId, traceId), lastModifiedBy = DetailsDto(userId, traceId))` — same records used by the REST layer.

## Notes

- **Dates are not included:** the target DTO carries only creator/modifier details; `createdDate` / `lastModifiedDate` are not part of `AuditDetailsDto`.
- **Nullable sources:** entities with unset audit fields (possible before the first flush) produce DTO fields of `null`.
- Overriding is a matter of declaring your own `AuditDetailsMapper` bean — the auto-configuration backs off (`@ConditionalOnMissingBean`).

## See Also

- [AuditableEntity](../domain/AuditableEntity.md) — the source entity base class
- [AuditDetails](../domain/AuditDetails.md) — the embedded creator/modifier details being mapped
- [CommonsJpaAutoConfiguration](../config/CommonsJpaAutoConfiguration.md) — registers the mapper bean
- [JtsGeoMapper](JtsGeoMapper.md) — the other MapStruct mapper of this package
- [Module README](../../../../../../README.md)
- Cucumber tests: [AuditDetailsMapper.feature](../../../../../../src/test/resources/cucumber/AuditDetailsMapper.feature)
