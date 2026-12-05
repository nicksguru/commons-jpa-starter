# EnhancedJpaSearchRepositoryFragment

`guru.nicks.commons.jpa.repository.EnhancedJpaSearchRepositoryFragment` — module `commons-jpa-starter`.

The search-related contract contributed to [EnhancedJpaSearchRepository](EnhancedJpaSearchRepository.md): the two methods your repository must implement, the full-text search pipeline, JSON column predicates, batch reindexing and null-safe predicate helpers. Implemented by [EnhancedJpaSearchRepositoryFragmentImpl](../impl/EnhancedJpaSearchRepositoryFragmentImpl.md).

## Overview

- Deliberately extends nothing — Spring Data treats it as a *fragment*, and fragment discovery through [EnhancedJpaSearchRepository](EnhancedJpaSearchRepository.md) is transitive.
- `Set<String> METHODS_TO_IMPLEMENT = Set.of("convertToSearchBuilder", "findByFilter")` — verified at startup; a repository missing them as `default` methods fails with `IllegalArgumentException` listing the names.
- **Must be implemented by your repository:**
  - `BooleanBuilder convertToSearchBuilder(F filter)` — filter → QueryDSL predicate (never add FTS text here)
  - `Page<T> findByFilter(F filter, Pageable pageable)` — delegate to the 5-argument overload below
- **Implemented by the fragment:**
  - `Page<T> findByFilter(F filter, Supplier<String> fullTextSearchSupplier, Pageable pageable, EntityPathBase<T> queryDslEntity, Supplier<EntityGraph<T>> entityGraphSupplier)` — filter + ngram FTS + pagination + entity graph
  - `Predicate createJsonContainsPredicate(String propertyName, Object value)` — SQL-injection-safe JSON column search
  - `long rebuildFullTextSearchData()` — batch reindex of all rows
- **Default helpers:** `andIfNotNull(Supplier<V>, BooleanBuilder, Function<V, Predicate>)` and `andIfNotBlank(Supplier<String>, BooleanBuilder, Function<String, Predicate>)` add conditions only for present values.

## Quick Start

```java
import com.querydsl.core.BooleanBuilder;
import guru.nicks.commons.jpa.repository.EnhancedJpaSearchRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.transaction.annotation.Transactional;

public interface DocumentRepository
        extends EnhancedJpaSearchRepository<DocumentEntity, UUID, DocumentNotFoundException, DocumentFilter> {

    @Override
    @Transactional(readOnly = true)
    default Page<DocumentEntity> findByFilter(DocumentFilter filter, Pageable pageable) {
        return findByFilter(filter, () -> filter.searchText(), pageable,
                QDocumentEntity.documentEntity, () -> null);
    }

    @Override
    default BooleanBuilder convertToSearchBuilder(DocumentFilter filter) {
        var builder = new BooleanBuilder();
        andIfNotBlank(filter::name, builder,
                QDocumentEntity.documentEntity.name::containsIgnoreCase);
        return builder;
    }
}
```

## Examples

### Conditional predicate building

The helpers accept `Supplier`s because the repository proxy rejects `null` method arguments outright:

```java
var builder = new BooleanBuilder();
andIfNotNull(filter::ownerId, builder, QDocumentEntity.documentEntity.owner.id::eq);
andIfNotBlank(filter::name, builder, QDocumentEntity.documentEntity.name::containsIgnoreCase);
// conditions added only for non-null / non-blank values respectively
```

### The full search overload

```java
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.EntityGraph.EntityGraphType; // hint applied internally

Page<DocumentEntity> page = documentRepository.findByFilter(
        new DocumentFilter("document", "alpa"),   // filter (goes through convertToSearchBuilder)
        () -> "alpa",                             // FTS text; null/blank disables FTS
        PageRequest.of(0, 20),                    // pagination; sort defaults to search rank (desc)
        QDocumentEntity.documentEntity,           // from QueryDSL: QSomeEntity.someEntity
        () -> null);                              // entity graph supplier, may return null
```

`alpa` matches `Alpha` because search compares ngrams, not raw words — words shorter than the minimum ngram length are never found.

### JSON column predicate

```java
Predicate colorIsRed = documentRepository.createJsonContainsPredicate("metadata", "red");
builder.and(colorIsRed);
```

### Batch reindex

```java
@Transactional
long processed = documentRepository.rebuildFullTextSearchData();
```

## Notes

- **Startup contract:** `METHODS_TO_IMPLEMENT` is checked when the fragment is constructed — a repository that doesn't implement both methods as `default` never starts.
- **FTS prerequisites:** the entity must extend `FullTextSearchAwareEntity`; `rebuildFullTextSearchData()` additionally fails with `IllegalStateException` on non-FTS domain types. DB functions `FULL_TEXT_SEARCH` / `FULL_TEXT_SEARCH_RANK` / `JSON_CONTAINS` (0/1) must exist per database.
- **`_searchRank` pseudofield:** to sort by relevance, put `FullTextSearchAwareEntity.SEARCH_RANK_PSEUDOFIELD` in the `Pageable`'s sort; any other explicit sort wins over the rank default.
- **Property names are validated:** `createJsonContainsPredicate` accepts only names matching `^[a-zA-Z_][a-zA-Z0-9_]*$`; values are JSON-quoted, so injection through the value is not possible.

## See Also

- [EnhancedJpaSearchRepository](EnhancedJpaSearchRepository.md) — the aggregate repository interface
- [EnhancedJpaSearchRepositoryFragmentImpl](../impl/EnhancedJpaSearchRepositoryFragmentImpl.md) — the implementation
- [EnhancedJpaRepositoryFragment](EnhancedJpaRepositoryFragment.md) — the base fragment contract
- [FullTextSearchAwareEntity](../domain/FullTextSearchAwareEntity.md) — FTS fields, `_searchRank`, Postgres DDL
- [Module README](../../../../../../README.md)
- Cucumber tests: [EnhancedJpaSearchRepositoryFragment.feature](../../../../../../src/test/resources/cucumber/EnhancedJpaSearchRepositoryFragment.feature)
