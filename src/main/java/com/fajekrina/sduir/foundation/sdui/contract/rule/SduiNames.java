package com.fajekrina.sduir.foundation.sdui.contract.rule;

import com.fasterxml.jackson.databind.JsonNode;

import java.util.LinkedHashSet;
import java.util.Set;

public final class SduiNames {
    private SduiNames() {}

    public static Set<String> used(JsonNode document) {
        Set<String> out = new LinkedHashSet<>();
        collect(document, out);
        return out;
    }

    private static void collect(JsonNode node, Set<String> out) {
        if (node == null) return;
        if (node.isObject()) {
            if ("api".equals(node.path("type").asText()) && node.path("request").isTextual()) {
                out.add(node.path("request").asText());
            }
            if (node.path("load").isArray()) {
                node.path("load").forEach((l) -> {
                    if (l.path("request").isTextual()) {
                        out.add(l.path("request").asText());
                    }
                });
            }
            node.elements().forEachRemaining((c) -> collect(c, out));
        } else if (node.isArray()) {
            node.forEach((c) -> collect(c, out));
        }
    }
}
