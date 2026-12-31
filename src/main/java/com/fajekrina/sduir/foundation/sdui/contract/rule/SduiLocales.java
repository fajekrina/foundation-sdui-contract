package com.fajekrina.sduir.foundation.sdui.contract.rule;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import java.util.regex.Pattern;

public final class SduiLocales {
    private static final Pattern LANGUAGE = Pattern.compile("^[a-z]{2,3}(-[A-Z]{2})?$");

    private SduiLocales() {}

    public static boolean isLanguage(String value) {
        return value != null && LANGUAGE.matcher(value).matches();
    }

    public static List<String> languages(JsonNode doc) {
        JsonNode locales = body(doc).path("locales");
        List<String> out = new ArrayList<>();
        locales.fieldNames().forEachRemaining(out::add);
        return new ArrayList<>(new TreeSet<>(out));
    }

    public static String language(JsonNode doc, String fallback) {
        String own = body(doc).path("language").asText("");
        return own.isEmpty() ? fallback : own;
    }

    public static JsonNode resolveTemplate(JsonNode doc, String language) {
        ObjectNode out = doc.deepCopy();
        ObjectNode t = (ObjectNode) out.path("template");
        JsonNode overrides = t.path("locales").path(language).path("components");
        t.remove("locales");
        if (!overrides.isObject()) return out;
        t.put("language", language);
        apply(t.path("root"), overrides);
        apply(t.path("variants").path("compact"), overrides);
        apply(t.path("variants").path("wide"), overrides);
        return out;
    }

    public static JsonNode resolveValues(JsonNode doc, String language) {
        ObjectNode out = doc.deepCopy();
        ObjectNode v = (ObjectNode) out.path("values");
        JsonNode overrides = v.path("locales").path(language).path("components");
        v.remove("locales");
        if (!overrides.isObject()) return out;
        v.put("language", language);
        ObjectNode components = v.has("components") ? (ObjectNode) v.path("components") : v.putObject("components");
        for (Iterator<Map.Entry<String, JsonNode>> it = overrides.fields(); it.hasNext(); ) {
            Map.Entry<String, JsonNode> e = it.next();
            ObjectNode component = components.has(e.getKey())
                    ? (ObjectNode) components.path(e.getKey())
                    : components.putObject(e.getKey());
            ObjectNode props = component.has("props")
                    ? (ObjectNode) component.path("props")
                    : component.putObject("props");
            e.getValue().path("props").fields().forEachRemaining((p) -> props.set(p.getKey(), p.getValue()));
        }
        return out;
    }

    public static String pick(String acceptLanguage, List<String> available, String fallback) {
        if (acceptLanguage == null || acceptLanguage.isBlank() || available.isEmpty()) return fallback;
        record Wanted(String tag, double q, int at) {}
        List<Wanted> wanted = new ArrayList<>();
        String[] parts = acceptLanguage.split(",");
        for (int i = 0; i < parts.length && i < 20; i++) {
            String[] p = parts[i].trim().split(";");
            String tag = p[0].trim();
            double q = 1;
            for (int j = 1; j < p.length; j++) {
                String param = p[j].trim();
                if (param.startsWith("q=")) {
                    try { q = Double.parseDouble(param.substring(2)); } catch (NumberFormatException e) { q = 0; }
                }
            }
            if (!tag.isEmpty() && !tag.equals("*") && q > 0) wanted.add(new Wanted(tag, q, i));
        }
        wanted.sort((a, b) -> a.q() != b.q() ? Double.compare(b.q(), a.q()) : Integer.compare(a.at(), b.at()));
        for (Wanted w : wanted) {
            String tag = normalize(w.tag());
            if (available.contains(tag)) return tag;
            String primary = tag.split("-")[0];
            if (available.contains(primary)) return primary;
        }
        return fallback;
    }

    private static String normalize(String tag) {
        String[] p = tag.split("-");
        return p.length > 1 ? p[0].toLowerCase() + "-" + p[1].toUpperCase() : p[0].toLowerCase();
    }

    private static JsonNode body(JsonNode doc) {
        return doc.has("template") ? doc.path("template") : doc.path("values");
    }

    private static void apply(JsonNode node, JsonNode overrides) {
        if (!node.isObject()) return;
        JsonNode own = node.hasNonNull("id") ? overrides.path(node.path("id").asText()).path("props") : null;
        if (own != null && own.isObject()) {
            ObjectNode props = node.has("props")
                    ? (ObjectNode) node.path("props")
                    : ((ObjectNode) node).putObject("props");
            own.fields().forEachRemaining((p) -> {
                if (p.getValue().isNull()) props.remove(p.getKey());
                else props.set(p.getKey(), p.getValue());
            });
        }
        node.path("children").forEach((c) -> apply(c, overrides));
    }
}
