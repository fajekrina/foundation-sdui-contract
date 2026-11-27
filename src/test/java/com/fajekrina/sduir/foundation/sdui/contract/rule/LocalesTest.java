package com.fajekrina.sduir.foundation.sdui.contract.rule;

import com.fajekrina.sduir.foundation.sdui.contract.exception.SduiException;
import com.fajekrina.sduir.foundation.sdui.contract.utils.SduiJson;
import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/// Spec 2.8: a template and a value set in one language, the language picked for an app, and the
/// validation of `locales`.
class LocalesTest {
    static final SpecContract CONTRACT = new SpecContract();
    static final JsonNode TEMPLATE = SduiJson.parse("""
        {"schemaVersion":"2.8","template":{"key":"promo","version":1,"language":"id",
          "root":{"type":"vstack","id":"root","order":0,"children":[
            {"type":"text","id":"headline","order":0,"props":{"value":"Judul","style":"title"}},
            {"type":"button","id":"cta","order":1,"props":{"title":"Lihat"}}]},
          "locales":{"en":{"components":{"headline":{"props":{"value":"Title"}},"cta":{"props":{"title":"See"}}}}}}}""");
    static final JsonNode VALUES = SduiJson.parse("""
        {"schemaVersion":"2.8","values":{"screen":"p","template":{"key":"promo","version":1},"language":"id",
          "components":{"headline":{"props":{"value":"Promo Jakarta"}}},
          "locales":{"en":{"components":{"headline":{"props":{"value":"Jakarta deals"}}}}}}}""");

    @Test
    void aDocumentInOneLanguageHasItsLocaleOverTheDefaultsAndNoLocales() {
        JsonNode en = SduiLocales.resolveTemplate(TEMPLATE, "en");
        assertThat(en.at("/template/root/children/0/props/value").asText()).isEqualTo("Title");
        assertThat(en.at("/template/root/children/0/props/style").asText()).isEqualTo("title");
        assertThat(en.at("/template/language").asText()).isEqualTo("en");
        assertThat(en.path("template").has("locales")).isFalse();
        JsonNode values = SduiLocales.resolveValues(VALUES, "en");
        assertThat(values.at("/values/components/headline/props/value").asText()).isEqualTo("Jakarta deals");
        // the default: only the locales go
        JsonNode id = SduiLocales.resolveValues(VALUES, "id");
        assertThat(id.at("/values/components/headline/props/value").asText()).isEqualTo("Promo Jakarta");
        assertThat(id.path("values").has("locales")).isFalse();
        assertThat(SduiLocales.languages(TEMPLATE)).containsExactly("en");
        assertThat(SduiLocales.language(TEMPLATE, "xx")).isEqualTo("id");
    }

    @Test
    void theLanguageForAnAppIsTheBestWantedItHasElseTheDefault() {
        List<String> available = List.of("en", "id");
        assertThat(SduiLocales.pick("en-US,en;q=0.9,id;q=0.8", available, "id")).isEqualTo("en");
        assertThat(SduiLocales.pick("fr, id;q=0.5", available, "en")).isEqualTo("id");
        assertThat(SduiLocales.pick("id;q=0.2, en;q=0.9", available, "id")).isEqualTo("en");
        assertThat(SduiLocales.pick("fr, *", available, "id")).isEqualTo("id");
        assertThat(SduiLocales.pick("en;q=0", available, "id")).isEqualTo("id");
        assertThat(SduiLocales.pick(null, available, "id")).isEqualTo("id");
    }

    @Test
    void localesAreValidatedLikeTheDocumentItself() {
        CONTRACT.validateTemplate(TEMPLATE);
        CONTRACT.validateValues(VALUES, TEMPLATE);
        JsonNode badId = SduiJson.parse(TEMPLATE.toString().replace("\"cta\":{\"props\":{\"title\":\"See\"}}", "\"nope\":{\"props\":{\"title\":\"See\"}}"));
        assertThatThrownBy(() -> CONTRACT.validateTemplate(badId)).hasMessageContaining("template.locales.en.components.nope");
        JsonNode badLanguage = SduiJson.parse(TEMPLATE.toString().replace("\"en\":{", "\"English\":{"));
        assertThatThrownBy(() -> CONTRACT.validateTemplate(badLanguage)).isInstanceOf(SduiException.class);
        JsonNode badProp = SduiJson.parse(VALUES.toString().replace("{\"value\":\"Jakarta deals\"}", "{\"builderNote\":\"x\"}"));
        assertThatThrownBy(() -> CONTRACT.validateValues(badProp, TEMPLATE)).hasMessageContaining("values.locales.en.components.headline.props.builderNote");
        JsonNode badShape = SduiJson.parse(TEMPLATE.toString().replace("{\"value\":\"Title\"}", "{\"value\":\"Title\",\"visibleWhen\":5}"));
        assertThatThrownBy(() -> CONTRACT.validateTemplate(badShape)).hasMessageContaining("template in en");
    }
}
