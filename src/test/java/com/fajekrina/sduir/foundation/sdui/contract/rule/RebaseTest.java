package com.fajekrina.sduir.foundation.sdui.contract.rule;

import com.fajekrina.sduir.foundation.sdui.contract.utils.SduiJson;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class RebaseTest {
    private static final SpecContract CONTRACT = new SpecContract();
    private static final JsonNode TEMPLATE = SduiJson.parse("""
        {"schemaVersion":"2.8","template":{"key":"promo","version":2,
          "root":{"type":"vstack","id":"root","order":0,"children":[
            {"type":"text","id":"title","order":0,"props":{"value":"Judul"}},
            {"type":"button","id":"cta","order":1,"props":{"title":"Lihat"}}]}}}""");

    @Test
    void belowTwoSixTheActionIsTheTemplates() {
        ObjectNode values = (ObjectNode) SduiJson.parse("""
            {"components":{"cta":{"props":{"title":"Beli"},"action":{"type":"dismiss"}}}}""");
        assertThat(CONTRACT.rebase(values, TEMPLATE, "2.5")).containsExactly("cta.action");
        assertThat(values.path("components").path("cta").has("action")).isFalse();

        ObjectNode kept = (ObjectNode) SduiJson.parse("""
            {"components":{"cta":{"props":{"title":"Beli"},"action":{"type":"dismiss"}}}}""");
        assertThat(CONTRACT.rebase(kept, TEMPLATE, "2.6")).isEmpty();
        assertThat(kept.path("components").path("cta").has("action")).isTrue();
    }

    @Test
    void everyLanguageIsCarriedOverAndTheResultValidates() {
        ObjectNode doc = (ObjectNode) SduiJson.parse("""
            {"schemaVersion":"2.8","values":{"screen":"p","template":{"key":"promo","version":2},"language":"id",
              "components":{"title":{"props":{"value":"Halo"}},"banner":{"props":{"value":"x"}}},
              "locales":{"en":{"components":{"title":{"props":{"value":"Hello","builderNote":"n"}},
                "banner":{"props":{"value":"y"}}}}}}}""");
        List<String> dropped = CONTRACT.rebase((ObjectNode) doc.get("values"), TEMPLATE, "2.8");
        assertThat(dropped).containsExactly("banner", "locales.en.title.builderNote", "locales.en.banner");
        assertThat(doc.at("/values/locales/en/components/title/props/value").asText()).isEqualTo("Hello");
        CONTRACT.validateValues(doc, TEMPLATE);
    }
}
