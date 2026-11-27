package com.fajekrina.sduir.foundation.sdui.contract.conformance;

import com.fajekrina.sduir.foundation.sdui.contract.constant.SduiHeaders;
import com.fajekrina.sduir.foundation.sdui.contract.rule.SduiReleases;
import com.fajekrina.sduir.foundation.sdui.contract.security.SduiEnvelopes;
import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static com.fajekrina.sduir.foundation.sdui.contract.constant.SduiOperation.ASSET;
import static com.fajekrina.sduir.foundation.sdui.contract.constant.SduiOperation.MANIFEST;
import static com.fajekrina.sduir.foundation.sdui.contract.constant.SduiOperation.SCREEN;
import static com.fajekrina.sduir.foundation.sdui.contract.constant.SduiOperation.SCREEN_RELEASE;
import static com.fajekrina.sduir.foundation.sdui.contract.constant.SduiOperation.SIGNING_KEYS;
import static com.fajekrina.sduir.foundation.sdui.contract.constant.SduiOperation.SPACES;
import static com.fajekrina.sduir.foundation.sdui.contract.constant.SduiOperation.TEMPLATE;
import static org.assertj.core.api.Assertions.assertThat;

/// The delivery API (what the apps read): signed answers, revalidation, immutable releases, the
/// language and the app version an answer depends on, and the error format. The channel says
/// what its service has published ({@link Fixture}); the kit only reads.
public abstract class DeliveryConformance extends SduiConformance {
    /// What is published on the service under test.
    ///
    /// @param space          a space with a live page
    /// @param page           that page's key; the space's manifest names its live release
    /// @param templateKey    a template release the space can read (`templateVersion`)
    /// @param assetId        a published picture (`img_…`), or null to skip
    /// @param tooOldClient   an `X-Sdui-Client` whose version carries no release of the page's
    ///                       template, or null to skip
    /// @param fallback       the service's `sdui.delivery.fallback`
    public record Fixture(String space, String page, String templateKey, int templateVersion, String assetId,
                          String tooOldClient, SduiReleases.Fallback fallback) {}

    protected abstract Fixture fixture();

    @Test
    void signingKeysAreRawEd25519Keys() {
        Reply r = get(SIGNING_KEYS, at());
        assertThat(r.status()).as(r.describe()).isEqualTo(200);
        JsonNode keys = r.json().path("keys");
        assertThat(keys.isArray() && keys.size() > 0).as(r.describe()).isTrue();
        for (JsonNode k : keys) {
            assertThat(k.path("keyId").asText()).isNotBlank();
            assertThat(k.path("alg").asText()).isEqualTo("ed25519");
            assertThat(java.util.Base64.getDecoder().decode(k.path("publicKey").asText())).hasSize(32);
        }
    }

    @Test
    void theLivePageIsSignedRevalidatedAndPerLanguageAndApp() {
        Fixture f = fixture();
        Reply r = get(SCREEN, at("space", f.space(), "key", f.page()));
        assertThat(r.status()).as(r.describe()).isEqualTo(200);
        verified(r);
        String etag = r.header("ETag");
        assertThat(etag).as("ETag").isNotBlank();
        assertThat(r.header("Content-Language")).as("Content-Language").isNotBlank();
        assertThat(r.headerValues("Vary")).as("Vary").contains(SduiHeaders.ACCEPT_LANGUAGE, SduiHeaders.CLIENT);
        Reply again = get(SCREEN, at("space", f.space(), "key", f.page()), "If-None-Match", etag);
        assertThat(again.status()).as(again.describe()).isEqualTo(304);
        // a language the page does not have: its own
        Reply other = get(SCREEN, at("space", f.space(), "key", f.page()), SduiHeaders.ACCEPT_LANGUAGE, "zz");
        assertThat(other.status()).as(other.describe()).isEqualTo(200);
        assertThat(other.header("Content-Language")).isEqualTo(r.header("Content-Language"));
    }

    @Test
    void theManifestNamesTheLiveReleaseWhichIsImmutable() {
        Fixture f = fixture();
        Reply m = get(MANIFEST, at("space", f.space()));
        assertThat(m.status()).as(m.describe()).isEqualTo(200);
        JsonNode manifest = verified(m);
        String release = manifest.path("screens").path(f.page()).asText();
        assertThat(release).as("manifest screens." + f.page()).matches("v[1-9][0-9]*");
        Reply r = get(SCREEN_RELEASE, at("space", f.space(), "key", f.page(), "sequence", Integer.parseInt(release.substring(1))));
        assertThat(r.status()).as(r.describe()).isEqualTo(200);
        verified(r);
        assertThat(r.header("Cache-Control")).as("Cache-Control").contains("immutable");
        Reply none = get(SCREEN_RELEASE, at("space", f.space(), "key", f.page(), "sequence", 999999));
        assertError(none, 404, "SDUI-404");
    }

    @Test
    void aTemplateReleaseIsSignedAndImmutable() {
        Fixture f = fixture();
        Reply r = get(TEMPLATE, at("space", f.space(), "key", f.templateKey(), "version", f.templateVersion()));
        assertThat(r.status()).as(r.describe()).isEqualTo(200);
        verified(r);
        assertThat(r.header("Cache-Control")).as("Cache-Control").contains("immutable");
        assertError(get(TEMPLATE, at("space", f.space(), "key", f.templateKey(), "version", 999999)), 404, "SDUI-404");
    }

    @Test
    void spacesWithALivePageAreListed() {
        Reply r = get(SPACES, at());
        assertThat(r.status()).as(r.describe()).isEqualTo(200);
        assertThat(r.json().findValuesAsText("merchantId")).contains(fixture().space());
    }

    @Test
    void unknownAndMalformedNamesAnswerInTheContractFormat() {
        Fixture f = fixture();
        assertError(get(SCREEN, at("space", f.space(), "key", "noSuchPage" + freshKey())), 404, "SDUI-404");
        assertError(get(SCREEN, at("space", f.space(), "key", "not a key")), 400, "SDUI-400");
        assertError(get(MANIFEST, at("space", "noSuchSpace" + freshKey())), 404, "SDUI-404");
        assertError(get(ASSET, at("id", "img_00000000000000000000000000000000")), 404, "SDUI-404");
        assertError(get(ASSET, at("id", "not-an-asset")), 400, "SDUI-400");
    }

    @Test
    void aPublishedPictureIsServedSafelyAndRevalidated() {
        Fixture f = fixture();
        Assumptions.assumeTrue(f.assetId() != null, "no published picture given");
        Reply r = get(ASSET, at("id", f.assetId()));
        assertThat(r.status()).as(r.describe()).isEqualTo(200);
        assertThat(r.header("Content-Type")).startsWith("image/");
        assertThat(r.header("X-Content-Type-Options")).isEqualTo("nosniff");
        assertThat(r.header("Cache-Control")).contains("immutable");
        assertThat(get(ASSET, at("id", f.assetId()), "If-None-Match", r.header("ETag")).status()).isEqualTo(304);
    }

    @Test
    void aNativeAppGetsOnlyAReleaseItsVersionCarries() {
        Fixture f = fixture();
        Assumptions.assumeTrue(f.tooOldClient() != null, "no too-old client given");
        Reply r = get(SCREEN, at("space", f.space(), "key", f.page()), SduiHeaders.CLIENT, f.tooOldClient());
        assertThat(r.headerValues("Vary")).as("Vary").contains(SduiHeaders.CLIENT);
        if (f.fallback() == SduiReleases.Fallback.NO_CONTENT) {
            assertThat(r.status()).as(r.describe()).isEqualTo(204);
        } else {
            // an older release it carries, or nothing
            assertThat(r.status()).as(r.describe()).isIn(200, 204);
            if (r.status() == 200) {
                Reply live = get(SCREEN, at("space", f.space(), "key", f.page()));
                assertThat(r.header("ETag")).as("an older release, not the live one").isNotEqualTo(live.header("ETag"));
            }
        }
    }

    /// the payload of a signed answer, checked against the published keys
    protected JsonNode verified(Reply r) {
        Map<String, String> keys = new HashMap<>();
        Reply k = get(SIGNING_KEYS, at());
        k.json().path("keys").forEach((key) -> keys.put(key.path("keyId").asText(), key.path("publicKey").asText()));
        JsonNode envelope = r.json();
        String keyId = envelope.path("keyId").asText();
        assertThat(keys).as("published signing keys").containsKey(keyId);
        try {
            return SduiEnvelopes.verify(r.text(), keys.get(keyId));
        } catch (IllegalArgumentException e) {
            throw new AssertionError(r.describe() + ": " + e.getMessage(), e);
        }
    }
}
