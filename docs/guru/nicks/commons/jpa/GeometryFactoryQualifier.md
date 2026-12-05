# GeometryFactoryQualifier

`guru.nicks.commons.jpa.GeometryFactoryQualifier` — module `commons-jpa-starter`.

Custom Spring `@Qualifier` annotation for injecting `org.locationtech.jts.geom.GeometryFactory` beans by [GeometryFactoryType](domain/GeometryFactoryType.md) (`GEO` / `PLANAR`) instead of by bean names, which are not well readable and may vary.

## Overview

- Meta-annotated with `@Qualifier`; attribute `value()` returns a `GeometryFactoryType`.
- Targets: `FIELD`, `PARAMETER` (injection points), plus `TYPE` and `METHOD` (for `@Component` and `@Bean` declarations).
- The matching beans are registered by [CommonsJpaAutoConfiguration](config/CommonsJpaAutoConfiguration.md): `geoGeometryFactory` (WGS84, spherical) and `planarGeometryFactory`.
- Injection requires the `@Autowired` annotation next to it: Lombok doesn't copy custom annotations to auto-generated constructors.

## Quick Start

```java
import guru.nicks.commons.jpa.GeometryFactoryQualifier;
import guru.nicks.commons.jpa.domain.GeometryFactoryType;

import org.locationtech.jts.geom.GeometryFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class GeoService {

    private final GeometryFactory geoGeometryFactory;

    @Autowired
    public GeoService(
            @GeometryFactoryQualifier(GeometryFactoryType.GEO) GeometryFactory geoGeometryFactory) {
        this.geoGeometryFactory = geoGeometryFactory;
    }
}
```

## Examples

### Field injection

```java
import guru.nicks.commons.jpa.GeometryFactoryQualifier;
import guru.nicks.commons.jpa.domain.GeometryFactoryType;

import org.locationtech.jts.geom.GeometryFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class MapService {

    @Autowired
    @GeometryFactoryQualifier(GeometryFactoryType.PLANAR)
    private GeometryFactory planarGeometryFactory;
}
```

### Tagging your own `@Bean` / `@Component`

The annotation is also valid on types and factory methods, so you can publish additional (or overriding) factories under the same qualifier:

```java
import guru.nicks.commons.jpa.GeometryFactoryQualifier;
import guru.nicks.commons.jpa.domain.GeometryFactoryType;

import org.locationtech.jts.geom.GeometryFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class GeoConfig {

    @GeometryFactoryQualifier(GeometryFactoryType.PLANAR)
    @Bean
    public GeometryFactory planarGeometryFactory() {
        return new GeometryFactory();
    }
}
```

## Notes

- **`@Autowired` is not optional:** qualifier annotations are not propagated to Lombok-generated constructors; without `@Autowired` Spring has no injection point to match the qualifier against.
- **GEO factory CRS:** the `GEO` bean uses WGS84 (longitude = `x`, latitude = `y`) — the only CRS Postgres accepts for lat/lon `geography` columns; other CRS values fail with *"Only lon/lat coordinate systems are supported in geography."*

## See Also

- [GeometryFactoryType](domain/GeometryFactoryType.md) — the enum used as the qualifier value
- [CommonsJpaAutoConfiguration](config/CommonsJpaAutoConfiguration.md) — registers the qualified `GeometryFactory` beans
- [JtsGeoMapper](mapper/JtsGeoMapper.md) — JTS geometry conversions
- [Module README](../../../../../README.md)
