package com.fajekrina.sduir.foundation.sdui.contract.model;

import com.fajekrina.sduir.foundation.sdui.contract.constant.SduiOperation;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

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
    void theClientNamesTheSameOperationsAndPlaceholders() throws Exception {
        // package/src/browser: `const NEEDS = { screen: ['space', 'key'], … } as const`
        String source = Files.readString(Path.of("../../package/src/browser/index.ts"));
        Matcher needs = Pattern.compile("const NEEDS = \\{(.*?)} as const").matcher(source);
        assertThat(needs.find()).isTrue();
        Matcher entry = Pattern.compile("(\\w+): \\[([^\\]]*)]").matcher(needs.group(1));
        int seen = 0;
        while (entry.find()) {
            SduiOperation op = SduiOperation.byKey(entry.group(1));
            assertThat(op).as(entry.group(1)).isNotNull();
            List<String> names = Arrays.stream(entry.group(2).split(",")).map((s) -> s.trim().replace("'", "")).toList();
            assertThat(names).as(entry.group(1)).isEqualTo(op.placeholders());
            seen++;
        }
        assertThat(seen).isEqualTo(4);
    }
}
