# [Nicks.Guru](https://nicks.guru) Commons JPA Starter

![Latest version](https://img.shields.io/maven-central/v/guru.nicks.commons/jpa-starter?filter=!25.*&label=Latest%20version:&cacheSeconds=10800)
:rocket:
![Release date](https://img.shields.io/maven-central/last-update/guru.nicks.commons/jpa-starter?label=&color=orange&cacheSeconds=10800)

JPA starter.

## Versioning

The version format is inspired by [Scalver](https://scalver.org) and looks like `M.yymmdd.N` (in UTC timezone), where:

* `M`  - major version, same as in [SemVer](https://semver.org): starts from 0, increments in case of backwards
  incompatibility
* `yy` - year minus 2000: 25 for 2025, 100 for 2100
* `mm` - month (zero-padded): 01 = Jan, 02 = Feb, 12 = Dec
* `dd` - day of month (zero-padded): 01 to 31
* `N`  - incremental build number, starts from 0 every day

## Usage

See full version history on
[Maven Central](https://central.sonatype.com/namespace/guru.nicks.commons), use as follows:

```xml
<dependencyManagement>
    <dependencies>
        <dependency>
            <groupId>guru.nicks.commons</groupId>
            <artifactId>bom</artifactId>
            <!-- 400.* for Sprint Boot 4; 300.* for Spring Boot 3 -->
            <version>400.261119.0</version>
            <type>pom</type>
            <scope>import</scope>
        </dependency>
    </dependencies>
</dependencyManagement>

<dependencies>
<dependency>
    <groupId>guru.nicks.commons</groupId>
    <artifactId>jpa-starter</artifactId>
</dependency>
</dependencies>
```

## Documentation

To browse the API documentation, click [here](https://nicks.guru/commons/commons-jpa-starter/apidocs).

This software adheres to the BDD (Behavior-Driven Development) approach. See module usage examples in Cucumber
test [scenarios](src/test/resources/cucumber/) and [steps](src/test/java/guru/nicks/cucumber/).

### Usage Examples

Copy-paste-ready boilerplate for the classes of this module, one page per class (docs mirror the package structure).

#### `guru.nicks.commons.jpa`

| Class                                                                               | Purpose                                                                                           |
|-------------------------------------------------------------------------------------|---------------------------------------------------------------------------------------------------|
| [GeometryFactoryQualifier](docs/guru/nicks/commons/jpa/GeometryFactoryQualifier.md) | Inject JTS `GeometryFactory` beans by `GEO`/`PLANAR` type instead of bean name                    |
| [JpaInference](docs/guru/nicks/commons/jpa/JpaInference.md)                         | Infer real table/column names from entity metadata for raw SQL; run code with auto-flush disabled |

#### `jpa.config`

| Class                                                                                            | Purpose                                                                                                   |
|--------------------------------------------------------------------------------------------------|-----------------------------------------------------------------------------------------------------------|
| [CommonsJpaAutoConfiguration](docs/guru/nicks/commons/jpa/config/CommonsJpaAutoConfiguration.md) | Wires shared `EntityManager`, audit interceptor, geometry factories, PostGIS dialect, converters, mappers |

#### `jpa.domain`

| Class                                                                                        | Purpose                                                                                |
|----------------------------------------------------------------------------------------------|----------------------------------------------------------------------------------------|
| [AuditableEntity](docs/guru/nicks/commons/jpa/domain/AuditableEntity.md)                     | `@MappedSuperclass` with automatic created/modified timestamps and authorship          |
| [AuditDetails](docs/guru/nicks/commons/jpa/domain/AuditDetails.md)                           | `@Embeddable` authorship value object: `userId` + `traceId`                            |
| [EnhancedSqlDialect](docs/guru/nicks/commons/jpa/domain/EnhancedSqlDialect.md)               | Portable DB-specific SQL templates (JSON/FTS search, sequences) — currently `POSTGRES` |
| [FullTextSearchAwareEntity](docs/guru/nicks/commons/jpa/domain/FullTextSearchAwareEntity.md) | `@MappedSuperclass` with automatic ngram-based full-text search data + change checksum |
| [GeometryFactoryType](docs/guru/nicks/commons/jpa/domain/GeometryFactoryType.md)             | `GEO` (spherical WGS84) vs `PLANAR` geometry factory selector                          |
| [JpaConstants](docs/guru/nicks/commons/jpa/domain/JpaConstants.md)                           | Constants for entity declarations and internal pagination                              |
| [MyJpaProperties](docs/guru/nicks/commons/jpa/domain/MyJpaProperties.md)                     | Raw connection coordinates under `spring.datasource.my` for custom datasource URLs     |

#### `jpa.generator` — Hibernate ID generators

| Class                                                                                                                         | Purpose                                                                                  |
|-------------------------------------------------------------------------------------------------------------------------------|------------------------------------------------------------------------------------------|
| [SequenceBasedTimeSortableIdGenerator](docs/guru/nicks/commons/jpa/generator/SequenceBasedTimeSortableIdGenerator.md)         | String IDs: DB sequence → time-sortable ID (B-tree locality + DB uniqueness)             |
| [SequenceBasedTimeSortableIdGeneratorImpl](docs/guru/nicks/commons/jpa/generator/SequenceBasedTimeSortableIdGeneratorImpl.md) | Generator engine behind the annotation                                                   |
| [UuidV4CrockfordBase32Generator](docs/guru/nicks/commons/jpa/generator/UuidV4CrockfordBase32Generator.md)                     | String IDs: random UUIDv4 as 26-char Crockford Base32 (safe to expose)                   |
| [UuidV4CrockfordBase32GeneratorImpl](docs/guru/nicks/commons/jpa/generator/UuidV4CrockfordBase32GeneratorImpl.md)             | Generator engine behind the annotation                                                   |
| [UuidV7CrockfordBase32Generator](docs/guru/nicks/commons/jpa/generator/UuidV7CrockfordBase32Generator.md)                     | String IDs: time-sortable UUIDv7 as 26-char Crockford Base32 (default for internal data) |
| [UuidV7CrockfordBase32GeneratorImpl](docs/guru/nicks/commons/jpa/generator/UuidV7CrockfordBase32GeneratorImpl.md)             | Generator engine behind the annotation                                                   |
| [UuidV7Generator](docs/guru/nicks/commons/jpa/generator/UuidV7Generator.md)                                                   | Native `uuid` columns: time-sortable UUIDv7                                              |
| [UuidV7GeneratorImpl](docs/guru/nicks/commons/jpa/generator/UuidV7GeneratorImpl.md)                                           | Generator engine behind the annotation                                                   |

#### `jpa.impl`

| Class                                                                                                                  | Purpose                                                                                                  |
|------------------------------------------------------------------------------------------------------------------------|----------------------------------------------------------------------------------------------------------|
| [EnhancedJpaRepositoryFragmentImpl](docs/guru/nicks/commons/jpa/impl/EnhancedJpaRepositoryFragmentImpl.md)             | Fragment behind `EnhancedJpaRepository`: entity graphs, find-or-throw, ordered reads, batched save+flush |
| [EnhancedJpaSearchRepositoryFragmentImpl](docs/guru/nicks/commons/jpa/impl/EnhancedJpaSearchRepositoryFragmentImpl.md) | Search fragment: ngram FTS pipeline, JSON predicates, batch reindexing                                   |

#### `jpa.interceptor`

| Class                                                                                     | Purpose                                                                            |
|-------------------------------------------------------------------------------------------|------------------------------------------------------------------------------------|
| [AuditDatesInterceptor](docs/guru/nicks/commons/jpa/interceptor/AuditDatesInterceptor.md) | Hibernate interceptor restoring audit-date fill-in lost in Hibernate 7.2 `merge()` |

#### `jpa.mapper`

| Class                                                                                                                                      | Purpose                                                                             |
|--------------------------------------------------------------------------------------------------------------------------------------------|-------------------------------------------------------------------------------------|
| [AuditDetailsMapper](docs/guru/nicks/commons/jpa/mapper/AuditDetailsMapper.md)                                                             | MapStruct: `AuditableEntity<?>` to `AuditDetailsDto`                                |
| [DataIntegrityViolationExceptionConverter](docs/guru/nicks/commons/jpa/mapper/DataIntegrityViolationExceptionConverter.md)                 | Duplicate key to `AlreadyExistsException`, other violations to `ConflictException`  |
| [IgnoreJpaAuditFields](docs/guru/nicks/commons/jpa/mapper/IgnoreJpaAuditFields.md)                                                         | MapStruct meta-annotation ignoring the 4 audit fields                               |
| [IgnoreJpaFullTextSearchFields](docs/guru/nicks/commons/jpa/mapper/IgnoreJpaFullTextSearchFields.md)                                       | MapStruct meta-annotation ignoring FTS ngram fields + checksum                      |
| [JtsGeoMapper](docs/guru/nicks/commons/jpa/mapper/JtsGeoMapper.md)                                                                         | JTS `Point` to `GeoPointDto` with WGS84 `GeometryFactory` (lat/lon swap documented) |
| [ObjectOptimisticLockingFailureExceptionConverter](docs/guru/nicks/commons/jpa/mapper/ObjectOptimisticLockingFailureExceptionConverter.md) | Spring optimistic-lock failure to `ConflictException`                               |
| [OptimisticLockExceptionConverter](docs/guru/nicks/commons/jpa/mapper/OptimisticLockExceptionConverter.md)                                 | Jakarta optimistic-lock exception to `ConflictException`                            |

#### `jpa.repository`

| Class                                                                                                                  | Purpose                                                                               |
|------------------------------------------------------------------------------------------------------------------------|---------------------------------------------------------------------------------------|
| [EnhancedJpaRepository](docs/guru/nicks/commons/jpa/repository/EnhancedJpaRepository.md)                               | Base repository: `getById`, order-preserving reads, entity graphs, batched save+flush |
| [EnhancedJpaRepositoryFactory](docs/guru/nicks/commons/jpa/repository/EnhancedJpaRepositoryFactory.md)                 | Repository factory routing fragments to the right interfaces                          |
| [EnhancedJpaRepositoryFactoryBean](docs/guru/nicks/commons/jpa/repository/EnhancedJpaRepositoryFactoryBean.md)         | `@EnableJpaRepositories` wiring for the enhanced repositories                         |
| [EnhancedJpaRepositoryFragment](docs/guru/nicks/commons/jpa/repository/EnhancedJpaRepositoryFragment.md)               | Fragment contract incl. `andIfNotNull`/`andIfNotBlank` composition helpers            |
| [EnhancedJpaSearchRepository](docs/guru/nicks/commons/jpa/repository/EnhancedJpaSearchRepository.md)                   | Full-text search + filter repository with rank-ordered results                        |
| [EnhancedJpaSearchRepositoryFragment](docs/guru/nicks/commons/jpa/repository/EnhancedJpaSearchRepositoryFragment.md)   | Search fragment contract (`_searchRank`, required default methods)                    |
| [UserOwnedEnhancedJpaSearchRepository](docs/guru/nicks/commons/jpa/repository/UserOwnedEnhancedJpaSearchRepository.md) | Ownership-scoped reads and idempotent deletes (`findByIdAndUserId`, ...)              |

#### `jpa.service`

| Class                                                                   | Purpose                                                                                  |
|-------------------------------------------------------------------------|------------------------------------------------------------------------------------------|
| [JpaCrudService](docs/guru/nicks/commons/jpa/service/JpaCrudService.md) | Functional service bridge over `EnhancedJpaRepository` (`getByIdAndThen`, `saveAndThen`) |

#### `jpa.utils`

| Class                                                                                           | Purpose                                                                      |
|-------------------------------------------------------------------------------------------------|------------------------------------------------------------------------------|
| [DataIntegrityViolationUtils](docs/guru/nicks/commons/jpa/utils/DataIntegrityViolationUtils.md) | Match constraint fragments in `DataIntegrityViolationException` cause chains |
| [JpaConfigUtils](docs/guru/nicks/commons/jpa/utils/JpaConfigUtils.md)                           | HikariCP datasource from an arbitrary properties prefix                      |

## AI Tip

Grab a 10% discount on **GLM Coding Plan**.

🚀 Full support for 10+ top coding tools such as Claude Code, Cursor, Cline, Kilo Code, Roo Code.
**[Subscribe now](https://z.ai/subscribe?ic=FQFBJRY7RM)** and take advantage of the limited-time offer.

![score](assets/glm47-score.png)

## Disclaimer

THIS CODE IS PROVIDED "AS IS" WITHOUT WARRANTY OF ANY KIND, EITHER EXPRESSED OR IMPLIED, INCLUDING BUT NOT LIMITED
TO THE IMPLIED WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE. USE AT YOUR OWN RISK.

Copyright © 2025-2026 [nicks.guru](https://nicks.guru). All rights reserved.
