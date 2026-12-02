package org.openmaptiles.util;

import static org.junit.jupiter.api.Assertions.*;

import com.onthegomap.planetiler.FeatureCollector;
import com.onthegomap.planetiler.ForwardingProfile;
import com.onthegomap.planetiler.TestUtils;
import com.onthegomap.planetiler.VectorTile;
import com.onthegomap.planetiler.config.PlanetilerConfig;
import com.onthegomap.planetiler.geo.GeometryException;
import com.onthegomap.planetiler.reader.SourceFeature;
import com.onthegomap.planetiler.stats.Stats;
import com.onthegomap.planetiler.util.Translations;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.openmaptiles.OpenMapTilesProfile;
import org.openmaptiles.layers.Building;

class UniversalAttributeFilterTest {

  // Mock layer that implements multiple interfaces
  static class TestLayer implements 
      ForwardingProfile.LayerPostProcessor,
      ForwardingProfile.Handler,
      TestInterface {
    
    @Override
    public String name() {
      return "test";
    }
    
    @Override
    public List<VectorTile.Feature> postProcess(int zoom, List<VectorTile.Feature> items) {
      return items;
    }
    
    @Override
    public String testMethod() {
      return "original";
    }
  }
  
  interface TestInterface {
    String testMethod();
  }

  @Test
  void testProxyPreservesAllInterfaces() {
    TestLayer layer = new TestLayer();
    Object proxy = UniversalAttributeFilter.wrap("test", layer);
    
    // Verify the proxy implements all the original interfaces
    assertTrue(proxy instanceof ForwardingProfile.LayerPostProcessor,
        "Proxy should implement LayerPostProcessor");
    assertTrue(proxy instanceof ForwardingProfile.Handler,
        "Proxy should implement Handler");
    assertTrue(proxy instanceof TestInterface,
        "Proxy should implement custom TestInterface");
  }

  @Test
  void testProxyDelegatesMethods() {
    TestLayer layer = new TestLayer();
    Object proxy = UniversalAttributeFilter.wrap("test", layer);
    
    // Test that methods are properly delegated
    TestInterface testProxy = (TestInterface) proxy;
    assertEquals("original", testProxy.testMethod(),
        "Proxy should delegate method calls to wrapped layer");
  }

  @Test
  void testProxyReturnsCorrectName() {
    TestLayer layer = new TestLayer();
    Object proxy = UniversalAttributeFilter.wrap("custom-name", layer);
    
    ForwardingProfile.LayerPostProcessor postProcessor = 
        (ForwardingProfile.LayerPostProcessor) proxy;
    assertEquals("custom-name", postProcessor.name(),
        "Proxy should return the provided layer name");
  }

  @Test
  void testProxyPostProcessIsIntercepted() throws GeometryException {
    TestLayer layer = new TestLayer();
    Object proxy = UniversalAttributeFilter.wrap("boundary", layer);
    
    ForwardingProfile.LayerPostProcessor postProcessor = 
        (ForwardingProfile.LayerPostProcessor) proxy;
    
    // This should not throw an exception
    assertDoesNotThrow(() -> {
      postProcessor.postProcess(5, List.of());
    }, "Proxy should intercept and handle postProcess calls");
  }

  private static VectorTile.Feature building(double x, Map<String, Object> tags) {
    // planetiler hands post-processors features with mutable tag maps
    return new VectorTile.Feature(
      Building.LAYER_NAME,
      1,
      VectorTile.encodeGeometry(TestUtils.rectangle(x, 10, x + 5, 20)),
      new HashMap<>(tags),
      0
    );
  }

  private static Map<String, Object> tagsWithHeights(List<VectorTile.Feature> features, int renderHeight) {
    return features.stream()
      .filter(f -> Integer.valueOf(renderHeight).equals(f.tags().get("render_height")))
      .findFirst()
      .orElseThrow(() -> new AssertionError("no feature with render_height=" + renderHeight + ": " + features))
      .tags();
  }

  private static List<VectorTile.Feature> buildingInput() {
    return List.of(
      building(0, Map.of("render_height", 12, "render_min_height", 3, "colour", "#ff0000")),
      building(10, Map.of("render_height", 44, "render_min_height", 10, "hide_3d", true, "colour", "#bd8161")),
      building(20, Map.of("render_height", 5, "render_min_height", 0))
    );
  }

  private static void assertBuildingAttributes(List<VectorTile.Feature> result) {
    assertEquals(3, result.size(), () -> "features: " + result);
    for (var feature : result) {
      assertTrue(Set.of("render_height", "render_min_height", "hide_3d").containsAll(feature.tags().keySet()),
        () -> "unexpected attributes: " + feature.tags());
      assertFalse(feature.tags().containsKey("colour"), "colour should be removed");
    }
    assertEquals(Map.of("render_height", 12, "render_min_height", 3), tagsWithHeights(result, 12));
    assertEquals(Map.of("render_height", 44, "render_min_height", 10, "hide_3d", true), tagsWithHeights(result, 44));
    assertEquals(Map.of("render_height", 5, "render_min_height", 0), tagsWithHeights(result, 5));
  }

  @Test
  void testWrappedBuildingKeepsHeightAttributes() throws GeometryException {
    var config = PlanetilerConfig.defaults();
    var layer = new Building(Translations.nullProvider(List.of()), config, Stats.inMemory());
    var postProcessor = (ForwardingProfile.LayerPostProcessor) UniversalAttributeFilter.wrap(Building.LAYER_NAME, layer);

    assertBuildingAttributes(postProcessor.postProcess(14, buildingInput()));
  }

  @Test
  void testProfileBuildingKeepsHeightAttributes() throws GeometryException {
    var profile = new OpenMapTilesProfile(Translations.nullProvider(List.of()), PlanetilerConfig.defaults(),
      Stats.inMemory());

    assertBuildingAttributes(profile.postProcessLayerFeatures(Building.LAYER_NAME, 14, buildingInput()));
  }

  @Test
  void testTransportationKeepsPathSubclassAndSurface() throws GeometryException {
    var path = new VectorTile.Feature(
      "transportation",
      1,
      VectorTile.encodeGeometry(TestUtils.newLineString(0, 0, 10, 10)),
      new HashMap<>(Map.of("class", "path", "subclass", "footway", "surface", "paved", "access", "no")),
      0
    );

    var result = StyleAttributeFilter.filterAttributes("transportation", 14, List.of(path));

    assertEquals(Map.of("class", "path", "subclass", "footway", "surface", "paved"), result.getFirst().tags());
  }

  @Test
  void testWrapRequiresLayerPostProcessor() {
    Object notAPostProcessor = new Object();
    
    assertThrows(IllegalArgumentException.class, () -> {
      UniversalAttributeFilter.wrap("test", notAPostProcessor);
    }, "wrap() should require LayerPostProcessor interface");
  }

  @Test
  void testInterfaceCachingWorks() {
    // Create two instances of the same class
    TestLayer layer1 = new TestLayer();
    TestLayer layer2 = new TestLayer();
    
    // Wrap them both - this should use the cached interfaces for the second one
    Object proxy1 = UniversalAttributeFilter.wrap("test1", layer1);
    Object proxy2 = UniversalAttributeFilter.wrap("test2", layer2);
    
    // Both proxies should implement the same interfaces
    assertTrue(proxy1 instanceof ForwardingProfile.LayerPostProcessor);
    assertTrue(proxy2 instanceof ForwardingProfile.LayerPostProcessor);
    assertTrue(proxy1 instanceof TestInterface);
    assertTrue(proxy2 instanceof TestInterface);
    
    // Verify they work independently
    assertEquals("test1", ((ForwardingProfile.LayerPostProcessor) proxy1).name());
    assertEquals("test2", ((ForwardingProfile.LayerPostProcessor) proxy2).name());
  }
}
