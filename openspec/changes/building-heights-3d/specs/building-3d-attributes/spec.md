## Purpose

Defines the height attributes the `building` layer carries in z14 tiles, so map clients can draw buildings as 3D extrusions while tiles stay small.

## ADDED Requirements

### Requirement: Building features carry render heights
Every `building` feature in a z14 tile SHALL carry `render_height` and `render_min_height` as whole numbers of meters. They SHALL be derived from the OSM `height` / `building:height` and `min_height` / `building:min_height` tags. When a height tag is missing, they SHALL fall back to levels times 3.66 m. With no height or level tags at all, the defaults SHALL be 5 m and 0 m.

#### Scenario: Building with no height tags
- **WHEN** an OSM way tagged `building=yes` has no height or level tags
- **THEN** its z14 feature has `render_height` = 5 and `render_min_height` = 0

#### Scenario: Building with explicit heights
- **WHEN** an OSM way is tagged `building=yes`, `building:height=12`, `building:min_height=3`
- **THEN** its z14 feature has `render_height` = 12 and `render_min_height` = 3

#### Scenario: Building with levels only
- **WHEN** an OSM way is tagged `building=yes`, `building:levels=12`, `building:min_level=3`
- **THEN** its z14 feature has `render_height` = 44 and `render_min_height` = 10

#### Scenario: Attributes survive tile post-processing
- **WHEN** z14 building features are merged and the attribute filtering runs during tile generation
- **THEN** every `building` feature in the written tile still has `render_height` and `render_min_height`

### Requirement: Building outlines are marked so they are not extruded
A `building` feature SHALL carry `hide_3d` = true when it is the `outline` member of an OSM `type=building` relation, or when OSM `building:part` polygons cover more than half of its area. Other building features SHALL NOT carry `hide_3d`.

#### Scenario: Outline of a multi-part building
- **WHEN** a building polygon is the `outline` member of a `type=building` relation
- **THEN** its z14 feature has `hide_3d` = true

#### Scenario: Outline mostly covered by parts
- **WHEN** a building polygon is not the outline of a `type=building` relation, and `building:part` polygons cover 80% of its area
- **THEN** its z14 feature has `hide_3d` = true

#### Scenario: Ordinary building
- **WHEN** a building polygon is not the outline of a `type=building` relation, and `building:part` polygons cover at most half of its area
- **THEN** its z14 feature has no `hide_3d` attribute

### Requirement: Building features carry no unused attributes
`building` features SHALL carry no attributes other than `render_height`, `render_min_height` and `hide_3d`. In particular, `colour` SHALL be removed.

#### Scenario: Coloured building
- **WHEN** an OSM way is tagged `building=yes` and `building:colour=#ff0000`
- **THEN** its z14 feature has no `colour` attribute

### Requirement: Existing clients are unaffected
The change SHALL only add attributes to `building` features. The tile URL, layer names, building geometry and building zoom range (z14 only) SHALL stay the same, and other layers SHALL keep the same attributes.

#### Scenario: Other layers unchanged
- **WHEN** tiles are generated with this change
- **THEN** every layer other than `building` keeps the same set of attributes it had before

#### Scenario: Building zoom range unchanged
- **WHEN** tiles are generated with this change
- **THEN** `building` features appear only in z14 tiles
