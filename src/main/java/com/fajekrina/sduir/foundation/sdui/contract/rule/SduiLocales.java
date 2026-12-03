package com.fajekrina.sduir.foundation.sdui.contract.rule;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import java.util.regex.Pattern;

/// Spec 2.8 languages. A template and a value set may name the language of their texts
/// (`language`) and carry `locales`: per language, the props that differ from that default, by
/// component id. Publishing signs one document per language, each without `locales`
/// ({@link #resolveTemplate}, {@link #resolveValues}); delivery answers the one an app asks for
/// ({@link #pick} from `Accept-Language`), else the default.
public final class SduiLocales {
    private static final Pattern LANGUAGE = Pattern.compile("^[a-z]{2,3}(-[A-Z]{2})?$");

    private SduiLocales() {}

    public static boolean isLanguage(String value) {
        return value != null && LANGUAGE.matcher(value).matches();
    }

    /// The languages a template or value set document has texts for besides its default, sorted.
    public static List<String> languages(JsonNode doc) {
        JsonNode locales = body(doc).path("locales");
        List<String> out = new ArrayList<>();
        locales.fieldNames().forEachRemaining(out::add);
        return new ArrayList<>(new TreeSet<>(out));
    }

    /// The document's own language, or `fallback` when it names none.
    public static String language(JsonNode doc, String fallback) {
        String own = body(doc).path("language").asText("");
        return own.isEmpty() ? fallback : own;
    }

    /// The template document in `language`: its `locales[language]` merged over the props of the
    /// nodes with those ids (every tree, shallow; null removes), `language` set, `locales` gone.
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

    /// The value set document in `language`: its `locales[language]` merged over each component's
    /// props (shallow), `language` set, `locales` gone.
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
            ObjectNode component = components.has(e.getKey()) ? (ObjectNode) components.path(e.getKey()) : components.putObject(e.getKey());
            ObjectNode props = component.has("props") ? (ObjectNode) component.path("props") : component.putObject("props");
            e.getValue().path("props").fields().forEachRemaining((p) -> props.set(p.getKey(), p.getValue()));
        }
        return out;
    }

    /// The language to answer for `acceptLanguage` (an `Accept-Language` header, may be null) among
    /// `available`; else `fallback`. Highest q first; `en-US` matches `en-US`, then `en`; `*` and
    /// q=0 are skipped.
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

    /// `en-us` → `en-US`, `EN` → `en`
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
            ObjectNode props = node.has("props") ? (ObjectNode) node.path("props") : ((ObjectNode) node).putObject("props");
            own.fields().forEachRemaining((p) -> {
                if (p.getValue().isNull()) props.remove(p.getKey());
                else props.set(p.getKey(), p.getValue());
            });
        }
        node.path("children").forEach((c) -> apply(c, overrides));
    }
}
