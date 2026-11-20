# Notes

## 1.1 Baseline test failures

`./mvnw test` on `epic-optimized` before this change: 367 tests run, 28 failures, 2 errors.

Failures:
- `OpenMapTilesTest`: `testBoundary`, `testContainsCountryName`, `testContainsOceanPolyons`, `testLandcover`, `testPoi`, `testTransportation`, and 16 of the `testVerifyChecks` dynamic checks ("found 0")
- `LandcoverTest`: `testMergeForestsBuNumPointsZ9to13`, `testMergeNonForestsBelowZ8`
- `TransportationTest`: `testMergesDisconnectedRoadFeaturesUnlessOneway`, `testMergesDisconnectedRoadFeaturesUnlessOnewayLong`, `testPiers`
- `WaterwayTest`: `testOsmWaterwayRelation`

Errors:
- `BuildingTest.testMergePolygonsZ13`: `UnsupportedOperationException` from `StyleAttributeFilter.filterAttributes` calling `clear()` on an immutable tag map
- `WaterwayTest.testWaterwayImportantRiverPostProcess`: `UnsupportedOperationException`, same cause

All of these come from the attribute filter and the branch's zoom changes, not from this change. `OpenMapTilesTest.testContainsBuildings` passes.

## 1.2 Southwestern BC baseline (current filter)

```
java -jar target/planetiler-openmaptiles-3.15.1-SNAPSHOT-with-deps.jar --force --download --building-merge-z13=false --area=british-columbia --bounds=-124.5,48.9,-121.5,50.3 --maxzoom=14
```

The log's filter summary shows `building` losing `render_height, colour, render_min_height, hide_3d`.

z14 (`SELECT count(*), sum(length(tile_data)), max(length(tile_data)) FROM tiles WHERE zoom_level=14`):

| tiles | sum bytes | max bytes |
|---|---|---|
| 13,500 | 48,998,811 | 171,142 |

All zooms: 18,258 tiles, 77,133,107 bytes.

## 2.5 Full test suite after the change

369 tests run (2 new), 28 failures, 1 error. The failures are the same as in 1.1. `BuildingTest.testMergePolygonsZ13` now passes: with a non-empty allow-list the filter no longer calls `clear()` on the test's immutable tag map. The remaining error is `WaterwayTest.testWaterwayImportantRiverPostProcess` from 1.1.

## 3.1 Southwestern BC with the change

Same command as 1.2, jar rebuilt with the new filter. The log's filter summary now shows `Layer 'building': Filtered 1 attributes: colour`.

| z14 | tiles | sum bytes | max bytes |
|---|---|---|---|
| before (1.2) | 13,500 | 48,998,811 | 171,142 |
| after | 13,500 | 49,091,141 | 172,290 |
| change | 0 | +92,330 (+0.19%) | +1,148 (+0.67%) |

Well under the 10% limit, so D2 (exact heights) stands. Tiles below z14 are byte-identical between the two builds (0 of 4,758 differ).

## 3.2 Decoded tiles

A scan of every z14 tile in both builds found the same 7,267 building features:

- after: 7,242 with `render_height, render_min_height`, 25 with `hide_3d, render_height, render_min_height`, none with other keys
- before: all 7,267 with no attributes

Single tiles:

- 14/2588/5606: 304 building features, 34,777 bytes, keys `render_height, render_min_height`
- 14/2591/5610: 13 building features, 67,126 bytes, keys `render_height, render_min_height`
- 14/2586/5603: 29 building features, keys `hide_3d, render_height, render_min_height`

## 3.3 Tileset header

`pmtiles show data/swbc.pmtiles`: bounds -124.5,48.9 to -121.5,50.3, min zoom 0, max zoom 14, 18,258 addressed tiles.

## Client style trial

A `fill-extrusion` building layer looked worse than the flat fill with the map untilted, so the style change was dropped from this change. See design D5.
