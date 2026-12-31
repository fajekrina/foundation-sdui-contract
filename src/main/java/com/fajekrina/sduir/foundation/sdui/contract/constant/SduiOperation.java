package com.fajekrina.sduir.foundation.sdui.contract.constant;

import java.util.List;
import java.util.Set;

public enum SduiOperation {
    SCREEN(Api.DELIVERY, "screen", Set.of("GET"), "space", "key"),
    SCREEN_RELEASE(Api.DELIVERY, "screenRelease", Set.of("GET"), "space", "key", "sequence"),
    TEMPLATE(Api.DELIVERY, "template", Set.of("GET"), "space", "key", "version"),
    MANIFEST(Api.DELIVERY, "manifest", Set.of("GET"), "space"),
    SPACES(Api.DELIVERY, "spaces", Set.of("GET")),
    ASSET(Api.DELIVERY, "asset", Set.of("GET"), "id"),
    SIGNING_KEYS(Api.DELIVERY, "signingKeys", Set.of("GET")),

    TEMPLATE_LIST(Api.TEMPLATE_AUTHORING, "templateList", Set.of("GET")),
    TEMPLATE_GET(Api.TEMPLATE_AUTHORING, "templateGet", Set.of("GET"), "key"),
    TEMPLATE_DRAFT(Api.TEMPLATE_AUTHORING, "templateDraft", Set.of("PUT"), "key"),
    TEMPLATE_PUBLISH(Api.TEMPLATE_AUTHORING, "templatePublish", Set.of("POST"), "key"),
    TEMPLATE_DEPRECATE(Api.TEMPLATE_AUTHORING, "templateDeprecate", Set.of("PUT"), "key"),
    TEMPLATE_RESTORE(Api.TEMPLATE_AUTHORING, "templateRestore", Set.of("DELETE"), "key"),
    TEMPLATE_SUPPORT(Api.TEMPLATE_AUTHORING, "templateSupport", Set.of("GET"), "key", "version"),
    TEMPLATE_SUPPORT_SET(Api.TEMPLATE_AUTHORING, "templateSupportSet", Set.of("PUT"), "key", "version"),
    TEMPLATE_CATALOG(Api.TEMPLATE_AUTHORING, "templateCatalog", Set.of("GET"), "space"),
    TEMPLATE_STATUS(Api.TEMPLATE_AUTHORING, "templateStatus", Set.of("GET"), "space", "key"),
    TEMPLATE_RELEASED(Api.TEMPLATE_AUTHORING, "templateReleased", Set.of("GET"), "space", "key", "version"),
    TEMPLATE_DRAFT_OF(Api.TEMPLATE_AUTHORING, "templateDraftOf", Set.of("GET"), "space", "key"),

    SPACE_LIST(Api.PAGE_AUTHORING, "spaceList", Set.of("GET")),
    SPACE_CREATE(Api.PAGE_AUTHORING, "spaceCreate", Set.of("POST")),
    PAGE_LIST(Api.PAGE_AUTHORING, "pageList", Set.of("GET")),
    SCREEN_LIST(Api.PAGE_AUTHORING, "screenList", Set.of("GET"), "space"),
    SCREEN_GET(Api.PAGE_AUTHORING, "screenGet", Set.of("GET"), "space", "key"),
    SCREEN_DRAFT(Api.PAGE_AUTHORING, "screenDraft", Set.of("PUT"), "space", "key"),
    SCREEN_PUBLISH(Api.PAGE_AUTHORING, "screenPublish", Set.of("POST"), "space", "key"),
    MANIFEST_GET(Api.PAGE_AUTHORING, "manifestGet", Set.of("GET"), "space"),
    ASSET_CREATE(Api.PAGE_AUTHORING, "assetCreate", Set.of("POST"), "space"),
    ASSET_LIST(Api.PAGE_AUTHORING, "assetList", Set.of("GET"), "space"),
    ASSET_CONTENT(Api.PAGE_AUTHORING, "assetContent", Set.of("GET"), "space", "id"),

    ACTION_NAMES(Api.ACTION, "actionNames", Set.of("GET")),
    ACTION(Api.ACTION, "action", Set.of("GET", "POST"), "name");

    public enum Api { DELIVERY, TEMPLATE_AUTHORING, PAGE_AUTHORING, ACTION }

    private final Api api;
    private final String key;
    private final Set<String> methods;
    private final List<String> placeholders;

    SduiOperation(Api api, String key, Set<String> methods, String... placeholders) {
        this.api = api;
        this.key = key;
        this.methods = methods;
        this.placeholders = List.of(placeholders);
    }

    public Api api() { return api; }

    public String key() { return key; }

    public Set<String> methods() { return methods; }

    public List<String> placeholders() { return placeholders; }

    public static SduiOperation byKey(String key) {
        for (SduiOperation o : values()) if (o.key.equals(key)) return o;
        return null;
    }

    public static List<SduiOperation> of(Api api) {
        return java.util.Arrays.stream(values()).filter((o) -> o.api == api).toList();
    }
}
