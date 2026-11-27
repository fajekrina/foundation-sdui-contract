package com.fajekrina.sduir.foundation.sdui.contract.rule;

import com.fajekrina.sduir.foundation.sdui.contract.exception.SduiException;
import com.fajekrina.sduir.foundation.sdui.contract.utils.SduiJson;
import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ContractTest {
    /// the package's spec as this repo keeps it (`./gradlew syncSpec`): fixtures, shared cases, operations;
    /// SpecSyncTest compares it with the package when one is checked out next to this repo
    static final Path PACKAGE_SPEC = Path.of("src/test/resources/sdui-r/spec");

    @Test
    void theContractChecksTemplatesAndValueSetsLikeTheClient() throws Exception {
        SpecContract contract = new SpecContract();
        JsonNode template = SduiJson.parse(Files.readString(PACKAGE_SPEC.resolve("fixtures/valid/template_promo.json")));
        JsonNode values = SduiJson.parse(Files.readString(PACKAGE_SPEC.resolve("fixtures/valid/values_promo.json")));
        contract.validateTemplate(template);
        contract.validateValues(values, template);
        for (String bad : new String[]{"template_missing_order", "template_missing_id", "template_missing_version"}) {
            JsonNode doc = SduiJson.parse(Files.readString(PACKAGE_SPEC.resolve("fixtures/invalid/" + bad + ".json")));
            assertThatThrownBy(() -> contract.validateTemplate(doc)).as(bad).isInstanceOf(SduiException.class);
        }
        JsonNode ghost = values.deepCopy();
        ((com.fasterxml.jackson.databind.node.ObjectNode) ghost.path("values").path("components")).putObject("ghost");
        assertThatThrownBy(() -> contract.validateValues(ghost, template)).hasMessageContaining("ghost: no such component");
        // a maker fills content only: style, layout and the action are the template's
        JsonNode style = values.deepCopy();
        ((com.fasterxml.jackson.databind.node.ObjectNode) style.path("values").path("components").path("headline").path("props")).put("style", "caption");
        assertThatThrownBy(() -> contract.validateValues(style, template)).hasMessageContaining("headline.props.style: not content of a text");
        JsonNode action = values.deepCopy();
        ((com.fasterxml.jackson.databind.node.ObjectNode) action.path("values").path("components").path("cta")).putObject("action").put("type", "dismiss");
        assertThatThrownBy(() -> contract.validateValues(action, template)).isInstanceOf(SduiException.class);
        assertThat(contract.isContentProp("chart", "data")).isTrue();
        assertThat(contract.isContentProp("chart", "kind")).isFalse();
        JsonNode dup = template.deepCopy();
        ((com.fasterxml.jackson.databind.node.ObjectNode) dup.path("template").path("root").path("children").get(1)).put("order", 2);
        assertThatThrownBy(() -> contract.validateTemplate(dup)).hasMessageContaining("duplicate order 2");
    }

    @Test
    void spec23StateAndConditionsAreCheckedForShape() throws Exception {
        SpecContract contract = new SpecContract();
        for (String ok : new String[]{"template_insight", "template_wallet", "template_banner"}) {
            contract.validateTemplate(SduiJson.parse(Files.readString(PACKAGE_SPEC.resolve("fixtures/valid/" + ok + ".json"))));
        }
        JsonNode insight = SduiJson.parse(Files.readString(PACKAGE_SPEC.resolve("fixtures/valid/template_insight.json")));
        // one source and one operator per condition; a known transition; identifier state names
        String[][] bad = {
            {"visibleWhen", "{\"state\":\"feedback\",\"equals\":\"like\",\"notEmpty\":true}"},
            {"visibleWhen", "{\"equals\":\"like\"}"},
            {"visibleWhen", "{\"state\":\"feedback\",\"lessThan\":\"1\"}"},
            {"disabledWhen", "{\"state\":\"a\",\"request\":\"r\",\"empty\":true}"},
            {"transition", "{\"visible\":\"bounce\"}"},
            {"toggle", "\"not a name\""}
        };
        for (String[] b : bad) {
            JsonNode doc = insight.deepCopy();
            ((com.fasterxml.jackson.databind.node.ObjectNode) doc.path("template").path("root").path("props")).set(b[0], SduiJson.parse(b[1]));
            assertThatThrownBy(() -> contract.validateTemplate(doc)).as(b[0] + " " + b[1]).isInstanceOf(SduiException.class);
        }
        // 2.4: the interactive chart's props are checked for shape too
        JsonNode chart = SduiJson.parse(Files.readString(PACKAGE_SPEC.resolve("fixtures/valid/chart_tip.json")));
        assertThat(chart.path("schemaVersion").asText()).isEqualTo("2.4");
        // 2.5: line and donut fixtures are valid documents
        for (String f : new String[]{"chart_tip_line", "chart_tip_pie"}) {
            assertThat(SduiJson.parse(Files.readString(PACKAGE_SPEC.resolve("fixtures/valid/" + f + ".json"))).path("schemaVersion").asText()).isEqualTo("2.5");
        }
        JsonNode badChart = insight.deepCopy();
        ((com.fasterxml.jackson.databind.node.ObjectNode) badChart.path("template").path("root").path("props")).put("selectState", "not a name");
        assertThatThrownBy(() -> contract.validateTemplate(badChart)).isInstanceOf(SduiException.class);
        JsonNode badState = insight.deepCopy();
        ((com.fasterxml.jackson.databind.node.ObjectNode) badState.path("template").path("state")).putObject("bad-name");
        assertThatThrownBy(() -> contract.validateTemplate(badState)).isInstanceOf(SduiException.class);
    }
}
