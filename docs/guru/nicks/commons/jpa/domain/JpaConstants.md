# JpaConstants

`guru.nicks.commons.jpa.domain.JpaConstants` — module `commons-jpa-starter`.

Lombok `@UtilityClass` with two handy constants for JPA entity declarations and internal pagination. Use it instead of hard-coding the order-column name or re-deciding a page size in every service.

## Overview

- `PERSISTENT_LIST_ORDER_COLUMN` (`"offsetInList"`) — value for `@OrderColumn(name = ...)` so that `List<SomeEntity>` associations maintain their order in a dedicated DB column.
- `INTERNAL_PAGE_SIZE` (`500`) — recommended page size for **internal** (not UI-facing) paginated queries, e.g. batch processing over large tables.
- Class Javadoc also documents the global knob: setting `spring.jpa.properties.hibernate.default_batch_fetch_size` (e.g. to `50`) makes all lazy associations use batch fetching (`SELECT ... WHERE parent_id IN (1, 2, 3)`) without annotating every association with `@BatchSize`.

## Quick Start

```java
import guru.nicks.commons.jpa.domain.JpaConstants;

import jakarta.persistence.Entity;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderColumn;

import java.util.List;

@Entity
public class Playlist {

    @OneToMany
    @OrderColumn(name = JpaConstants.PERSISTENT_LIST_ORDER_COLUMN)
    private List<Track> tracks;   // order persisted in the 'offset_in_list' column
}
```

## Examples

### Internal pagination

```java
import guru.nicks.commons.jpa.domain.JpaConstants;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

Pageable batch = PageRequest.of(0, JpaConstants.INTERNAL_PAGE_SIZE);
// -> page size 500, suitable for outbox processing / migrations, not for UI listing
```

### Global batch fetching

```properties
# application.properties — avoids N+1 selects for ALL lazy associations at once
spring.jpa.properties.hibernate.default_batch_fetch_size=50
```

## Notes

- **Column naming:** with Hibernate 6's default naming strategy, `offsetInList` is stored as `offset_in_list`.
- **`@OrderColumn` caveat:** JPA maintains the column values on collection updates; heavy reordering of large lists can trigger updates of many rows.
- **`INTERNAL_PAGE_SIZE` is internal:** it is intentionally larger than typical UI page sizes — don't expose it to end users.

## See Also

- [AuditableEntity](AuditableEntity.md), [FullTextSearchAwareEntity](FullTextSearchAwareEntity.md) — entity base classes the constants complement
- [CommonsJpaAutoConfiguration](../config/CommonsJpaAutoConfiguration.md) — the auto-configuration that applies Hibernate properties
- [Module README](../../../../../../README.md)
