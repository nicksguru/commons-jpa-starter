# EnhancedJpaRepositoryFactoryBean

`guru.nicks.commons.jpa.repository.EnhancedJpaRepositoryFactoryBean` — module `commons-jpa-starter`.

The `@EnableJpaRepositories` entry point of the module: a `JpaRepositoryFactoryBean` subclass that swaps Spring Data's default factory for [EnhancedJpaRepositoryFactory](EnhancedJpaRepositoryFactory.md), thereby attaching the enhanced fragments to every matching repository proxy. One annotation attribute is all the wiring a project needs.

## Overview

- Extends `JpaRepositoryFactoryBean<R extends JpaRepository<T, ID>, T extends Persistable<ID>, ID extends Serializable>`; constructor autowires the repository interface, `ApplicationContext` and [JpaInference](../JpaInference.md) (all provided by Spring / the starter).
- `createRepositoryFactory(EntityManager)` returns `new EnhancedJpaRepositoryFactory(entityManager, applicationContext, jpaInference, OBJECT_MAPPER)`.
- Ships its own Jackson 2 `ObjectMapper` (`JsonMapper.builder().addModule(new JavaTimeModule()).build()`): Spring Boot 4 autoconfigures Jackson 3 only, so there is no injectable Jackson 2 bean anymore; Java 8 date/time handling matches what Boot used to configure.
- Repositories extending anything else (plain `JpaRepository`, `CrudRepository`) are unaffected — the factory contributes no fragments for them.

## Quick Start

```java
import guru.nicks.commons.jpa.repository.EnhancedJpaRepositoryFactoryBean;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

@Configuration
@EnableJpaRepositories(
        basePackages = "com.mycompany",
        repositoryFactoryBeanClass = EnhancedJpaRepositoryFactoryBean.class)
@EntityScan(basePackages = "com.mycompany")
public class JpaConfig {
}
```

After this, repositories extending [EnhancedJpaRepository](EnhancedJpaRepository.md) or [EnhancedJpaSearchRepository](EnhancedJpaSearchRepository.md) expose the enhanced methods (find-or-throw `getById`, batched saves, search, FTS reindexing).

## Examples

### What the wiring enables

```java
@Repository
public interface DocumentRepository
        extends EnhancedJpaRepository<DocumentEntity, UUID, DocumentNotFoundException> {
}

// in a service, after constructor injection:
DocumentEntity doc = documentRepository.getById(id);            // throws DocumentNotFoundException
documentRepository.saveAllAndFlushInBatches(documents, 100);    // flush+clear per 100 rows
```

### Multi-datasource setups

Declare `@EnableJpaRepositories(repositoryFactoryBeanClass = ...)` per `EntityManagerFactory` — each factory bean instance creates its own [EnhancedJpaRepositoryFactory](EnhancedJpaRepositoryFactory.md) bound to that `EntityManager`, which is how tenant-specific repositories receive the enhanced functionality too.

## Notes

- **Spring Boot 4 / Jackson 2:** the internal `ObjectMapper` is static and module-local (not a bean); it is only used by the search fragment for JSON value serialization (`createJsonContainsPredicate`).
- **Not a bean you create:** Spring instantiates it once per repository interface via the standard `@EnableJpaRepositories` machinery; the constructor signature is part of that contract.
- **Startup failures are informative:** wrong generic parameters on a repository interface or a search repository missing its `default` methods abort application startup with an `IllegalArgumentException` naming the offending interface.

## See Also

- [EnhancedJpaRepositoryFactory](EnhancedJpaRepositoryFactory.md) — the factory this bean creates; fragment selection logic
- [EnhancedJpaRepository](EnhancedJpaRepository.md), [EnhancedJpaSearchRepository](EnhancedJpaSearchRepository.md) — repositories that benefit from the wiring
- [JpaInference](../JpaInference.md) — injected into the factory and fragments
- [CommonsJpaAutoConfiguration](../config/CommonsJpaAutoConfiguration.md) — shows the recommended configuration snippet
- [Module README](../../../../../../README.md)
