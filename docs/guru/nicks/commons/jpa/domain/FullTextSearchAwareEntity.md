# FullTextSearchAwareEntity

`guru.nicks.commons.jpa.domain.FullTextSearchAwareEntity` — module `commons-jpa-starter`.

Abstract `@MappedSuperclass` (extends [AuditableEntity](AuditableEntity.md)) for entities that support full-text search. It automatically builds ngram-based search data from the entity's text fields on every insert/update, keeps a checksum to skip rebuilding for unchanged content, and provides sort-criteria helpers for rank-ordered queries. Extend it when a table needs "search-as-you-type" matching of partial words.

## Overview

- Subclasses implement three abstract members: `getFullTextSearchData()` / `setFullTextSearchData(String)` (the persisted tsvector-like column), `getNgramUtilsConfig()` (ngram generation parameters), and `getFullTextSearchDataSuppliers()` (which text fields feed the index).
- `@PrePersist` / `@PreUpdate` callback `rebuildFullTextSearchDataBeforeInsertOrUpdate()` regenerates the search data only when the content checksum changed; `rebuildFullTextSearchData(boolean enforce)` can force a rebuild (batch reindexing after ngram-logic changes).
- `fullTextSearchDataChecksum` is itself persisted to make the skip-decision cheap.
- Static `initSortCriteria(String, Pageable)` injects default sorting: by `SEARCH_RANK_PSEUDOFIELD` (`_searchRank`, desc) when a search text is present, else by `createdDate` (desc).
- `getMaxFullTextSearchDataLength()` caps the generated data — typically borrowed from `EnhancedSqlDialect.getMaxFullTextSearchDataLength()`.
- With `NgramUtilsConfig.isWeightedTsvector()` on, data is stored in weighted tsvector format (`'chunk':positionWeight`): weight `A` for short words and prefix ngrams, `B` for infix ngrams, so prefix matches rank above infix ones.
- Requires DB columns (Liquibase, Postgres): `<column name="full_text_search_data" type="tsvector"/>` and `<column name="full_text_search_data_checksum" type="varchar(255)"/>`.

## Quick Start

```java
import guru.nicks.commons.jpa.domain.FullTextSearchAwareEntity;
import guru.nicks.commons.jpa.JpaInference;
import guru.nicks.commons.utils.text.NgramUtilsConfig;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.annotation.Nonnull;
import jakarta.persistence.Transient;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.ToString;
import lombok.experimental.SuperBuilder;

import java.util.Collection;
import java.util.List;
import java.util.function.Supplier;

@Getter
@ToString(callSuper = true)
@SuperBuilder
public class Article extends FullTextSearchAwareEntity<String> {

    private String title;
    private String body;

    @ToString.Exclude
    @Getter(onMethod_ = @Override)
    private String fullTextSearchData;

    @Override
    public void setFullTextSearchData(String value) {
        this.fullTextSearchData = value;
    }

    @Override
    public int getMaxFullTextSearchDataLength() {
        return JpaInference.DEFAULT_SQL_DIALECT.getMaxFullTextSearchDataLength();
    }

    @Nonnull
    @Override
    public NgramUtilsConfig getNgramUtilsConfig() {
        return NgramUtilsConfig.DEFAULT;
    }

    @Getter(value = AccessLevel.PROTECTED, onMethod_ = @Override)
    @JsonIgnore
    @ToString.Exclude
    @Transient
    private final Collection<Supplier<String>> fullTextSearchDataSuppliers =
            List.of(this::getTitle, this::getBody);
}
```

On `repository.save(article)`, `fullTextSearchData` is generated from `title` + `body` ngrams automatically; changing only `title` rebuilds it, saving again with no text change skips the work (checksum).

## Examples

### Default sorting for search pages

`initSortCriteria(...)` fills in sorting only when the caller did not specify any (or asked explicitly for the rank pseudofield). Sorting by `_searchRank` ascending is overridden to descending:

```java
import guru.nicks.commons.jpa.domain.FullTextSearchAwareEntity;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

Pageable ranked = FullTextSearchAwareEntity.initSortCriteria(
        "hibernate", PageRequest.of(0, 20));
// -> sort = _searchRank desc   (search text is not blank)

Pageable byDate = FullTextSearchAwareEntity.initSortCriteria(
        null, PageRequest.of(0, 20, Sort.unsorted()));
// -> sort = createdDate desc  (AuditableEntity.Fields.createdDate)

Pageable untouched = FullTextSearchAwareEntity.initSortCriteria(
        "hibernate", PageRequest.of(0, 20, Sort.by("title")));
// -> returned as-is: caller already chose a sort order
```

The `findByFilter(...)` methods of the search repository call this helper for you; the pseudofield is only meaningful there, never as a real JPA property.

### Forced rebuild (batch reindexing)

After changing the ngram config, persisted checksums still match the (unchanged) text, so JPA callbacks would skip the rebuild. Use `enforce = true` in a batch job:

```java
import guru.nicks.commons.jpa.domain.FullTextSearchAwareEntity;

article.rebuildFullTextSearchData(true);   // rebuild even if checksum matches
articleRepository.save(article);
```

The JPA callbacks call the same method with `enforce = false`.

## Notes

- **Abstract contract:** `getFullTextSearchData()` must return the property mapped to the DB `tsvector` column, and it must be a *declared property of the subclass* (see the Liquibase columns above). Mark it `@ToString.Exclude` — it can get long.
- **Only JPA saves update the data:** the field is refreshed by `@PrePersist` / `@PreUpdate`; bulk updates bypassing the entity lifecycle leave stale search data.
- **Suppliers must stringify explicitly:** `getFullTextSearchDataSuppliers()` returns getters (`this::getTitle`), not `Object.toString()` — this gives predictable treatment of lists, enums, and numbers. `null` suppliers and blank values are ignored.
- **Rough sizing:** ~100 words yield ~1000 ngrams; keep the cap from `getMaxFullTextSearchDataLength()` in mind when adding fields to the suppliers list.
- **Checksum streaming:** the checksum is computed while supplier values are collected, so on the unchanged-content path neither the joined text nor its byte representation is materialized.
- **Postgres helper functions:** the templates of `EnhancedSqlDialect` rely on per-database functions, recommended as
  `CREATE OR REPLACE FUNCTION FULL_TEXT_SEARCH(t tsvector, q text) RETURNS int ... SELECT CASE WHEN t @@ websearch_to_tsquery('simple', q) THEN 1 ELSE 0 END`
  and `FULL_TEXT_SEARCH_RANK(t tsvector, q text) ... SELECT ts_rank(t, websearch_to_tsquery('simple', q))`. With the default `ts_rank` weights (`{0.1, 0.2, 0.4, 1.0}` for `D/C/B/A`), a weight-`A` (prefix) match is worth 2.5× a weight-`B` (infix) one.
- **`@Basic` on the checksum:** formally optional, but QueryDSL doesn't see the property without that annotation.

## See Also

- [AuditableEntity](AuditableEntity.md) — the parent class (audit fields, `createdDate` default sort)
- [EnhancedSqlDialect](EnhancedSqlDialect.md) — search templates and the max-data-length cap
- [EnhancedJpaSearchRepository](../repository/EnhancedJpaSearchRepository.md) — `findByFilter(...)` API that applies `initSortCriteria(...)`
- [JpaInference](../JpaInference.md) — dialect selection (`app.database.dialect`)
- `FullTextSearchUtils` (module `commons-utils`, inline reference) — `collectFtsDataSource(...)` / `buildFtsData(...)` used internally
- Cucumber tests: [FullTextSearchAwareEntity.feature](../../../../../../src/test/resources/cucumber/FullTextSearchAwareEntity.feature), [FullTextSearchWeights.feature](../../../../../../src/test/resources/cucumber/FullTextSearchWeights.feature)
- [Module README](../../../../../../README.md)
