# EnhancedJpaRepository

`guru.nicks.commons.jpa.repository.EnhancedJpaRepository` — module `commons-jpa-starter`.

The base repository interface to extend for any JPA entity: a combination of `JpaRepository`, QueryDSL's `QuerydslPredicateExecutor` and the custom functionality of [EnhancedJpaRepositoryFragment](EnhancedJpaRepositoryFragment.md) (order-preserving reads, batched saves, entity graphs, find-or-throw). For search/filter/full-text-search repositories use [EnhancedJpaSearchRepository](EnhancedJpaSearchRepository.md), which extends this one.

## Overview

- `JpaRepository<T, ID>` + `QuerydslPredicateExecutor<T>` + [EnhancedJpaRepositoryFragment](EnhancedJpaRepositoryFragment.md) in a single `@NoRepositoryBean` aggregate — one `extends` gives all of it.
- Custom methods (implemented by the attached fragment, see [EnhancedJpaRepositoryFragmentImpl](../impl/EnhancedJpaRepositoryFragmentImpl.md)):
  - `getSqlDialect()`, `getEntityClass()`, `getExceptionClass()` — repository introspection
  - `createEntityGraph()`, `findByIdWithFetchGraph(ID, EntityGraph<T>)` — eager fetching
  - `getById(ID)` — find-or-throw: throws the configured exception type `E` when absent
  - `findAllByIdPreserveOrder(Collection<ID>)` — results in request order, mutable list
  - `saveAllAndFlushInBatches(Collection<T>)` / `saveAllAndFlushInBatches(Collection<T>, int batchSize)` — memory-bounded bulk writes
- Type parameters: `T extends Persistable<ID>`, `ID extends Serializable`, `E extends RuntimeException` (thrown when an entity is not found).
- Works only when repositories are built through [EnhancedJpaRepositoryFactoryBean](EnhancedJpaRepositoryFactoryBean.md) (registered by the starter's setup; see `CommonsJpaAutoConfiguration`).

## Quick Start

```java
import guru.nicks.commons.jpa.repository.EnhancedJpaRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface DocumentRepository
        extends EnhancedJpaRepository<DocumentEntity, UUID, DocumentNotFoundException> {
}

// usage, with DocumentNotFoundException extends RuntimeException:
DocumentEntity doc = documentRepository.getById(id);               // throws DocumentNotFoundException
List<DocumentEntity> ordered = documentRepository
        .findAllByIdPreserveOrder(List.of(id3, id1, id2));         // same order as the input
documentRepository.saveAllAndFlushInBatches(manyEntities, 200);    // flush+clear every 200 rows
```

## Examples

### Declaring a repository

Entity classes must implement `Persistable<ID>` — the easiest way is extending `AuditableEntity<ID>`, whose `isNew()` treats a `null` ID as "new".

```java
import guru.nicks.commons.jpa.repository.EnhancedJpaRepository;

import java.util.Optional;

public interface UserRepository
        extends EnhancedJpaRepository<UserEntity, String, UserNotFoundException> {
    // derived queries work as usual:
    Optional<UserEntity> findByEmail(String email);
}
```

### Entity graph fetching

```java
import jakarta.persistence.EntityGraph;

EntityGraph<UserEntity> graph = userRepository.createEntityGraph();
graph.addAttributeNodes("profile");

Optional<UserEntity> user = userRepository.findByIdWithFetchGraph(id, graph);
```

### QueryDSL predicates

`QuerydslPredicateExecutor` is available on the same proxy:

```java
import com.querydsl.core.types.dsl.BooleanExpression;

BooleanExpression byName = QUserEntity.userEntity.name.eq("Alice");
Iterable<UserEntity> users = userRepository.findAll(byName);
long count = userRepository.count(byName);
```

### Introspection

```java
EnhancedSqlDialect dialect = userRepository.getSqlDialect(); // e.g. POSTGRES — for dialect-specific SQL
Class<UserEntity> type = userRepository.getEntityClass();
Class<UserNotFoundException> ex = userRepository.getExceptionClass();
```

## Notes

- **`getById` re-declared on purpose:** the aggregate re-declares `T getById(ID)` so javac can resolve it unambiguously between the inherited `JpaRepository` and fragment declarations; the implementation throws `E` (never `EntityNotFoundException`) when the row is missing — deliberately overriding the deprecated `SimpleJpaRepository#getById(Serializable)`.
- **Null arguments rejected:** Spring Data wraps all non-static repository methods in a decorator that rejects `null`s.
- **Requires the factory bean:** without `repositoryFactoryBeanClass = EnhancedJpaRepositoryFactoryBean.class` on `@EnableJpaRepositories`, the fragment methods would have no implementation and repository startup fails.
- `saveAllAndFlushInBatches(...)` is `@Transactional` (read-write); reads run in read-only transactions, mirroring `SimpleJpaRepository`.

## See Also

- [EnhancedJpaRepositoryFragment](EnhancedJpaRepositoryFragment.md) — contract of the contributed methods
- [EnhancedJpaSearchRepository](EnhancedJpaSearchRepository.md) — adds filter/FTS search capabilities
- [UserOwnedEnhancedJpaSearchRepository](UserOwnedEnhancedJpaSearchRepository.md) — user-scoped specialization
- [EnhancedJpaRepositoryFactoryBean](EnhancedJpaRepositoryFactoryBean.md), [EnhancedJpaRepositoryFactory](EnhancedJpaRepositoryFactory.md) — wiring
- [JpaCrudService](../service/JpaCrudService.md) — expose these operations through a service interface
- [EnhancedJpaRepositoryFragmentImpl](../impl/EnhancedJpaRepositoryFragmentImpl.md) — implementation details
- [Module README](../../../../../../README.md)
- Cucumber tests: [EnhancedJpaRepositoryFragment.feature](../../../../../../src/test/resources/cucumber/EnhancedJpaRepositoryFragment.feature)
