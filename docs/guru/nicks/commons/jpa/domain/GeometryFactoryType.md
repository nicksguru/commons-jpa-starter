# GeometryFactoryType

`guru.nicks.commons.jpa.domain.GeometryFactoryType` — module `commons-jpa-starter`.

Enum distinguishing the two `GeometryFactory` beans the starter registers: `GEO` (spherical, WGS84) and `PLANAR` (default). Used exclusively as the value of [GeometryFactoryQualifier](../GeometryFactoryQualifier.md) when injecting a factory — never instantiate the enum yourself.

## Overview

- `GEO` — factory for spherical geometry with the WGS84 CRS (longitude = `x`, latitude = `y`). This is the only CRS Postgres allows for lat/lon `geography` columns; anything else fails with *"ERROR: Only lon/lat coordinate systems are supported in geography."*
- `PLANAR` — plain `new GeometryFactory()`, for planar (Cartesian) calculations.
- Both beans are created by [CommonsJpaAutoConfiguration](../config/CommonsJpaAutoConfiguration.md) and tagged with this qualifier.

## Quick Start

```java
import guru.nicks.commons.jpa.GeometryFactoryQualifier;
import guru.nicks.commons.jpa.domain.GeometryFactoryType;

import org.locationtech.jts.geom.GeometryFactory;
import org.springframework.beans.factory.annotation.Autowired;

public class DistanceService {

    private final GeometryFactory geoGeometryFactory;

    @Autowired
    public DistanceService(
            @GeometryFactoryQualifier(GeometryFactoryType.GEO) GeometryFactory geoGeometryFactory) {
        this.geoGeometryFactory = geoGeometryFactory;
    }
}
```

## Examples

### Injecting both factories

When a service needs both, qualify each parameter separately:

```java
import guru.nicks.commons.jpa.GeometryFactoryQualifier;
import guru.nicks.commons.jpa.domain.GeometryFactoryType;

import org.locationtech.jts.geom.GeometryFactory;
import org.springframework.beans.factory.annotation.Autowired;

public class MapService {

    private final GeometryFactory geoFactory;
    private final GeometryFactory planarFactory;

    @Autowired
    public MapService(
            @GeometryFactoryQualifier(GeometryFactoryType.GEO) GeometryFactory geoFactory,
            @GeometryFactoryQualifier(GeometryFactoryType.PLANAR) GeometryFactory planarFactory) {
        this.geoFactory = geoFactory;
        this.planarFactory = planarFactory;
    }
}
```

## Notes

- **Why not bean names:** the qualifier exists because bean names are not well readable and may vary — prefer `@GeometryFactoryQualifier(...)` over `@Qualifier("geoGeometryFactory")`.
- **`@Autowired` is required:** custom qualifier annotations are not copied by Lombok to auto-generated constructors, so field/constructor injection must carry `@Autowired` explicitly.
- The qualifier can also be placed on a `@Component` type or a `@Bean` method (annotation targets: `FIELD`, `PARAMETER`, `TYPE`, `METHOD`).

## See Also

- [GeometryFactoryQualifier](../GeometryFactoryQualifier.md) — the injection annotation using this enum
- [CommonsJpaAutoConfiguration](../config/CommonsJpaAutoConfiguration.md) — registers the `geoGeometryFactory` / `planarGeometryFactory` beans
- [JtsGeoMapper](../mapper/JtsGeoMapper.md) — JTS geometry conversions
- [Module README](../../../../../../README.md)
