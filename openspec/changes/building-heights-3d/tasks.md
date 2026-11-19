## 1. Baseline

- [ ] 1.1 Run `./mvnw test` on the current branch and record which tests already fail, so later failures can be told apart from ones this change causes.
- [ ] 1.2 With the current code, build the southwestern BC area using the `run.sh` arguments, but with `--area=british-columbia --bounds=-124.5,48.9,-121.5,50.3` in place of `--area=planet`. Record `SELECT count(*), sum(length(tile_data)), max(length(tile_data)) FROM tiles WHERE zoom_level=14` from `sqlite3` before task 3.1 overwrites the file. Verify by saving the numbers in this change's notes.

## 2. Tile attributes

- [ ] 2.1 In `StyleAttributeFilter.java`, change the `building` entry to `Set.of("render_height", "render_min_height", "hide_3d")` and update its comment. Verify the project compiles with `./mvnw -q compile`.
- [ ] 2.2 Add unit tests that run `building` features through the wrapped post-processor (the same path `OpenMapTilesProfile` uses). Check that `render_height`, `render_min_height` and `hide_3d` survive and `colour` is removed. Verify the new tests pass with `./mvnw test -Dtest=UniversalAttributeFilterTest`.
- [ ] 2.3 Extend `OpenMapTilesTest.testContainsBuildings` (Monaco end-to-end build) to assert that z14 `building` features have `render_height` and `render_min_height` and no `colour`. Verify with `./mvnw test -Dtest=OpenMapTilesTest`.
- [ ] 2.4 Update the `building` entry in `ATTRIBUTE_FILTERING.md` to list the three attributes. Verify by reading the rendered doc.
- [ ] 2.5 Run `./mvnw test` and verify that no test fails beyond the baseline from 1.1.

## 3. Size measurement

- [ ] 3.1 Rebuild the southwestern BC area with the change, using the same arguments as 1.2, and compare the z14 numbers with 1.2. Verify that the size increase is under about 10%. If it isn't, stop and revisit design D2.
- [ ] 3.2 Convert the build with `pmtiles convert data/output.mbtiles data/swbc.pmtiles` and decode z14 tiles in downtown Vancouver (for example 14/2591/5610). Verify that the building features carry `render_height`, `render_min_height` and, where relevant, `hide_3d`, and nothing else.
- [ ] 3.3 Check the converted tileset with `pmtiles show data/swbc.pmtiles`. Verify that the bounds cover southwestern BC and the max zoom is 14.

## Follow-up (not part of this change)

- On the next planet build with `run.sh`, check that the log's "Attribute Filtering Summary" lists only `colour` for `building`.
- Client styles that use the attributes, see design D5.
