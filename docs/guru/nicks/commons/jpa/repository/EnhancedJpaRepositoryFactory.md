# EnhancedJpaRepositoryFactory

`guru.nicks.commons.jpa.repository.EnhancedJpaRepositoryFactory` — module `commons-jpa-starter`.

The Spring Data repository factory that attaches the module's custom functionality to repository proxies: it keeps the stock `SimpleJpaRepository` base class and appends [EnhancedJpaRepositoryFragmentImpl](../impl/EnhancedJpaRepositoryFragmentImpl.md) / [EnhancedJpaSearchRepositoryFragmentImpl](../impl/EnhancedJpaSearchRepositoryFragmentImpl.md) as repository fragments. Created per `EntityManager` by [EnhancedJpaRepositoryFactoryBean](EnhancedJpaRepositoryFactoryBean.md) — you wire it indirectly by setting `repositoryFactoryBeanClass`, never instantiate it yourself.

## Overview

- Extends `JpaRepositoryFactory` and overrides `getRepositoryFragments(RepositoryMetadata)` — the same extension hook Spring Data JPA itself uses for Querydsl support since 3.2.
- Fragment selection per repository interface:
  - extends [EnhancedJpaSearchRepository](EnhancedJpaSearchRepository.md) → [EnhancedJpaSearchRepositoryFragmentImpl](../impl/EnhancedJpaSearchRepositoryFragmentImpl.md)
  - extends [EnhancedJpaRepository](EnhancedJpaRepository.md) → [EnhancedJpaRepositoryFragmentImpl](../impl/EnhancedJpaRepositoryFragmentImpl.md)
  - anything else (e.g. plain `JpaRepository`) → no custom fragments, stock behavior untouched
- `UserOwnedEnhancedJpaSearchRepository` subinterfaces need no fragment of their own: their methods are derived queries or `default` ones.
- QueryDSL support comes from the stock fragment contributed by the superclass, appended after the custom ones.
- Holds its own references to `EntityManager`, `ApplicationContext`, [JpaInference](../JpaInference.md) and a Jackson `ObjectMapper`, which it passes to the fragment constructors.

## Quick Start

```java
// indirect wiring (the only intended usage) — see EnhancedJpaRepositoryFactoryBean:
@EnableJpaRepositories(
        basePackages = "com.mycompany",
        repositoryFactoryBeanClass = EnhancedJpaRepositoryFactoryBean.class)
```

With this single line every repository extending [EnhancedJpaRepository](EnhancedJpaRepository.md) / [EnhancedJpaSearchRepository](EnhancedJpaSearchRepository.md) gets its fragment; plain repositories keep stock behavior.

## Examples

### Fragment decision matrix

```java
interface DocumentRepository extends EnhancedJpaRepository<DocumentEntity, UUID, DocumentNotFoundException> {}
// -> EnhancedJpaRepositoryFragmentImpl

interface FolderRepository extends EnhancedJpaSearchRepository<FolderEntity, UUID, FolderNotFoundException, Void> {}
// -> EnhancedJpaSearchRepositoryFragmentImpl (checked first: search repositories are a subset of plain ones)

interface TagRepository extends JpaRepository<TagEntity, UUID> {}
// -> no custom fragment
```

### Method routing order

Custom fragments are appended **before** the superclass' fragments, and the repository base class (`SimpleJpaRepository`) target is always last. Routing is first-match-wins, which is why the fragment's `getById` deliberately overrides the deprecated `SimpleJpaRepository#getById(Serializable)`.

## Notes

- **Fragments are plain objects, not beans:** the factory instantiates one per repository (with `entityManager`, the repository interface, `jpaInference`, `applicationContext`, `objectMapper`); misconfigurations (wrong generic parameters, missing `default` methods in search repositories) fail at startup, not at runtime.
- **Raw types are intentional:** the fragment is appended via `RepositoryFragment.implemented(...)` with a raw constructor call — generics are inferred reflectively inside the fragment.
- **Ordering verified against Spring Data 3.5:** custom-before-stock is what makes method routing deterministic; don't rely on it for anything beyond that contract.

## See Also

- [EnhancedJpaRepositoryFactoryBean](EnhancedJpaRepositoryFactoryBean.md) — the `@EnableJpaRepositories` entry point that creates this factory
- [EnhancedJpaRepository](EnhancedJpaRepository.md), [EnhancedJpaSearchRepository](EnhancedJpaSearchRepository.md) — the interfaces that trigger fragment attachment
- [EnhancedJpaRepositoryFragmentImpl](../impl/EnhancedJpaRepositoryFragmentImpl.md), [EnhancedJpaSearchRepositoryFragmentImpl](../impl/EnhancedJpaSearchRepositoryFragmentImpl.md) — the fragments it builds
- [JpaInference](../JpaInference.md) — passed into every fragment
- [CommonsJpaAutoConfiguration](../config/CommonsJpaAutoConfiguration.md) — documents the required `@EnableJpaRepositories` setup
- [Module README](../../../../../../README.md)
