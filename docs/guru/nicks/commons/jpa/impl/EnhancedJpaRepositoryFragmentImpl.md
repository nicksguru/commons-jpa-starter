# EnhancedJpaRepositoryFragmentImpl

`guru.nicks.commons.jpa.impl.EnhancedJpaRepositoryFragmentImpl` — module `commons-jpa-starter`.

Implementation behind every repository extending [EnhancedJpaRepository](../repository/EnhancedJpaRepository.md): a plain (non-Spring) class instantiated once per repository by [EnhancedJpaRepositoryFactory](../repository/EnhancedJpaRepositoryFactory.md) and attached as a repository fragment. Application code never instantiates it — its methods simply surface on the injected repository proxy.

## Overview

- Delivers the behavior declared in [EnhancedJpaRepositoryFragment](../repository/EnhancedJpaRepositoryFragment.md): dialect/entity/exception introspection, entity graph creation and fetch, order-preserving bulk reads, batched save-and-flush.
- Infers the entity class (`T`) and the "not found" exception class (`E`) reflectively from the repository interface's generic parameters; the constructor fails fast (including exception-factory resolution) if inference fails.
- The repository base class stays stock `SimpleJpaRepository`; calls that need `save`, `flush`, `findById`, `findAllById` route through `getOriginalRepositoryProxy()` — the user repository bean — preserving transactions and user overrides.
- Class-level `@Transactional(readOnly = true)` mirrors `SimpleJpaRepository` semantics; `saveAllAndFlushInBatches(...)` overrides it with a read-write `@Transactional`.
- Must never become a singleton: it is created per repository and must not be registered as a Spring bean.

## Quick Start

```java
// You declare the interface ...
public interface DocumentRepository
        extends EnhancedJpaRepository<DocumentEntity, String, DocumentNotFoundException> {
}

// ... and Spring Data (wired by EnhancedJpaRepositoryFactoryBean) builds a proxy with this
// fragment attached. All fragment methods are immediately available:
List<DocumentEntity> saved = documentRepository.saveAllAndFlushInBatches(documents, 100);
DocumentEntity doc = documentRepository.getById("doc-1"); // throws DocumentNotFoundException
```

## Examples

### How it is constructed

`EnhancedJpaRepositoryFactory#getRepositoryFragments(...)` creates one instance per repository:

```java
var fragment = new EnhancedJpaRepositoryFragmentImpl(
        entityManager,               // shared EntityManager bean
        documentRepositoryInterface, // must extend EnhancedJpaRepository, otherwise IllegalArgumentException
        jpaInference,                // source of the SQL dialect
        applicationContext);         // used to resolve the repository proxy
```

The interface check is strict: passing an interface that does not extend
[EnhancedJpaRepository](../repository/EnhancedJpaRepository.md) throws `IllegalArgumentException` at startup.

### `getById` — find or throw

Like `findById`, but throws the configured exception type `E` instead of returning an empty `Optional`. The exception is produced by `guru.nicks.commons.utils.ExceptionUtils.getExceptionFactory(Class)`.

```java
DocumentEntity doc = documentRepository.getById(id); // DocumentNotFoundException if absent
```

### `findAllByIdPreserveOrder` — bulk reads in request order

Unlike `JpaRepository.findAllById(Iterable)`, elements come back in the same order as the input IDs (duplicates resolve to the first occurrence). The result is a mutable list — important when assigning it to another entity, because Hibernate needs to clear collections it manages.

```java
List<DocumentEntity> docs = documentRepository.findAllByIdPreserveOrder(List.of("c", "a", "b"));
// -> docs of 'c', 'a', 'b' in exactly this order
```

### `saveAllAndFlushInBatches` — memory-bounded bulk writes

Saves entities one by one and, every `batchSize` entities, flushes and clears the persistence context. The default overload uses `JpaConstants.INTERNAL_PAGE_SIZE` (500). Runs in a single read-write transaction (started here or joined, if the caller already has one).

```java
documentRepository.saveAllAndFlushInBatches(entities, 200);
```

### Entity graphs for eager fetching

`createEntityGraph()` builds a mutable `EntityGraph` for the entity class; `findByIdWithFetchGraph` loads by ID using it as a FETCH hint (LEFT JOINs reduce round-trips).

```java
import jakarta.persistence.EntityGraph;

EntityGraph<DocumentEntity> graph = documentRepository.createEntityGraph();
graph.addAttributeNodes("author");

Optional<DocumentEntity> doc = documentRepository.findByIdWithFetchGraph(id, graph);
```

### Introspection helpers

```java
EnhancedSqlDialect dialect = documentRepository.getSqlDialect(); // e.g. POSTGRES
Class<DocumentEntity> entityType = documentRepository.getEntityClass();
Class<DocumentNotFoundException> exType = documentRepository.getExceptionClass();
```

## Notes

- **Not a bean:** instantiated per repository by the factory; making it a singleton would break repository isolation.
- **Method routing is first-match-wins:** custom fragments are appended before the stock ones (and the base class is always last), so `getById` declared in the fragment deliberately wins over the deprecated `SimpleJpaRepository#getById(Serializable)`.
- **Repository proxy lookups** (`getOriginalRepositoryProxy()`) go through the `ApplicationContext`; the constructor validates the interface and pre-resolves the exception factory so misconfiguration fails at startup, not on first use.
- **Null arguments** are rejected: Spring Data wraps all non-static repository methods in a decorator that rejects `null`s.

## See Also

- [EnhancedJpaRepositoryFragment](../repository/EnhancedJpaRepositoryFragment.md) — the fragment contract this class implements
- [EnhancedJpaRepository](../repository/EnhancedJpaRepository.md) — the aggregate repository interface users extend
- [EnhancedJpaRepositoryFactory](../repository/EnhancedJpaRepositoryFactory.md), [EnhancedJpaRepositoryFactoryBean](../repository/EnhancedJpaRepositoryFactoryBean.md) — wiring and registration
- [EnhancedJpaSearchRepositoryFragmentImpl](EnhancedJpaSearchRepositoryFragmentImpl.md) — search-capable subclass
- [JpaConstants](../domain/JpaConstants.md) — `INTERNAL_PAGE_SIZE` and friends
- [JpaInference](../JpaInference.md) — SQL dialect detection
- [Module README](../../../../../../README.md)
- Cucumber tests: [EnhancedJpaRepositoryFragment.feature](../../../../../../src/test/resources/cucumber/EnhancedJpaRepositoryFragment.feature)
