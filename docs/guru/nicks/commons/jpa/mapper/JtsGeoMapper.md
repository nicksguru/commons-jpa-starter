# JtsGeoMapper

`guru.nicks.commons.jpa.mapper.JtsGeoMapper` — module `commons-jpa-starter`.

MapStruct mapper (a class, not an interface) between `org.locationtech.jts.geom.Point` — the type Hibernate Spatial maps to Postgres `geography`/`geometry` columns — and `GeoPointDto` (`guru.nicks.commons.rest.dto.GeoPointDto`, a `lat`/`lon` record). Use it whenever a JTS `Point` stored on an entity must cross the REST boundary and back.

## Overview

- `GeoPointDto toGeoDto(Point source)` — latitude first (`source.getY()`), longitude second (`source.getX()`); `null`-safe.
- `Point fromGeoDto(GeoPointDto dto)` — builds the point as `new Coordinate(dto.lon(), dto.lat())` through an injected `GeometryFactory`; `null`-safe.
- The `GeometryFactory` is field-injected with `@GeometryFactoryQualifier(GeometryFactoryType.GEO)` + `@Autowired`: the auto-configured GEO factory pins the WGS84 CRS — the only coordinate system Postgres geography columns accept.
- Built on the shared `guru.nicks.commons.mapper.DefaultMapStructConfig` (Spring component model); auto-configured as a bean by `CommonsJpaAutoConfiguration` (via `Mappers.getMapper(JtsGeoMapper.class)`), backed off by your own `JtsGeoMapper` bean.

## Quick Start

```java
import guru.nicks.commons.jpa.mapper.JtsGeoMapper;
import guru.nicks.commons.rest.dto.GeoPointDto;

@RequiredArgsConstructor
@Service
public class ShopDtoAssembler {

    private final JtsGeoMapper jtsGeoMapper;

    public ShopDto toDto(ShopEntity shop) {
        GeoPointDto location = jtsGeoMapper.toGeoDto(shop.getLocation()); // Point -> lat/lon
    }
}
```

Or, injected as a bean, convert in the other direction:

```java
GeoPointDto dto = new GeoPointDto(52.520007, 13.404954); // (lat, lon)
Point point = jtsGeoMapper.fromGeoDto(dto);               // -> JTS Point(lon, lat) in WGS84
```

## Examples

### Round trip

```java
import guru.nicks.commons.jpa.mapper.JtsGeoMapper;
import guru.nicks.commons.rest.dto.GeoPointDto;
import org.locationtech.jts.geom.Point;

public class Example {
    private final JtsGeoMapper jtsGeoMapper;

    public Point roundTrip(Point original) {
        GeoPointDto dto = jtsGeoMapper.toGeoDto(original);
        return jtsGeoMapper.fromGeoDto(dto);
    }
}
```

Axis order is the classic pitfall: JTS `Point` is `(x = lon, y = lat)`, while `GeoPointDto` is `(lat, lon)` — the mapper does the swap, so callers keep passing their own values in DTO order (`lat` first).

### Wiring the geometry factory

The mapper's field mirrors how you should inject factories elsewhere (Lombok doesn't copy custom annotations onto generated constructors, hence the explicit `@Autowired`):

```java
@GeometryFactoryQualifier(GeometryFactoryType.GEO)
@Autowired
private GeometryFactory geoFactory;
```

## Notes

- **WGS84 only:** the auto-configured GEO factory uses `CoordinateReferenceSystems.WGS84`; other CRS attempts on Postgres geography columns fail with `ERROR: Only lon/lat coordinate systems are supported in geography.`
- **Null handling:** both methods return `null` for a `null` argument instead of throwing.
- Because the mapper is a generated Spring-managed class with an injected field, create it through the auto-configured bean (or `Mappers.getMapper(...)` + bean post-processing) rather than with `new`.

## See Also

- [GeometryFactoryQualifier](../GeometryFactoryQualifier.md) — the injection qualifier used for the factory
- [GeometryFactoryType](../domain/GeometryFactoryType.md) — `GEO` vs `PLANAR` factory kinds
- [CommonsJpaAutoConfiguration](../config/CommonsJpaAutoConfiguration.md) — registers this mapper and both geometry factories
- [AuditDetailsMapper](AuditDetailsMapper.md) — the other MapStruct mapper of this package
- [Module README](../../../../../../README.md)
- Cucumber tests: [JtsGeoMapper.feature](../../../../../../src/test/resources/cucumber/JtsGeoMapper.feature)
