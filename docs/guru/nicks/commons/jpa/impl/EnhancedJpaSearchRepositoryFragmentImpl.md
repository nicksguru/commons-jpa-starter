# EnhancedJpaSearchRepositoryFragmentImpl

`guru.nicks.commons.jpa.impl.EnhancedJpaSearchRepositoryFragmentImpl` — module `commons-jpa-starter`.

Implementation behind every repository extending [EnhancedJpaSearchRepository](../repository/EnhancedJpaSearchRepository.md): extends [EnhancedJpaRepositoryFragmentImpl](EnhancedJpaRepositoryFragmentImpl.md) with QueryDSL-backed filtered search, ngram full-text search (FTS), JSON column search and a batch FTS reindexer. Like its parent, it is a plain per-repository object created by [EnhancedJpaRepositoryFactory](../repository/EnhancedJpaRepositoryFactory.md) — never a Spring bean.

## Overview

- Validates at startup that the repository interface extends [EnhancedJpaSearchRepository](../repository/EnhancedJpaSearchRepository.md) and implements the required `default` methods (`convertToSearchBuilder`, `findByFilter`) — otherwise fails with `IllegalArgumentException` naming the missing methods.
- `convertToSearchBuilder(F)` and `findByFilter(F, Pageable)` delegate to the original repository proxy; without this delegation Spring Data would re-enter the fragment forever and die with a `StackOverflowError`.
- `findByFilter(filter, fullTextSearchSupplier, pageable, queryDslEntity, entityGraphSupplier)` builds a `JPAQuery`, merges the filter predicate with the ngram FTS condition, applies a separate count query and attaches the entity graph as a FETCH hint.
- `createJsonContainsPredicate(propertyName, value)` produces a dialect-specific `JSON_CONTAINS` predicate, JSON-quoting the value (SQL-injection safe) and validating the property name against a strict identifier pattern.
- `rebuildFullTextSearchData()` reindexes all rows in ID-sorted pages of `JpaConstants.INTERNAL_PAGE_SIZE` (500), flushing and clearing the persistence context per batch.
- Caches each entity class' `NgramUtilsConfig` (obtained by instantiating the entity once) in a static Caffeine cache.

## Quick Start

```java
public interface DocumentRepository
        extends EnhancedJpaSearchRepository<DocumentEntity, UUID, DocumentNotFoundException, DocumentFilter> {

    @Override
    @Transactional(readOnly = true)
    default Page<DocumentEntity> findByFilter(DocumentFilter filter, Pageable pageable) {
        return findByFilter(
                filter,
                () -> (filter == null) ? null : filter.searchText(), // null/blank = no FTS
                pageable,
                QDocumentEntity.documentEntity,
                () -> null);                                          // entity graph, may be null
    }

    @Override
    default BooleanBuilder convertToSearchBuilder(DocumentFilter filter) {
        var builder = new BooleanBuilder();
        andIfNotBlank(() -> (filter == null) ? null : filter.name(),
                builder, QDocumentEntity.documentEntity.name::containsIgnoreCase);
        return builder;
    }
}
```

The two `default` methods above are what this fragment calls back into; the remaining methods are implemented by the fragment itself and appear on the proxy.

## Examples

### Filtered search with ngram full-text search

`findByFilter(filter, fullTextSearchSupplier, pageable, queryDslEntity, entityGraphSupplier)` matches not the raw text but its ngrams (fuzzy search): `alpa` finds `Alpha`. If the search text is blank, no FTS is applied. Sorting defaults to search rank (desc) unless the caller explicitly sorts by another field; `FullTextSearchAwareEntity.SEARCH_RANK_PSEUDOFIELD` (`_searchRank`) can be named in the `Pageable` to request rank sorting.

```java
Page<DocumentEntity> page = documentRepository.findByFilter(
        filter,
        () -> "alpa",
        PageRequest.of(0, 20, Sort.by(FullTextSearchAwareEntity.SEARCH_RANK_PSEUDOFIELD)),
        QDocumentEntity.documentEntity,
        () -> null);
```

### Searching inside a JSON column

```java
Predicate colorIsRed = documentRepository.createJsonContainsPredicate("metadata", "red");
```

The property name must match `^[a-zA-Z_][a-zA-Z0-9_]*$` (`SQL_COLUMN_NAME_PREDICATE`), or `IllegalArgumentException` is thrown; the value is serialized with Jackson and embedded through the dialect's `getJsonContainsTemplate()` (e.g. `CAST(JSON_CONTAINS(metadata , '"red"') AS int) = 1` in Postgres).

### Batch reindexing all FTS data

```java
@Transactional
public long reindex() {
    return documentRepository.rebuildFullTextSearchData(); // -> number of entities processed
}
```

Used after a change in ngram generation logic (e.g. a lemmatization fix): the rebuild is *enforced* (`FullTextSearchAwareEntity.rebuildFullTextSearchData(true)`), ignoring a still-matching raw-text checksum, so rows that would never self-heal on regular updates get rebuilt. Entities are read in ID-sorted pages (deterministic pagination even while rows change) and the persistence context is cleared after each batch.

## Notes

- **Entity prerequisites:** FTS in any form requires the domain type to extend `FullTextSearchAwareEntity` — `IllegalArgumentException` from search, `IllegalStateException` from reindexing otherwise. The ngram config is taken from `getNgramUtilsConfig()` of a freshly instantiated entity, so the entity must have a no-arg constructor and is assumed to return the same config for all instances.
- **DB functions must exist:** `FULL_TEXT_SEARCH(tsv, query)`, `FULL_TEXT_SEARCH_RANK(tsv, query)` and `JSON_CONTAINS(json, value)` returning 0/1 must be created per database (see `FullTextSearchAwareEntity` for ready-made Postgres DDL).
- **Collections + pagination don't mix:** don't use entity graphs to fetch collections with pagination — LEFT JOINs on collections force in-memory pagination. Fetch associated collections with a second query using the page's IDs instead.
- **Delegation guard:** `convertToSearchBuilder(F)` / `findByFilter(F, Pageable)` must stay `default` methods in the repository interface (the startup check enforces this); the fragment's overriding implementations delegate to the proxy to avoid infinite recursion.
- Runs with class-level `@Transactional(readOnly = true)`; `rebuildFullTextSearchData()` overrides it with a read-write transaction — when the caller has no transaction, one read-write transaction spans all batches and a failure rolls back everything.

## See Also

- [EnhancedJpaSearchRepositoryFragment](../repository/EnhancedJpaSearchRepositoryFragment.md) — the fragment contract
- [EnhancedJpaSearchRepository](../repository/EnhancedJpaSearchRepository.md) — the aggregate repository interface users extend
- [EnhancedJpaRepositoryFragmentImpl](EnhancedJpaRepositoryFragmentImpl.md) — the parent fragment implementation
- [EnhancedJpaRepositoryFactory](../repository/EnhancedJpaRepositoryFactory.md) — attaches this fragment to search repositories
- [FullTextSearchAwareEntity](../domain/FullTextSearchAwareEntity.md), [EnhancedSqlDialect](../domain/EnhancedSqlDialect.md), [JpaConstants](../domain/JpaConstants.md)
- [UserOwnedEnhancedJpaSearchRepository](../repository/UserOwnedEnhancedJpaSearchRepository.md) — user-scoped specialization
- [Module README](../../../../../../README.md)
- Cucumber tests: [EnhancedJpaSearchRepositoryFragment.feature](../../../../../../src/test/resources/cucumber/EnhancedJpaSearchRepositoryFragment.feature)
