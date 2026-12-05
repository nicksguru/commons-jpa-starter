# CommonsJpaAutoConfiguration

`guru.nicks.commons.jpa.config.CommonsJpaAutoConfiguration` — module `commons-jpa-starter`.

Spring Boot auto-configuration that wires up the module's JPA infrastructure: a shared `EntityManager`, the audit-dates Hibernate interceptor, geometry factories, the PostGIS WKB dialect, exception converters, MapStruct mappers, and `JpaInference`. It is registered via `META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports`, so adding the starter dependency is enough — no `@Import` needed.

## Overview

- Annotated `@EnableTransactionManagement` + `@EnableJpaAuditing`; enables `MyJpaProperties` (`spring.datasource.my.*`) via `@EnableConfigurationProperties`.
- Deliberately does **not** create transaction managers or transaction templates: projects combining JPA transactions with Mongo ones need to pick the primary bean themselves (some projects may not need them at all).
- Every bean is annotated `@ConditionalOnMissingBean`, so a single application bean of the same type (or name, for `auditDatesCustomizer`) overrides the default.
- Geo support: two `GeometryFactory` beans (spherical WGS84 and planar) plus a `Wkb.Dialect` for `@JdbcType` geography/geometry columns.
- Exception converters translate `jakarta.persistence.OptimisticLockException`, Spring's `ObjectOptimisticLockingFailureException`, and `DataIntegrityViolationException` (the `mapper` package).
- Restores the shared-`EntityManager` bean that Spring Data JPA 4 removed (constructor injection of a raw `EntityManager` stopped working without it).

## Quick Start

Use the repositories in your application: inherit them from `EnhancedJpaRepository` / `EnhancedJpaSearchRepository` and point `@EnableJpaRepositories` at the module's factory bean:

```java
import guru.nicks.commons.jpa.repository.EnhancedJpaRepositoryFactoryBean;

import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

@SpringBootApplication
@EnableJpaRepositories(
        basePackages = "com.yourcompany",
        repositoryFactoryBeanClass = EnhancedJpaRepositoryFactoryBean.class
)
public class Application {
}
```

Configure the connection coordinates (see [MyJpaProperties](../domain/MyJpaProperties.md)):

```properties
spring.datasource.my.host=localhost
spring.datasource.my.port=5432
spring.datasource.my.database=mydb
```

## Examples

### Injecting the geo geometry factory

The spherical factory uses WGS84 (longitude = `x`, latitude = `y`) — the only CRS Postgres accepts for `geography` columns. Injection requires `@Autowired` next to the qualifier because Lombok does not copy custom annotations to auto-generated constructors (see [GeometryFactoryQualifier](../GeometryFactoryQualifier.md)):

```java
import guru.nicks.commons.jpa.GeometryFactoryQualifier;
import guru.nicks.commons.jpa.domain.GeometryFactoryType;

import org.locationtech.jts.geom.GeometryFactory;
import org.springframework.beans.factory.annotation.Autowired;

public class GeoService {

    private final GeometryFactory geoGeometryFactory;

    @Autowired
    public GeoService(
            @GeometryFactoryQualifier(GeometryFactoryType.GEO) GeometryFactory geoGeometryFactory) {
        this.geoGeometryFactory = geoGeometryFactory;
    }
}
```

### Overriding a bean

Any bean can be replaced by declaring your own of the same type; the conditional backing off is automatic. The interceptor customizer is matched by bean *name*:

```java
import org.hibernate.cfg.SessionEventSettings;
import org.springframework.boot.hibernate.autoconfigure.HibernatePropertiesCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class MyJpaConfig {

    @Bean // overrides 'auditDatesCustomizer' from the auto-configuration
    public HibernatePropertiesCustomizer auditDatesCustomizer() {
        return hibernateProperties ->
                hibernateProperties.put(SessionEventSettings.INTERCEPTOR, myInterceptor());
    }
}
```

### Constructor injection of `EntityManager`

Spring Data JPA 4 deleted the bean that used to back `@PersistenceContext`-style constructor injection, so the starter exposes `entityManager` again — a thread-safe shared proxy that delegates each call to the transactional `EntityManager` of the current thread:

```java
import jakarta.persistence.EntityManager;

import org.springframework.stereotype.Component;

@Component
public class MyDao {

    private final EntityManager entityManager;

    public MyDao(EntityManager entityManager) { // resolves to the shared proxy
        this.entityManager = entityManager;
    }
}
```

## Notes

- **Primary `DataSource` only:** the `auditDatesCustomizer` applies to the primary `DataSource`. Multi-tenant `EntityManagerFactory`s built by `guru.nicks.commons` do not get the interceptor automatically.
- **No transaction infrastructure:** `PlatformTransactionManager` / transaction templates are intentionally absent (see Overview); add your own beans as the project requires.
- **`wkbDialect`:** needed for `@JdbcType` with `PGGeographyJdbcType` / `PGGeometryJdbcType` (i.e. geography/geometry `Point` columns); the default is `Wkb.Dialect.POSTGIS_EWKB_2`.
- **Mappers:** `auditDetailsMapper` and `jtsGeoMapper` are obtained through `Mappers.getMapper(...)` (MapStruct runtime factory), not as compiled Spring beans.

## See Also

- [MyJpaProperties](../domain/MyJpaProperties.md) — the `spring.datasource.my.*` properties this configuration enables
- [GeometryFactoryQualifier](../GeometryFactoryQualifier.md), [GeometryFactoryType](../domain/GeometryFactoryType.md) — qualifier-driven injection of the geometry factories
- [JpaInference](../JpaInference.md) — bean created here; table/column name inference and flush-mode control
- [AuditDetails](../domain/AuditDetails.md) — the embeddable filled by the audit interceptor; [AuditDetailsMapper](../mapper/AuditDetailsMapper.md) bean
- `AuditDatesInterceptor` (package `interceptor`) — registered by `auditDatesCustomizer`
- [EnhancedJpaRepository](../repository/EnhancedJpaRepository.md), [EnhancedJpaSearchRepository](../repository/EnhancedJpaSearchRepository.md) — repositories the starter is designed for
- [Module README](../../../../../../README.md)
