# MyJpaProperties

`guru.nicks.commons.jpa.domain.MyJpaProperties` — module `commons-jpa-starter`.

Immutable `@ConfigurationProperties` holder (prefix `spring.datasource.my`) for the raw connection coordinates: host, port, database name, and optional driver options. Spring itself is not aware of these properties — the idea is to build a connection URL out of them via placeholders in your own datasource configuration.

## Overview

- Properties (all validated with Jakarta Validation at binding time):
  - `spring.datasource.my.host` — `@NotBlank`
  - `spring.datasource.my.port` — `@NotNull`, `@Min(1)`
  - `spring.datasource.my.database` — `@NotBlank`
  - `spring.datasource.my.options` — optional JDBC options string
- Bound by `@EnableConfigurationProperties(MyJpaProperties.class)` in [CommonsJpaAutoConfiguration](../config/CommonsJpaAutoConfiguration.md).
- `@Value` + `@NonFinal` (CGLIB creates a subclass to bind values; nested classes don't need this) + `@Builder(toBuilder = true)` for immutability with copy support.

## Quick Start

```properties
spring.datasource.my.host=localhost
spring.datasource.my.port=5432
spring.datasource.my.database=mydb
spring.datasource.my.options=?currentSchema=public
```

Reference them from your datasource URL with standard Spring placeholders:

```properties
spring.datasource.url=jdbc:postgresql://${spring.datasource.my.host}:${spring.datasource.my.port}/${spring.datasource.my.database}
```

## Examples

### Injecting the bound properties

```java
import guru.nicks.commons.jpa.domain.MyJpaProperties;

import org.springframework.stereotype.Component;

@Component
public class ConnectionInfo {

    private final MyJpaProperties properties;

    public ConnectionInfo(MyJpaProperties properties) {
        this.properties = properties;
    }

    public String describe() {
        return properties.getHost() + ":" + properties.getPort()
                + "/" + properties.getDatabase();
    }
}
```

### Copy-on-write with the builder

```java
import guru.nicks.commons.jpa.domain.MyJpaProperties;

MyJpaProperties testProps = properties.toBuilder()
        .database("mydb-test")
        .build();
```

## Notes

- **Prefix is `spring.datasource.my`,** not a custom `my-jpa.*` namespace — the properties live under the standard datasource prefix on purpose, so they sit next to the URL they feed.
- **Validation is strict:** a missing host, port, or database fails application startup with a validation error rather than producing a broken URL later.
- **Not used by the starter itself:** the class only centralizes the values; the starter does not create a `DataSource` from them.
- **Immutability quirk:** the class is `@Value` (final fields, no setters) but `@NonFinal` — required because CGLIB subclasses it during property binding.

## See Also

- [CommonsJpaAutoConfiguration](../config/CommonsJpaAutoConfiguration.md) — enables this properties class
- [JpaConstants](JpaConstants.md) — related JPA constants
- [Module README](../../../../../../README.md)
