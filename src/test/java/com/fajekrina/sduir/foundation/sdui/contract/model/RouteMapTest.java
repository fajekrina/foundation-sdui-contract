package com.fajekrina.sduir.foundation.sdui.contract.model;

import com.fajekrina.sduir.foundation.sdui.contract.constant.SduiOperation;
import com.fajekrina.sduir.foundation.sdui.contract.utils.SduiJson;
import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RouteMapTest {
    @Test
    void aChannelNamesItsOwnPathsAndEachCarriesItsPlaceholders() {
        RouteMap routes = RouteMap.of(Map.of(
            "screen", "/api/v1/pages/{space}/{key}",
            "screenRelease", "https://cdn.example/r/{sequence}/{space}/{key}"));
        assertThat(routes.path(SduiOperation.SCREEN, Map.of("space", "a b", "key", "home"))).isEqualTo("/api/v1/pages/a%20b/home");
        assertThat(routes.path(SduiOperation.SCREEN_RELEASE, Map.of("space", "s", "key", "k", "sequence", 7))).isEqualTo("https://cdn.example/r/7/s/k");
        assertThat(routes.has(SduiOperation.MANIFEST)).isFalse();
        assertThatThrownBy(() -> routes.require(List.of(SduiOperation.SCREEN, SduiOperation.MANIFEST, SduiOperation.TEMPLATE)))
            .hasMessage("routes: no path for manifest, template");
    }

    @Test
    void unknownOperationsAndWrongPlaceholdersAreRefusedAtOnce() {
        Map<String, String> bad = new LinkedHashMap<>();
        bad.put("screen", "/p/{space}");
        bad.put("screens", "/p");
        bad.put("manifest", "/m/{space}/{lang}");
        bad.put("spaces", "");
        assertThatThrownBy(() -> RouteMap.of(bad)).hasMessage("routes: screen: a path with {space}, {key}; screens: no such operation; "
            + "manifest: a path with {space}; spaces: a path with no placeholder");
    }

    @Test
    void theOperationsAreTheSpecs() throws Exception {
        // spec/operations.json (copied from the package): the client checks its four against the same file
        JsonNode spec = SduiJson.parse(Files.readString(Path.of("src/test/resources/sdui-r/spec/operations.json"))).path("operations");
        List<String> keys = new java.util.ArrayList<>();
        spec.fieldNames().forEachRemaining(keys::add);
        assertThat(keys).containsExactlyInAnyOrderElementsOf(Arrays.stream(SduiOperation.values()).map(SduiOperation::key).toList());
        for (SduiOperation op : SduiOperation.values()) {
            JsonNode o = spec.path(op.key());
            assertThat(o.path("api").asText()).as(op.key()).isEqualTo(op.api().name().toLowerCase().replace('_', '-'));
            List<String> methods = new java.util.ArrayList<>();
            o.path("methods").forEach((m) -> methods.add(m.asText()));
            assertThat(methods).as(op.key()).containsExactlyInAnyOrderElementsOf(op.methods());
            List<String> placeholders = new java.util.ArrayList<>();
            o.path("placeholders").forEach((m) -> placeholders.add(m.asText()));
            assertThat(placeholders).as(op.key()).isEqualTo(op.placeholders());
        }
    }
}
