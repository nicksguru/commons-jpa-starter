# EnhancedJpaRepositoryFragment

`guru.nicks.commons.jpa.repository.EnhancedJpaRepositoryFragment` — module `commons-jpa-starter`.

The contract of the custom methods contributed to [EnhancedJpaRepository](EnhancedJpaRepository.md): introspection, entity graphs, find-or-throw, order-preserving reads and batched saves. Implemented by [EnhancedJpaRepositoryFragmentImpl](../impl/EnhancedJpaRepositoryFragmentImpl.md), attached to repository proxies via [EnhancedJpaRepositoryFactory](EnhancedJpaRepositoryFactory.md).

## Overview

- Deliberately extends nothing — only then does Spring Data treat it as a *fragment* and not as a repository; fragment discovery through [EnhancedJpaRepository](EnhancedJpaRepository.md) is transitive, so user repositories get it automatically.
- Methods (all routed to the fragment implementation):
  - `EnhancedSqlDialect getSqlDialect()` — DB dialect, detected by [JpaInference](../JpaInference.md)
  - `Class<T> getEntityClass()`, `Class<E> getExceptionClass()` — inferred from repository generics
  - `EntityGraph<T> createEntityGraph()` — mutable entity graph for the entity class
  - `Optional<T> findByIdWithFetchGraph(ID id, EntityGraph<T> graph)` — eager fetch via a FETCH hint
  - `T getById(ID id)` — like `findById` but throws `E` when absent
  - `List<T> findAllByIdPreserveOrder(Collection<ID> ids)` — result order = input order, mutable list
  - `List<T> saveAllAndFlushInBatches(Collection<T> entities)` / `saveAllAndFlushInBatches(Collection<T> entities, int batchSize)` — flush + clear per batch (default batch: `JpaConstants.INTERNAL_PAGE_SIZE` = 500)
- `Predicate<String> SQL_COLUMN_NAME_PREDICATE` — public constant `^[a-zA-Z_][a-zA-Z0-9_]*$` for validating dynamic SQL identifiers (prevents SQL injection).

## Quick Start

```java
public interface DocumentRepository
        extends EnhancedJpaRepository<DocumentEntity, String, DocumentNotFoundException> {
    // all fragment methods are inherited — nothing to declare
}

// entity graph fetch
EntityGraph<DocumentEntity> graph = documentRepository.createEntityGraph();
graph.addAttributeNodes("author");
Optional<DocumentEntity> doc = documentRepository.findByIdWithFetchGraph(id, graph);

// find-or-throw (throws DocumentNotFoundException)
DocumentEntity entity = documentRepository.getById(id);
```

## Examples

### Order-preserving bulk read

```java
List<DocumentEntity> docs = documentRepository.findAllByIdPreserveOrder(List.of("c", "a", "b"));
// docs[0] is the 'c' row, docs[1] the 'a' row, docs[2] the 'b' row — unlike findAllById
```

### Batched bulk write

```java
documentRepository.saveAllAndFlushInBatches(entities, 100);
// every 100 rows: flush() + entityManager.clear() — bounded persistence context
```

### Identifier validation

```java
if (!EnhancedJpaRepositoryFragment.SQL_COLUMN_NAME_PREDICATE.test(columnName)) {
    throw new IllegalArgumentException("Invalid property name");
}
```

This is exactly what `createJsonContainsPredicate(propertyName, value)` does internally before embedding the name into SQL.

## Notes

- **Fragment, not repository:** adding methods here would do nothing if the interface extended a repository interface — keep it extension-free.
- **Null arguments rejected:** Spring Data wraps all non-static repository methods in a decorator that rejects `null`s; `saveAllAndFlushInBatches(null)` throws instead of returning an empty list.
- **`getById` wins over the deprecated base method:** the fragment is consulted before `SimpleJpaRepository` in method routing, so `getById(ID)` here deliberately shadows the deprecated `Serializable` overload.
- The returned list of `findAllByIdPreserveOrder` must stay mutable — Hibernate clears collections it manages; an immutable list would break saving the owning entity.

## See Also

- [EnhancedJpaRepository](EnhancedJpaRepository.md) — the aggregate that carries this fragment
- [EnhancedJpaRepositoryFragmentImpl](../impl/EnhancedJpaRepositoryFragmentImpl.md) — the implementation
- [EnhancedJpaSearchRepositoryFragment](EnhancedJpaSearchRepositoryFragment.md) — the search extension
- [EnhancedJpaRepositoryFactory](EnhancedJpaRepositoryFactory.md) — attaches fragments to proxies
- [JpaConstants](../domain/JpaConstants.md) — the default batch size
- [Module README](../../../../../../README.md)
- Cucumber tests: [EnhancedJpaRepositoryFragment.feature](../../../../../../src/test/resources/cucumber/EnhancedJpaRepositoryFragment.feature)
