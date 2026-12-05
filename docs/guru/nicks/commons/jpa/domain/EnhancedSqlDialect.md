# EnhancedSqlDialect

`guru.nicks.commons.jpa.domain.EnhancedSqlDialect` — module `commons-jpa-starter`.

Enum abstraction of DB-specific SQL fragments (QueryDSL templates) so repository code stays portable. Reach for it when a repository needs raw-SQL templates for JSON search, full-text search (including ranking), sequence reads, or timestamp-to-date conversions. Currently only `POSTGRES` is implemented.

## Overview

- `POSTGRES` provides `String.format`-style templates for:
  - `getJsonContainsTemplate()` — search inside a `jsonb` column: `CAST(JSON_CONTAINS(%s , '%s') AS int) = 1`
  - `getFullTextSearchTemplate()` — match a `tsvector` column: `CAST(FULL_TEXT_SEARCH(%s , '%s') AS int) = 1`
  - `getFullTextSearchRankTemplate()` — rank as `double` for sorting: `CAST(FULL_TEXT_SEARCH_RANK(%s , '%s') AS double)`
  - `getNextSequenceValueTemplate()` — `SELECT nextval('%s')`
  - `getTimestampToDateBeginningOfWeek/OfMonth/OfQuarter/OfYearTemplate()` — `DATE_TRUNC(...)` variants
  - `getTimestampAsDateRangeTemplate()` — `DATE(%s AT TIME ZONE '%s') BETWEEN ? AND ?`
- `createLenientFullTextSearchCondition(Collection<String>)` joins words with `' OR '` so a record matches when *at least one* word matches (Postgres' native behavior is `AND`).
- `getMaxFullTextSearchDataLength()` — 1 MB − 1 byte, the `tsvector` size limit from the Postgres manual.
- Every template's arguments must be sanitized by the caller — they are interpolated, not bound as parameters (SQL injection risk).
- Consumers: [FullTextSearchAwareEntity](FullTextSearchAwareEntity.md) (max length) and the search repository fragment (templates); the active dialect is selected by [JpaInference](../JpaInference.md) via the `app.database.dialect` property.

## Quick Start

```java
import guru.nicks.commons.jpa.JpaInference;
import guru.nicks.commons.jpa.domain.EnhancedSqlDialect;

EnhancedSqlDialect dialect = JpaInference.DEFAULT_SQL_DIALECT; // POSTGRES

String condition = dialect.createLenientFullTextSearchCondition(List.of("guru", "nicks"));
// -> "guru OR nicks"   (to be passed into the search template below)

String ftsTemplate = dialect.getFullTextSearchTemplate();
// -> "CAST(FULL_TEXT_SEARCH(%s , '%s') AS int) = 1"
```

## Examples

### Full-text search with rank in QueryDSL

Templates are meant to be wrapped in QueryDSL's `BooleanTemplate` / `StringTemplate`:

```java
import guru.nicks.commons.jpa.domain.EnhancedSqlDialect;
import guru.nicks.commons.utils.text.TextUtils;

import com.querydsl.core.types.dsl.BooleanTemplate;
import com.querydsl.core.types.dsl.Expressions;
import com.querydsl.core.types.dsl.StringTemplate;

import java.util.List;

EnhancedSqlDialect dialect = EnhancedSqlDialect.POSTGRES;

String words = dialect.createLenientFullTextSearchCondition(List.of("terms", "search"));

BooleanTemplate matches = Expressions.booleanTemplate(
        String.format(dialect.getFullTextSearchTemplate(), "full_text_search_data", words));

StringTemplate rank = Expressions.stringTemplate(
        String.format(dialect.getFullTextSearchRankTemplate(), "full_text_search_data", words));
// use 'rank' in orderBy(...), cast to double for sorting
```

### Timestamp grouped by week / month in a given time zone

The template arguments are the column name and a time zone (`'+05:30'` or `'Europe/Paris'`). The date part depends on the zone: `'2026-01-01 00:00:00'` in UTC is `'2025-12-31 23:00:00'` in UTC−1.

```java
import guru.nicks.commons.jpa.domain.EnhancedSqlDialect;

EnhancedSqlDialect dialect = EnhancedSqlDialect.POSTGRES;

String byMonth = String.format(dialect.getTimestampToDateBeginningOfMonthTemplate(),
        "created_date", "UTC");
// -> "DATE(DATE_TRUNC('month', created_date AT TIME ZONE 'UTC'))"

String range = String.format(dialect.getTimestampAsDateRangeTemplate(), "created_date", "UTC");
// -> "DATE(created_date AT TIME ZONE 'UTC') BETWEEN ? AND ?"   (bind two java.sql.Date args)
```

### Next sequence value

```java
import guru.nicks.commons.jpa.domain.EnhancedSqlDialect;

String sql = String.format(EnhancedSqlDialect.POSTGRES.getNextSequenceValueTemplate(), "order_seq");
// -> "SELECT nextval('order_seq')"
```

## Notes

- **Sanitize every argument:** column names, values, sequence names, and time zones are substituted into the template string verbatim. Escape values before interpolation.
- **Template shape:** search templates return `condition = 1`-style expressions to wrap in a `BooleanTemplate`; the rank template returns a `double` to wrap in a `StringTemplate`.
- **Lenient ≠ ranked:** `createLenientFullTextSearchCondition` only joins chunks with `' OR '`; the Postgres functions `FULL_TEXT_SEARCH` / `FULL_TEXT_SEARCH_RANK` (recommended `websearch_to_tsquery('simple', ...)`) do the actual matching — see the SQL in [FullTextSearchAwareEntity](FullTextSearchAwareEntity.md) Notes.
- **1 MB cap rationale:** Postgres limits `tsvector` to 1 GB internally, but the enum is far more conservative (1 MB − 1), matching the documented practical limit; this value feeds `FullTextSearchAwareEntity.getMaxFullTextSearchDataLength()`.
- **Selecting the dialect:** set `app.database.dialect` (`JpaInference.SQL_DIALECT_PROPERTY_NAME`) to the enum name; the default is `POSTGRES`.

## See Also

- [FullTextSearchAwareEntity](FullTextSearchAwareEntity.md) — uses `getMaxFullTextSearchDataLength()` to cap generated ngram data
- [JpaInference](../JpaInference.md) — resolves the dialect from `app.database.dialect`
- [EnhancedJpaSearchRepository](../repository/EnhancedJpaSearchRepository.md) — repository API built on these templates
- [Module README](../../../../../../README.md)
