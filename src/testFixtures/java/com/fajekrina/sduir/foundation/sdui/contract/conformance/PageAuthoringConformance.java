package com.fajekrina.sduir.foundation.sdui.contract.conformance;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;

import java.util.Base64;

import static com.fajekrina.sduir.foundation.sdui.contract.constant.SduiOperation.ASSET_CONTENT;
import static com.fajekrina.sduir.foundation.sdui.contract.constant.SduiOperation.ASSET_CREATE;
import static com.fajekrina.sduir.foundation.sdui.contract.constant.SduiOperation.ASSET_LIST;
import static com.fajekrina.sduir.foundation.sdui.contract.constant.SduiOperation.MANIFEST_GET;
import static com.fajekrina.sduir.foundation.sdui.contract.constant.SduiOperation.SCREEN_DRAFT;
import static com.fajekrina.sduir.foundation.sdui.contract.constant.SduiOperation.SCREEN_GET;
import static com.fajekrina.sduir.foundation.sdui.contract.constant.SduiOperation.SCREEN_LIST;
import static com.fajekrina.sduir.foundation.sdui.contract.constant.SduiOperation.SCREEN_PUBLISH;
import static org.assertj.core.api.Assertions.assertThat;

/// The page authoring API (the Studio's Konten tab): value sets checked against the template
/// release they name, optimistic locking, append-only releases with a new manifest each, the
/// pictures of a space, and the error format. Every test makes its own page (a fresh key).
public abstract class PageAuthoringConformance extends SduiConformance {
    /// What the service under test offers a new page.
    ///
    /// @param space           a space the authorized caller works on
    /// @param templateKey     a released template (`templateVersion`) the space may use
    /// @param component       a component id of that template whose content prop `prop` is text
    public record Fixture(String space, String templateKey, int templateVersion, String component, String prop) {}

    protected abstract Fixture fixture();

    /// a 1×1 PNG
    private static final String PNG = "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR4nGP4z8DwHwAFAAH/iZk9HQAAAABJRU5ErkJggg==";

    private String values(String key, String component, String text) {
        Fixture f = fixture();
        return "{\"schemaVersion\":\"2.8\",\"values\":{\"screen\":\"" + key + "\",\"template\":{\"key\":\"" + f.templateKey() + "\",\"version\":" + f.templateVersion()
            + "},\"components\":{\"" + component + "\":{\"props\":{\"" + f.prop() + "\":\"" + text + "\"}}}}}";
    }

    private Reply saveDraft(String key, String document, Integer lockVersion) {
        String body = "{\"payload\":" + document + (lockVersion == null ? "" : ",\"lockVersion\":" + lockVersion) + "}";
        return call(SCREEN_DRAFT, "PUT", at("space", fixture().space(), "key", key), body);
    }

    private JsonNode ok(Reply r) {
        assertThat(r.status()).as(r.describe()).isIn(200, 201);
        return r.json();
    }

    @Test
    void aDraftIsPublishedAsTheNextReleaseAndTheManifestNamesIt() {
        Fixture f = fixture();
        String key = freshKey();
        JsonNode draft = ok(saveDraft(key, values(key, f.component(), "Halo"), null));
        assertThat(draft.path("activeSequence").isNull()).as("not live yet").isTrue();
        JsonNode live = ok(call(SCREEN_PUBLISH, "POST", at("space", f.space(), "key", key), null));
        assertThat(live.path("activeSequence").asInt()).isEqualTo(1);
        assertThat(ok(get(MANIFEST_GET, at("space", f.space()))).path("body").path("screens").path(key).asText()).isEqualTo("v1");
        // nothing new to publish
        assertError(call(SCREEN_PUBLISH, "POST", at("space", f.space(), "key", key), null), 409, "SDUI-409");
        ok(saveDraft(key, values(key, f.component(), "Halo lagi"), live.path("lockVersion").asInt()));
        assertThat(ok(call(SCREEN_PUBLISH, "POST", at("space", f.space(), "key", key), null)).path("activeSequence").asInt()).isEqualTo(2);
        assertThat(ok(get(MANIFEST_GET, at("space", f.space()))).path("body").path("screens").path(key).asText()).isEqualTo("v2");
        assertThat(ok(get(SCREEN_GET, at("space", f.space(), "key", key))).path("releases").size()).as("both releases kept").isEqualTo(2);
        assertThat(ok(get(SCREEN_LIST, at("space", f.space()))).findValuesAsText("key")).contains(key);
    }

    @Test
    void valuesMustFitTheirTemplateRelease() {
        Fixture f = fixture();
        String key = freshKey();
        assertError(saveDraft(key, values(key, "noSuchComponent", "x"), null), 422, "SDUI-422");
        String noTemplate = "{\"schemaVersion\":\"2.8\",\"values\":{\"screen\":\"" + key + "\",\"template\":{\"key\":\"" + freshKey() + "\",\"version\":1},\"components\":{}}}";
        assertThat(saveDraft(key, noTemplate, null).status()).as("a template that is not released").isIn(404, 422);
        assertError(saveDraft("not a key", values("x", f.component(), "x"), null), 400, "SDUI-400");
    }

    @Test
    void aStaleLockVersionIsAConflict() {
        Fixture f = fixture();
        String key = freshKey();
        int lock = ok(saveDraft(key, values(key, f.component(), "a"), null)).path("lockVersion").asInt();
        ok(saveDraft(key, values(key, f.component(), "b"), lock));
        assertError(saveDraft(key, values(key, f.component(), "c"), lock), 409, "SDUI-409");
        // keys that differ only by letter case are one page
        assertError(saveDraft(key.toUpperCase(), values(key.toUpperCase(), f.component(), "d"), null), 409, "SDUI-409");
    }

    @Test
    void pictures() {
        Fixture f = fixture();
        assertError(call(ASSET_CREATE, "POST", at("space", f.space()), "{\"filename\":\"a.txt\",\"data\":\"" + Base64.getEncoder().encodeToString("not a picture".getBytes()) + "\"}"), 422, "SDUI-422");
        JsonNode made = ok(call(ASSET_CREATE, "POST", at("space", f.space()), "{\"filename\":\"dot.png\",\"data\":\"" + PNG + "\"}"));
        String id = made.path("name").asText();
        assertThat(id).matches("img_[0-9a-f]{32}");
        // the same bytes are the same picture
        assertThat(ok(call(ASSET_CREATE, "POST", at("space", f.space()), "{\"filename\":\"again.png\",\"data\":\"" + PNG + "\"}")).path("name").asText()).isEqualTo(id);
        assertThat(ok(get(ASSET_LIST, at("space", f.space()))).findValuesAsText("name")).contains(id);
        Reply content = get(ASSET_CONTENT, at("space", f.space(), "id", id));
        assertThat(content.status()).as(content.describe()).isEqualTo(200);
        assertThat(content.header("Content-Type")).startsWith("image/png");
        assertError(get(ASSET_CONTENT, at("space", f.space(), "id", "img_00000000000000000000000000000000")), 404, "SDUI-404");
    }

    @Test
    void anUnknownPageIsNotFound() {
        assertError(get(SCREEN_GET, at("space", fixture().space(), "key", freshKey())), 404, "SDUI-404");
    }
}
