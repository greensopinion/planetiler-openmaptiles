## Context

See proposal.md (Why) for the motivation. Constraints that shape the approach:

- Tile generation for `building` happens in this order:
  1. `Building.process` sets `render_height`, `render_min_height`, `colour` and `hide_3d` (all with minzoom 14) on features with minzoom 14.
  2. `Building.postProcess` runs `FeatureMerge.mergeMultiPolygon` at z14, which merges features that have identical tags.
  3. `UniversalAttributeFilter` (a proxy around `postProcess`, registered in `OpenMapTilesProfile`) calls `StyleAttributeFilter.filterAttributes`. For `building` the allow-list is `Set.of()`, so every tag is cleared.
- Because of this order, merging already groups buildings by their full tag set. z14 tiles hold one feature per distinct combination of height, min height, colour and hide_3d, and then all tags are stripped.
- `run.sh` builds the planet with `--building-merge-z13=false --maxzoom=14`. Clients overzoom z14 tiles.

## Goals / Non-Goals

**Goals:**
- Keep the three height attributes in tiles while touching only the filter allow-list.
- Measure the z14 size change on a city-sized extract.
- Keep existing clients working unchanged.

**Non-Goals:**
- Changing how heights are computed in `Building.java`.
- Changing building merging or the building minzoom.
- Building detail below z14.
- Client style changes.

## Decisions

### D1: Allow the attributes in `StyleAttributeFilter`
Change the `building` entry from `Set.of()` to `Set.of("render_height", "render_min_height", "hide_3d")`.

- *Alternative: remove `building` from the filter map so nothing is filtered.* That would also keep `colour`, and it would silently pass through any attribute added upstream later. The allow-list is the existing convention for every layer.
- *Alternative: skip the proxy for `building`.* That splits the filtering logic across two places for no benefit.

### D2: Keep exact heights (whole meters), no rounding
Merging happens before the filter, so the number of building features per tile doesn't change: they are already split by height. Keeping the tags adds each feature's tag indices plus a small key/value table per tile. Rounding heights would reduce feature count compared with today only if we also changed the merge order, which is out of scope. If the measurement in D4 shows an unexpected increase, revisit this decision.

### D3: Drop `colour`
No style reads it. Its cost would also be small, because merging already splits on it, but keeping only what the style uses is the rule `StyleAttributeFilter` follows. It can be added later with a one-line change.

### D4: Measure on southwestern BC
Build southwestern BC twice, once with the current filter and once with the change. Use the `run.sh` arguments, but with `--area=british-columbia --bounds=-124.5,48.9,-121.5,50.3` in place of `--area=planet`. `--area` picks the Geofabrik download and `--bounds` limits tile generation to Vancouver, the Fraser Valley and Whistler. Both builds write to the default `data/output.mbtiles`, so record the first build's numbers before running the second.

Compare the total and maximum z14 tile bytes with `sqlite3`: `SELECT sum(length(tile_data)), max(length(tile_data)) FROM tiles WHERE zoom_level=14`. Expected result: a few percent at most. Proceed if the increase is under about 10%.

### D5: Client styles
A client draws 3D buildings with a `fill-extrusion` layer that reads `render_height` and `render_min_height` (with a `coalesce` fallback to 0 for tiles without them) and filters out `hide_3d`.

A trial showed that `fill-extrusion` looks worse than a flat `fill` when the map isn't tilted, so a client should keep the flat fill at zero pitch and switch to the extrusion layer only when tilted. MapLibre GL JS has a `["pitch"]` expression, but MapLibre Native doesn't support it and drops layers that use it, so the switch has to be done by the client at runtime rather than in the style.

## Risks / Trade-offs

- [Larger z14 tiles than expected] → measure first (D4). The fallback is to round heights (D2).
- [Mixed old and new tiles in caches] → old tiles have no heights. Clients that use the `coalesce` fallback draw those buildings flat until caches expire.

## Migration Plan

1. Change the filter and its tests, then run the D4 measurement.
2. On the next planet build with `run.sh`, check that the log's "Attribute Filtering Summary" lists only `colour` for `building`, then deploy the tiles as usual.

Rollback: deploy the previous tileset.
