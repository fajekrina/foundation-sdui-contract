package com.fajekrina.sduir.foundation.sdui.contract.conformance;

import com.fajekrina.sduir.foundation.sdui.contract.constant.SduiHeaders;
import com.fajekrina.sduir.foundation.sdui.contract.utils.SduiJson;
import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static com.fajekrina.sduir.foundation.sdui.contract.constant.SduiOperation.TEMPLATE_CATALOG;
import static com.fajekrina.sduir.foundation.sdui.contract.constant.SduiOperation.TEMPLATE_DEPRECATE;
import static com.fajekrina.sduir.foundation.sdui.contract.constant.SduiOperation.TEMPLATE_DRAFT;
import static com.fajekrina.sduir.foundation.sdui.contract.constant.SduiOperation.TEMPLATE_GET;
import static com.fajekrina.sduir.foundation.sdui.contract.constant.SduiOperation.TEMPLATE_LIST;
import static com.fajekrina.sduir.foundation.sdui.contract.constant.SduiOperation.TEMPLATE_PUBLISH;
import static com.fajekrina.sduir.foundation.sdui.contract.constant.SduiOperation.TEMPLATE_RELEASED;
import static com.fajekrina.sduir.foundation.sdui.contract.constant.SduiOperation.TEMPLATE_RESTORE;
import static com.fajekrina.sduir.foundation.sdui.contract.constant.SduiOperation.TEMPLATE_STATUS;
import static com.fajekrina.sduir.foundation.sdui.contract.constant.SduiOperation.TEMPLATE_SUPPORT;
import static com.fajekrina.sduir.foundation.sdui.contract.constant.SduiOperation.TEMPLATE_SUPPORT_SET;
import static org.assertj.core.api.Assertions.assertThat;

public abstract class TemplateAuthoringConformance extends SduiConformance {
    protected abstract String space();

    public static String templateDocument(String title) {
        return "{\"schemaVersion\":\"2.8\",\"template\":{\"key\":\"x\",\"version\":1,\"title\":\"" + title
                + "\",\"root\":{\"type\":\"vstack\",\"id\":\"root\",\"order\":0,"
            + "\"children\":[{\"type\":\"text\",\"id\":\"title\",\"order\":0,\"props\":{\"value\":\"Halo\"}}]}}}";
    }

    private Reply saveDraft(String key, String document, Integer lockVersion) {
        String body = "{\"payload\":" + document + (lockVersion == null ? "" : ",\"lockVersion\":" + lockVersion) + "}";
        return call(TEMPLATE_DRAFT, "PUT", at("key", key), body);
    }

    private JsonNode ok(Reply r) {
        assertThat(r.status()).as(r.describe()).isEqualTo(200);
        return r.json();
    }

    @Test
    void aDraftIsPublishedAsAnImmutableRelease() {
        String key = freshKey();
        JsonNode draft = ok(saveDraft(key, templateDocument("One"), null));
        assertThat(draft.path("key").asText()).isEqualTo(key);
        assertThat(draft.path("activeVersion").isNull()).as("no release yet").isTrue();
        assertThat(draft.path("draft").path("template").path("version").asInt()).as("the draft is the next release")
                .isEqualTo(1);
        JsonNode published = ok(call(TEMPLATE_PUBLISH, "POST", at("key", key), null));
        assertThat(published.path("activeVersion").asInt()).isEqualTo(1);
        assertThat(published.path("releases").get(0).path("version").asInt()).isEqualTo(1);
        assertError(call(TEMPLATE_PUBLISH, "POST", at("key", key), null), 409, "SDUI-409");
        ok(saveDraft(key, templateDocument("Two"), published.path("lockVersion").asInt()));
        JsonNode second = ok(call(TEMPLATE_PUBLISH, "POST", at("key", key), null));
        assertThat(second.path("activeVersion").asInt()).isEqualTo(2);
        JsonNode first = document(ok(get(TEMPLATE_RELEASED, at("space", space(), "key", key, "version", 1))));
        assertThat(first.path("template").path("title").asText()).as("release 1 is unchanged").isEqualTo("One");
        assertThat(ok(get(TEMPLATE_LIST, at())).findValuesAsText("key")).contains(key);
        assertThat(ok(get(TEMPLATE_CATALOG, at("space", space()))).findValuesAsText("key")).contains(key);
        assertThat(ok(get(TEMPLATE_STATUS, at("space", space(), "key", key))).path("activeVersion").asInt())
                .isEqualTo(2);
    }

    @Test
    void anInvalidDocumentIsRefused() {
        String bad = "{\"schemaVersion\":\"2.8\",\"template\":{\"key\":\"x\",\"version\":1,"
                + "\"root\":{\"type\":\"vstack\",\"order\":0}}}";
        assertError(saveDraft(freshKey(), bad, null), 422, "SDUI-422");
        assertError(saveDraft(freshKey(), "{\"schemaVersion\":\"1.0\",\"template\":{}}", null), 422, "SDUI-422");
        assertError(saveDraft("not a key", templateDocument("x"), null), 400, "SDUI-400");
    }

    @Test
    void aStaleLockVersionIsAConflict() {
        String key = freshKey();
        JsonNode first = ok(saveDraft(key, templateDocument("One"), null));
        int lock = first.path("lockVersion").asInt();
        ok(saveDraft(key, templateDocument("Two"), lock));
        assertError(saveDraft(key, templateDocument("Three"), lock), 409, "SDUI-409");
        assertError(saveDraft(key.toUpperCase(), templateDocument("Other"), null), 409, "SDUI-409");
    }

    @Test
    void theAppVersionsThatCarryAReleaseAreRecorded() {
        String key = freshKey();
        ok(saveDraft(key, templateDocument("One"), null));
        ok(call(TEMPLATE_PUBLISH, "POST", at("key", key), null));
        assertError(call(TEMPLATE_SUPPORT_SET, "PUT", at("key", key, "version", 1),
                "[{\"platform\":\"symbian\",\"minimumClientVersion\":\"1.0.0\"}]"), 422, "SDUI-422");
        assertError(call(TEMPLATE_SUPPORT_SET, "PUT", at("key", key, "version", 1),
                "[{\"platform\":\"android\",\"minimumClientVersion\":\"latest\"}]"), 422, "SDUI-422");
        assertError(call(TEMPLATE_SUPPORT_SET, "PUT", at("key", key, "version", 9), "[]"), 404, "SDUI-404");
        ok(call(TEMPLATE_SUPPORT_SET, "PUT", at("key", key, "version", 1),
            "[{\"platform\":\"android\",\"minimumClientVersion\":\"5.4.0\"},"
            + "{\"platform\":\"ios\",\"minimumClientVersion\":\"5.5\"}]"));
        JsonNode rows = ok(get(TEMPLATE_SUPPORT, at("key", key, "version", 1)));
        assertThat(rows.findValuesAsText("platform")).containsExactly("android", "ios");
        assertThat(rows.findValuesAsText("minimumClientVersion")).containsExactly("5.4.0", "5.5");
    }

    @Test
    void aDeprecationNeedsAReasonAndCanBeTakenBack() {
        String key = freshKey();
        ok(saveDraft(key, templateDocument("One"), null));
        assertError(call(TEMPLATE_DEPRECATE, "PUT", at("key", key), "{\"reason\":\"old\"}"), 409, "SDUI-409");
        ok(call(TEMPLATE_PUBLISH, "POST", at("key", key), null));
        assertError(call(TEMPLATE_DEPRECATE, "PUT", at("key", key), "{}"), 422, "SDUI-422");
        assertThat(ok(call(TEMPLATE_DEPRECATE, "PUT", at("key", key), "{\"reason\":\"use another\"}"))
                .path("deprecated").asBoolean()).isTrue();
        assertThat(ok(get(TEMPLATE_STATUS, at("space", space(), "key", key))).path("deprecated").asBoolean()).isTrue();
        assertThat(ok(call(TEMPLATE_RESTORE, "DELETE", at("key", key), null)).path("deprecated").asBoolean()).isFalse();
        assertError(call(TEMPLATE_RESTORE, "DELETE", at("key", key), null), 409, "SDUI-409");
    }

    @Test
    void aRetryWithTheSameIdempotencyKeyIsReplayed() {
        String key = freshKey();
        ok(saveDraft(key, templateDocument("One"), null));
        String once = UUID.randomUUID().toString();
        Reply first = call(TEMPLATE_PUBLISH, "POST", at("key", key), null, SduiHeaders.IDEMPOTENCY_KEY, once);
        Reply retry = call(TEMPLATE_PUBLISH, "POST", at("key", key), null, SduiHeaders.IDEMPOTENCY_KEY, once);
        assertThat(first.status()).as(first.describe()).isEqualTo(200);
        assertThat(retry.status()).as(retry.describe()).isEqualTo(200);
        assertThat(retry.header(SduiHeaders.IDEMPOTENCY_REPLAYED)).isEqualTo("true");
        assertThat(retry.json().path("activeVersion").asInt()).as("published once").isEqualTo(1);
        String draftKey = UUID.randomUUID().toString();
        int lock = retry.json().path("lockVersion").asInt();
        Reply saved = call(TEMPLATE_DRAFT, "PUT", at("key", key),
                "{\"payload\":" + templateDocument("Two") + ",\"lockVersion\":" + lock + "}",
                SduiHeaders.IDEMPOTENCY_KEY, draftKey);
        assertThat(saved.status()).as(saved.describe()).isEqualTo(200);
        assertError(call(TEMPLATE_DRAFT, "PUT", at("key", key),
                "{\"payload\":" + templateDocument("Three") + ",\"lockVersion\":" + lock + "}",
                SduiHeaders.IDEMPOTENCY_KEY, draftKey), 422, "SDUI-422");
    }

    @Test
    void anUnknownTemplateIsNotFound() {
        assertError(get(TEMPLATE_GET, at("key", freshKey())), 404, "SDUI-404");
        assertError(get(TEMPLATE_RELEASED, at("space", space(), "key", freshKey(), "version", 1)), 404, "SDUI-404");
    }

    private static JsonNode document(JsonNode answer) {
        return answer.isTextual() ? SduiJson.parse(answer.asText()) : answer;
    }
}
