# JpaConfigUtils

`guru.nicks.commons.jpa.utils.JpaConfigUtils` — module `commons-jpa-starter`.

Static utility for building HikariCP datasources from Spring `Environment` properties — the building block for multi-datasource setups where the starter (or your config class) needs to create a second pool from an arbitrary properties prefix. Not needed for the default `spring.datasource` pool, which Spring Boot wires itself.

## Overview

- `HikariDataSource createHikariDataSource(String prefix, Binder binder)` — reads `${prefix}.url`, `${prefix}.username`, `${prefix}.password`, `${prefix}.driver-class-name` plus HikariCP-specific `${prefix}.hikari.*` keys (`pool-name`, `minimum-idle`, `maximum-pool-size`, `connection-timeout`, `max-lifetime`, `idle-timeout`, `connection-test-query`) and returns a ready pool. Missing properties are simply skipped.
- Constants for the conventional prefixes: `PRIMARY_DATASOURCE_CONFIG_PREFIX` = `"spring.datasource"`, `SHARED_DATASOURCE_CONFIG_PREFIX` = `"spring.datasource.shared"`.
- `bindProperty(Binder, String name, Class<T>, Consumer<T>)` — public helper: bind a single property and apply it to a setter if present; reusable for custom config assembly.
- `@UtilityClass`: all members static; not instantiable.

## Quick Start

```java
import guru.nicks.commons.jpa.utils.JpaConfigUtils;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.core.env.Environment;

@Configuration
public class SharedDataSourceConfig {

    @Bean
    public HikariDataSource sharedDataSource(Environment environment) {
        return JpaConfigUtils.createHikariDataSource(
                JpaConfigUtils.SHARED_DATASOURCE_CONFIG_PREFIX, Binder.get(environment));
    }
}
```

With `application.yml`:

```yaml
spring:
  datasource:
    shared:
      url: jdbc:postgresql://db:5432/shared
      username: app
      password: secret
      hikari:
        pool-name: shared-pool
        maximum-pool-size: 5
```

## Examples

### Reusing the binder

```java
import guru.nicks.commons.jpa.utils.JpaConfigUtils;
import org.springframework.boot.context.properties.bind.Binder;

public class Example {
    public void use(Binder binder) {
        HikariDataSource primary = JpaConfigUtils.createHikariDataSource(
                JpaConfigUtils.PRIMARY_DATASOURCE_CONFIG_PREFIX, binder);
        HikariDataSource shared = JpaConfigUtils.createHikariDataSource(
                JpaConfigUtils.SHARED_DATASOURCE_CONFIG_PREFIX, binder);
    }
}
```

### Binding individual properties

```java
import guru.nicks.commons.jpa.utils.JpaConfigUtils;
import org.springframework.boot.context.properties.bind.Binder;

import java.time.Duration;

public class Example {
    public void use(Binder binder) {
        var timeout = new AtomicReference<Duration>();
        JpaConfigUtils.bindProperty(binder, "spring.datasource.hikari.connection-timeout",
                Long.class, millis -> timeout.set(Duration.ofMillis(millis)));
    }
}
```

## Notes

- **Only the listed keys are bound:** anything else under the prefix (e.g. custom `spring.datasource.shared.hikari.data-source-properties`) is ignored — extend the binding or set them on the returned `HikariDataSource` manually if needed.
- **Absent keys are skipped silently:** the resulting pool uses HikariCP defaults for unbound properties; there is no validation that `url`/`username` exist (HikariCP itself fails on first connection if misconfigured).
- **Binder creation:** use the static factories `Binder.get(Environment)` / `Binder.get(ConfigurableEnvironment)`; a `Binder` is stateless over the property sources it wraps.
- The returned `HikariDataSource` owns a real connection pool — close it (`close()` / `destroy` method on the bean) at shutdown.

## See Also

- [MyJpaProperties](../domain/MyJpaProperties.md) — the starter's own JPA properties (different prefix family)
- [CommonsJpaAutoConfiguration](../config/CommonsJpaAutoConfiguration.md) — module wiring overview
- [Module README](../../../../../../README.md)
