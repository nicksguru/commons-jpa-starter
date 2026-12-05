# UserOwnedEnhancedJpaSearchRepository

`guru.nicks.commons.jpa.repository.UserOwnedEnhancedJpaSearchRepository` — module `commons-jpa-starter`.

Base repository interface for entities owned by users: everything from [EnhancedJpaSearchRepository](EnhancedJpaSearchRepository.md) plus ID+owner-scoped access methods — find, find-or-throw and delete by `(id, userId)`. Use it for any resource where users may only touch their own rows.

## Overview

- `@NoRepositoryBean` interface extending [EnhancedJpaSearchRepository](EnhancedJpaSearchRepository.md) — all base and search capabilities are inherited; it needs **no fragment of its own** ([EnhancedJpaRepositoryFactory](EnhancedJpaRepositoryFactory.md) treats it via the search branch, since its methods are derived queries or `default` ones).
- `Optional<T> findByIdAndUserId(ID id, String userId)` — derived query; the entity must expose a `userId` property.
- `T getByIdAndUserId(ID id, String userId)` — `default` method: `findByIdAndUserId(...).orElseThrow(...)` with the configured exception `E` (built by `guru.nicks.commons.utils.ExceptionUtils.getExceptionFactory(Class)`), runs in a read-only transaction.
- `void deleteByIdAndUserId(ID id, String userId)` — derived delete query.
- Type parameters: `T extends Persistable<ID>`, `ID extends Serializable`, `E extends RuntimeException`, `F` filter type (pass `Void` if no filter).

## Quick Start

```java
import guru.nicks.commons.jpa.repository.UserOwnedEnhancedJpaSearchRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface NoteRepository
        extends UserOwnedEnhancedJpaSearchRepository<NoteEntity, UUID, NoteNotFoundException, Void> {
}

// usage:
NoteEntity note = noteRepository.getByIdAndUserId(id, userId); // NoteNotFoundException if absent/not owner
noteRepository.deleteByIdAndUserId(id, userId);
```

## Examples

### Entity requirements

`findByIdAndUserId` / `deleteByIdAndUserId` are Spring Data derived queries, so the entity must have a `userId` attribute:

```java
public class NoteEntity extends AuditableEntity<UUID> {   // Persistable + audit fields
    private String userId;   // owner
    private String title;
    // getters/setters
}
```

### Ownership-safe deletion

```java
// idempotent by design:
noteRepository.deleteByIdAndUserId(id, userId);
// - entity missing            -> succeeds silently
// - entity owned by the user  -> deleted
// - entity owned by another   -> nothing happens
```

There is deliberately no "not found" or "forbidden" signal: revealing the difference would let callers probe which entity belongs to which user.

### Search capabilities still available

Being a [EnhancedJpaSearchRepository](EnhancedJpaSearchRepository.md), the repository can define the standard search `default` methods (`convertToSearchBuilder` / `findByFilter`) and use `createJsonContainsPredicate`, `rebuildFullTextSearchData`, etc. — pass a real filter type instead of `Void` when needed.

## Notes

- **Security over verbosity:** the silent no-op behavior of `deleteByIdAndUserId` is intentional (prevents ownership probing); check existence separately with `findByIdAndUserId` when a caller legitimately needs to distinguish the cases.
- **No extra fragment:** the search fragment (created for [EnhancedJpaSearchRepository](EnhancedJpaSearchRepository.md) subinterfaces) serves these repositories; the ownership methods resolve as derived/`default` methods through the base class.
- **`getByIdAndUserId` throws `E`:** the same exception type configured as the repository's third generic parameter — the type [EnhancedJpaRepository](EnhancedJpaRepository.md)'s `getById` uses as well.
- **Null arguments rejected:** like all repository methods, these reject `null` IDs / user IDs at the proxy boundary.

## See Also

- [EnhancedJpaSearchRepository](EnhancedJpaSearchRepository.md) — the direct parent with search capabilities
- [EnhancedJpaSearchRepositoryFragmentImpl](../impl/EnhancedJpaSearchRepositoryFragmentImpl.md) — the serving fragment implementation
- [EnhancedJpaRepository](EnhancedJpaRepository.md) — base capabilities (find-or-throw, batching, entity graphs)
- [EnhancedJpaRepositoryFactoryBean](EnhancedJpaRepositoryFactoryBean.md) — required wiring
- [Module README](../../../../../../README.md)
