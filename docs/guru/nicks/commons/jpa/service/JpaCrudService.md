# JpaCrudService

`guru.nicks.commons.jpa.service.JpaCrudService` — module `commons-jpa-starter`.

A `@FunctionalInterface` bridge between the generic `CrudService` contract (`guru.nicks.commons.service.CrudService`) and Spring Data JPA: implement just `getRepository()` and get the full CRUD surface for free, delegating to an [EnhancedJpaRepository](../repository/EnhancedJpaRepository.md). Reach for it in app services that should expose repository operations without re-declaring them.

## Overview

- Extends `guru.nicks.commons.service.CrudService<T, ID>` (module `commons-utils`) and implements every method by delegation — the interface is functional because only `getRepository()` remains abstract.
- Everything is transactional without annotations: `SimpleJpaRepository` declares `@Transactional(readOnly = true)` at class level and `@Transactional` on write methods.
- Delegating methods: `save`, `saveAll`, `delete`, `deleteById`, `deleteAllById`, `existsById`, `findById`, `getById` (the enhanced find-or-throw, throwing the repository's `E`), `findAllByIdPreserveOrder`, `findAll(Pageable)`.
- Two `@Transactional` mapping helpers — `getByIdAndThen(ID, Function<? super T, R>)` and `saveAndThen(T, Function<? super T, R>)` — run the entity + mapper call **within the same transaction**, which is what makes mapping lazily loaded properties possible.
- `EnhancedJpaRepository<T, ID, ?> getRepository()` — the only method to implement; the wildcard allows any "not found" exception type.

## Quick Start

```java
import guru.nicks.commons.jpa.repository.EnhancedJpaRepository;
import guru.nicks.commons.jpa.service.JpaCrudService;
import org.springframework.stereotype.Service;

@Service
public class DocumentService implements JpaCrudService<DocumentEntity, String> {

    private final DocumentRepository repository;

    public DocumentService(DocumentRepository repository) {
        this.repository = repository;
    }

    @Override
    public EnhancedJpaRepository<DocumentEntity, String, ?> getRepository() {
        return repository;
    }
}

// all inherited:
DocumentEntity doc = documentService.getById(id);
documentService.save(entity);
boolean present = documentService.existsById(id);
```

## Examples

### Transactional find + map (lazy properties)

```java
DocumentDto dto = documentService.getByIdAndThen(id, documentMapper::toDto);
// mapper runs inside the read-only transaction -> lazily loaded associations available
```

### Transactional save + map

```java
DocumentDto saved = documentService.saveAndThen(entity, documentMapper::toDto);
// returned DTO is mapped from the managed (saved) entity, still inside the transaction
```

### Order-preserving bulk read

```java
List<DocumentEntity> docs = documentService.findAllByIdPreserveOrder(List.of(id3, id1, id2));
// same order as the input — inherited from the enhanced repository
```

### Paging

```java
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;

Page<DocumentEntity> page = documentService.findAll(PageRequest.of(0, 20));
```

## Notes

- **`getById` throws the repository's exception:** delegation goes to [EnhancedJpaRepository](../repository/EnhancedJpaRepository.md)`#getById`, i.e. the `E` type of the concrete repository, not `EntityNotFoundException`.
- **The repository must be enhanced:** `getRepository()` returns `EnhancedJpaRepository<T, ID, ?>`; a plain `JpaRepository` won't compile as the return value — that's by design, since `getById` / `findAllByIdPreserveOrder` are enhanced methods.
- **Override freely:** any default method can be overridden in the implementing service (e.g. to add validation before `save`).
- Null arguments are rejected by the repository proxy layer (see the repository docs).

## See Also

- [EnhancedJpaRepository](../repository/EnhancedJpaRepository.md) — the repository contract backing this service
- [EnhancedJpaSearchRepository](../repository/EnhancedJpaSearchRepository.md) — for search-capable services
- [UserOwnedEnhancedJpaSearchRepository](../repository/UserOwnedEnhancedJpaSearchRepository.md) — user-scoped repositories
- [CommonsJpaAutoConfiguration](../config/CommonsJpaAutoConfiguration.md) — module wiring overview
- [Module README](../../../../../../README.md)
- Cucumber tests: [JpaCrudService.feature](../../../../../../src/test/resources/cucumber/JpaCrudService.feature)
