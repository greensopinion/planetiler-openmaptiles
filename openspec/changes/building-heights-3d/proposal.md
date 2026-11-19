## Why

Map clients can't draw 3D buildings from these tiles because the `building` layer has no attributes. `Building.java` computes `render_height`, `render_min_height`, `hide_3d` and `colour` at z14, but `StyleAttributeFilter` removes every `building` attribute (`Set.of()`), because no style used them when the filter was written.

## What Changes

- Keep `render_height`, `render_min_height` and `hide_3d` on `building` features in z14 tiles by allowing them in `StyleAttributeFilter`.
- Keep removing `colour`, because no style uses it.
- Keep layer names, geometry and zoom ranges the same. The change only adds attributes, so existing styles that ignore them render the same.

Non-goals:
- Map style changes that use the new attributes. They belong to the client, see design D5.
- Buildings below z14. `Building.java` sets minzoom 14 and `run.sh` passes `--building-merge-z13=false`.
- Regenerating and deploying the planet tiles. That happens on the next planet build.

## Capabilities

### New Capabilities
- `building-3d-attributes`: which height attributes the `building` layer keeps in z14 tiles, so clients can extrude buildings.

### Modified Capabilities
<!-- None: openspec/specs/ has no existing capabilities. -->

## Impact

- **Code:** `src/main/java/org/openmaptiles/util/StyleAttributeFilter.java` (the `building` entry), `ATTRIBUTE_FILTERING.md`, plus tests for the filter on the `building` layer.
- **Tiles:** only z14 tiles change, on the next build. Building features are merged by tag values before the filter runs, so z14 tiles already hold one feature per distinct height. Keeping the tags adds their encoded values and no new features. The design measures the size change.
- **Existing clients:** styles that don't read the new attributes draw buildings as before. They decode slightly larger z14 tiles.
