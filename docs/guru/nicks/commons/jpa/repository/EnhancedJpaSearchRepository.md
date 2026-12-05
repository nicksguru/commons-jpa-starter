# EnhancedJpaSearchRepository

`guru.nicks.commons.jpa.repository.EnhancedJpaSearchRepository` — module `commons-jpa-starter`.

The base repository interface for entities you search by filter, ngram full-text search (FTS) or JSON column content: [EnhancedJpaRepository](EnhancedJpaRepository.md) (all base capabilities, including QueryDSL's `QuerydslPredicateExecutor`) plus the search contract of [EnhancedJpaSearchRepositoryFragment](EnhancedJpaSearchRepositoryFragment.md). Requires slightly more setup than the plain base interface — two `default` methods must be implemented in your repository.

## Overview

- `@NoRepositoryBean` aggregate: `EnhancedJpaRepository<T, ID, E>` + `EnhancedJpaSearchRepositoryFragment<T, ID, F>`.
- Type parameters: `T extends Persistable<ID>` (extend `FullTextSearchAwareEntity` if FTS is needed), `ID extends Serializable`, `E extends RuntimeException` (find-or-throw), `F` — your filter type (pass `Void` for no filter).
- **Your repository must implement** (`EnhancedJpaSearchRepositoryFragment.METHODS_TO_IMPLEMENT`; startup fails with `IllegalArgumentException` otherwise):
  - `BooleanBuilder convertToSearchBuilder(F filter)` — filter to QueryDSL predicate (no FTS logic here!)
  - `Page<T> findByFilter(F filter, Pageable pageable)` — delegate to the 5-argument overload
- Provided by the fragment: the real `findByFilter(filter, fullTextSearchSupplier, pageable, queryDslEntity, entityGraphSupplier)` pipeline, `createJsonContainsPredicate(propertyName, value)`, `rebuildFullTextSearchData()`, plus `andIfNotNull` / `andIfNotBlank` predicate helpers.
- Built through [EnhancedJpaRepositoryFactoryBean](EnhancedJpaRepositoryFactoryBean.md); the fragment implementation is [EnhancedJpaSearchRepositoryFragmentImpl](../impl/EnhancedJpaSearchRepositoryFragmentImpl.md).

## Quick Start

```java
import com.querydsl.core.BooleanBuilder;
import guru.nicks.commons.jpa.repository.EnhancedJpaSearchRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

public record DocumentFilter(String name, String searchText) {
}

public interface DocumentRepository
        extends EnhancedJpaSearchRepository<DocumentEntity, UUID, DocumentNotFoundException, DocumentFilter> {

    @Override
    @Transactional(readOnly = true)
    default Page<DocumentEntity> findByFilter(DocumentFilter filter, Pageable pageable) {
        return findByFilter(
                filter,
                () -> (filter == null) ? null : filter.searchText(), // null/blank = no FTS
                pageable,
                QDocumentEntity.documentEntity,                      // QueryDSL Q-class path
                () -> null);                                         // entity graph supplier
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

## Examples

### Searching with filter, FTS, pagination and sorting

```java
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

var filter = new DocumentFilter("document", "alpa"); // 'alpa' matches 'Alpha' via ngrams
Page<DocumentEntity> page = documentRepository.findByFilter(filter, PageRequest.of(0, 20));

// default sorting is by search rank (desc) when FTS text is present; explicit sort:
var sorted = PageRequest.of(0, 20, Sort.by("name"));
Page<DocumentEntity> byName = documentRepository.findByFilter(filter, sorted);
```

Blank `searchText` disables FTS and returns everything matching the filter; when FTS is on and no explicit sort is requested, results are ranked (prefix-ngram matches outrank infix ones with weighted tsvector data).

### Searching inside a JSON column

```java
import com.querydsl.core.types.Predicate;

Predicate metadataContains = documentRepository.createJsonContainsPredicate("metadata", "red");
```

### Full reindex

```java
import org.springframework.transaction.annotation.Transactional;

@Transactional
public long reindexAll() {
    return documentRepository.rebuildFullTextSearchData(); // processes rows in 500-row pages
}
```

## Notes

- **Entity prerequisites:** FTS requires the entity to extend `FullTextSearchAwareEntity` and requires the DB functions `FULL_TEXT_SEARCH`, `FULL_TEXT_SEARCH_RANK` (and `JSON_CONTAINS` for JSON search) to exist — see [FullTextSearchAwareEntity](../domain/FullTextSearchAwareEntity.md) for ready-made Postgres DDL.
- **Don't put FTS into `convertToSearchBuilder`:** the search text is handled by the 5-argument `findByFilter` — adding it to the predicate would double-apply it.
- **Collections + pagination don't mix:** don't fetch collections via entity graphs with pagination (LEFT JOINs force in-memory pagination); fetch them with a second query using the page's IDs.
- **Nulls rejected at the proxy boundary:** that's why filter values reach `convertToSearchBuilder` / `andIfNotBlank` wrapped in `Supplier`s.
- The 2-argument `findByFilter` must be annotated `@Transactional(readOnly = true)` in your interface and must delegate to the 5-argument overload — this is exactly the pattern shown above.

## See Also

- [EnhancedJpaSearchRepositoryFragment](EnhancedJpaSearchRepositoryFragment.md) — the search contract and helper methods
- [EnhancedJpaRepository](EnhancedJpaRepository.md) — the inherited base capabilities
- [EnhancedJpaSearchRepositoryFragmentImpl](../impl/EnhancedJpaSearchRepositoryFragmentImpl.md) — implementation and gotchas
- [UserOwnedEnhancedJpaSearchRepository](UserOwnedEnhancedJpaSearchRepository.md) — user-scoped specialization
- [FullTextSearchAwareEntity](../domain/FullTextSearchAwareEntity.md), [EnhancedSqlDialect](../domain/EnhancedSqlDialect.md) — FTS plumbing
- [Module README](../../../../../../README.md)
- Cucumber tests: [EnhancedJpaSearchRepositoryFragment.feature](../../../../../../src/test/resources/cucumber/EnhancedJpaSearchRepositoryFragment.feature)
