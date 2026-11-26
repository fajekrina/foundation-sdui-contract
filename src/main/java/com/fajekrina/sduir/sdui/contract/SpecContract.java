package com.fajekrina.sduir.sdui.contract;

import com.fasterxml.jackson.databind.JsonNode;
import com.networknt.schema.JsonSchema;
import com.networknt.schema.JsonSchemaFactory;
import com.networknt.schema.SpecVersion;
import com.networknt.schema.ValidationMessage;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/// The spec 2.x contract (2.0 – 2.6), enforced before anything is stored or published (HLD Target
/// AD-8): the package's JSON Schema (copied in `sdui-r/spec`), its bounds, and the rules
/// the schema cannot express — the same ones the client validator applies:
/// - a template: an id on every node, unique in its tree; an order unique among siblings;
///   depth and node count within bounds;
/// - a value set (a page): for exactly that template `key@version`, only ids the template has.
///   Below 2.6 only the CONTENT props of each component's type (`sdui-r/spec/content.json`) and
///   no action; from 2.6 any prop but the template-only `builderNote`, and an action (its shape
///   checked by the schema) — the template decides only which components there are.
public final class SpecContract {
    /// the version this backend writes (envelopes); documents of any version it knows are accepted
    public static final String SCHEMA_VERSION = "2.8";
    /// 2.1 – 2.3 are additive (2.1: `text.align`, `text.markup`; 2.2: layout fill / overlap,
    /// outline, per-side padding, shadow, pin, button icons and choices; 2.3: screen `state`, the
    /// state-bound props `visibleWhen` / `disabledWhen` / `maskedWhen`, `transition`, `toggle` —
    /// their shape is checked by the schema; 2.4: the interactive bar chart — `selectState`, `initialSelection`,
    /// `selectedColor`, `tip`; 2.5: the same on every chart kind; 2.6: a value set may override any prop and the action,
    /// `list.items` may be an array, a navigate / openURL target may be one {{token}}; 2.7: per-corner radii and a vstack child's
    /// `overlap`; 2.8: `language` and `locales` on a template and a value set, {@link SduiLocales}), so an older 2.x document
    /// is a valid 2.8 document
    public static final java.util.Set<String> ACCEPTED_VERSIONS = java.util.Set.of("2.0", "2.1", "2.2", "2.3", "2.4", "2.5", "2.6", "2.7", "2.8");
    /// the first minor whose value sets may override any prop and the action
    public static final int OVERRIDES_SINCE_MINOR = 6;
    private static final Pattern IDENTIFIER = Pattern.compile("^[A-Za-z][A-Za-z0-9_]*$");

    private final JsonSchema schema;
    private final JsonNode bounds;
    private final JsonNode content;

    public SpecContract() {
        try (InputStream s = resource("sdui-r/spec/sdui.schema.json"); InputStream b = resource("sdui-r/spec/bounds.json");
             InputStream c = resource("sdui-r/spec/content.json")) {
            this.schema = JsonSchemaFactory.getInstance(SpecVersion.VersionFlag.V202012).getSchema(s);
            this.bounds = SduiJson.MAPPER.readTree(b);
            this.content = SduiJson.MAPPER.readTree(c);
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    private static InputStream resource(String path) {
        InputStream in = SpecContract.class.getClassLoader().getResourceAsStream(path);
        if (in == null) throw new IllegalStateException("missing " + path);
        return in;
    }

    public JsonNode bounds() { return bounds; }

    /// Whether a value set may set `key` on a component of `type` (spec/content.json).
    public boolean isContentProp(String type, String key) {
        for (JsonNode k : content.path("shared")) if (k.asText().equals(key)) return true;
        for (JsonNode k : content.path("props").path(type)) if (k.asText().equals(key)) return true;
        return false;
    }

    /// Whether a value set of `schemaVersion` may set `key` on a component of `type`: below 2.6
    /// only content props; from 2.6 every prop but the template-only builder note.
    public boolean isOverridableProp(String type, String key, String schemaVersion) {
        if (!overrides(schemaVersion)) return isContentProp(type, key);
        return !"builderNote".equals(key);
    }

    /// Whether a value set of `schemaVersion` may override style, layout and the action (2.6+).
    public static boolean overrides(String schemaVersion) {
        String[] parts = schemaVersion == null ? new String[0] : schemaVersion.split("\\.");
        if (parts.length != 2) return false;
        try {
            int major = Integer.parseInt(parts[0]);
            int minor = Integer.parseInt(parts[1]);
            return major > 2 || (major == 2 && minor >= OVERRIDES_SINCE_MINOR);
        } catch (NumberFormatException e) {
            return false;
        }
    }

    public static boolean isIdentifier(String value) {
        return value != null && value.length() <= 128 && IDENTIFIER.matcher(value).matches();
    }

    /// A template document; throws {@link SduiProblem#invalid} listing what is wrong.
    public void validateTemplate(JsonNode doc) {
        List<String> errors = schemaErrors(doc, "template");
        if (errors.isEmpty()) {
            JsonNode t = doc.path("template");
            for (String tree : List.of("root", "variants.compact", "variants.wide")) {
                JsonNode node = tree.equals("root") ? t.path("root") : t.path("variants").path(tree.substring(9));
                if (!node.isMissingNode()) walk(node, "template." + tree, 1, new HashSet<>(), new int[1], errors);
            }
        }
        // 2.8: every language overrides components the template has, and is a valid template itself
        if (errors.isEmpty()) {
            Map<String, String> types = templateTypes(doc);
            for (String lang : SduiLocales.languages(doc)) {
                List<String> unknown = new ArrayList<>();
                doc.path("template").path("locales").path(lang).path("components").fieldNames().forEachRemaining((id) -> {
                    if (!types.containsKey(id)) unknown.add("template.locales." + lang + ".components." + id + ": no such component");
                });
                errors.addAll(unknown);
                if (unknown.isEmpty()) {
                    try { validateTemplate(SduiLocales.resolveTemplate(doc, lang)); } catch (SduiProblem p) { errors.add("template in " + lang + ": " + p.getMessage()); }
                }
            }
        }
        if (!errors.isEmpty()) throw SduiProblem.invalid(String.join("; ", errors));
    }

    /// A value set against the template release it names.
    public void validateValues(JsonNode doc, JsonNode templateDoc) {
        List<String> errors = schemaErrors(doc, "values");
        if (errors.isEmpty()) {
            JsonNode v = doc.path("values");
            JsonNode t = templateDoc.path("template");
            String key = v.path("template").path("key").asText();
            int version = v.path("template").path("version").asInt();
            if (!key.equals(t.path("key").asText()) || version != t.path("version").asInt()) {
                errors.add("values are for template " + key + "@" + version + ", not " + t.path("key").asText() + "@" + t.path("version").asInt());
            } else {
                Map<String, String> types = templateTypes(templateDoc);
                String docVersion = doc.path("schemaVersion").asText();
                v.path("components").fields().forEachRemaining((e) -> {
                    String id = e.getKey();
                    String type = types.get(id);
                    if (type == null) {
                        errors.add("values.components." + id + ": no such component in template " + key + "@" + version);
                        return;
                    }
                    e.getValue().path("props").fieldNames().forEachRemaining((prop) -> {
                        if (!isOverridableProp(type, prop, docVersion)) errors.add("values.components." + id + ".props." + prop + ": not content of a " + type + " — the template decides it");
                    });
                    if (e.getValue().has("action") && !overrides(docVersion)) {
                        errors.add("values.components." + id + ".action: the action is decided by the template (a value set may set it from 2.6)");
                    }
                });
                // 2.8: every language sets props the page may set, on components the template has,
                // and is a valid value set (against the template in that language)
                for (String lang : SduiLocales.languages(doc)) {
                    int before = errors.size();
                    v.path("locales").path(lang).path("components").fields().forEachRemaining((e) -> {
                        String type = types.get(e.getKey());
                        String where = "values.locales." + lang + ".components." + e.getKey();
                        if (type == null) { errors.add(where + ": no such component in template " + key + "@" + version); return; }
                        e.getValue().path("props").fieldNames().forEachRemaining((prop) -> {
                            if (!isOverridableProp(type, prop, docVersion)) errors.add(where + ".props." + prop + ": not content of a " + type + " — the template decides it");
                        });
                    });
                    if (errors.size() == before) {
                        try { validateValues(SduiLocales.resolveValues(doc, lang), SduiLocales.resolveTemplate(templateDoc, lang)); }
                        catch (SduiProblem p) { errors.add("values in " + lang + ": " + p.getMessage()); }
                    }
                }
            }
        }
        if (!errors.isEmpty()) throw SduiProblem.invalid(String.join("; ", errors));
    }

    /// Every component id of a template (root and variants).
    public static Set<String> templateIds(JsonNode templateDoc) {
        return new HashSet<>(templateTypes(templateDoc).keySet());
    }

    /// Component id → component type, over the root and the variants.
    public static Map<String, String> templateTypes(JsonNode templateDoc) {
        Map<String, String> types = new HashMap<>();
        JsonNode t = templateDoc.path("template");
        collect(t.path("root"), types);
        collect(t.path("variants").path("compact"), types);
        collect(t.path("variants").path("wide"), types);
        return types;
    }

    private static void collect(JsonNode node, Map<String, String> types) {
        if (node.isMissingNode() || node.isNull()) return;
        if (node.hasNonNull("id")) types.put(node.path("id").asText(), node.path("type").asText());
        node.path("children").forEach((c) -> collect(c, types));
    }

    private List<String> schemaErrors(JsonNode doc, String kind) {
        List<String> errors = new ArrayList<>();
        if (!doc.isObject() || !doc.has(kind)) {
            errors.add("expected a " + kind + " document { schemaVersion, " + kind + " }");
            return errors;
        }
        if (!ACCEPTED_VERSIONS.contains(doc.path("schemaVersion").asText())) errors.add("schemaVersion must be one of " + new java.util.TreeSet<>(ACCEPTED_VERSIONS));
        Set<ValidationMessage> messages = schema.validate(doc);
        // oneOf reports every branch; keep the ones about the document kind
        String def = kind.equals("template") ? "templateDocument" : "valuesDocument";
        List<String> relevant = messages.stream()
            .filter((m) -> m.getSchemaLocation() == null || m.getSchemaLocation().toString().contains(def) || m.getSchemaLocation().toString().contains("/$defs/" + kind))
            .map(ValidationMessage::getMessage).distinct().sorted().collect(Collectors.toList());
        if (relevant.isEmpty() && !messages.isEmpty()) relevant = messages.stream().map(ValidationMessage::getMessage).distinct().sorted().limit(5).toList();
        errors.addAll(relevant);
        return errors;
    }

    private void walk(JsonNode node, String path, int depth, Set<String> ids, int[] count, List<String> errors) {
        if (depth > bounds.path("maxDepth").asInt(32)) { errors.add("tree depth exceeds " + bounds.path("maxDepth").asInt()); return; }
        if (++count[0] > bounds.path("maxNodes").asInt(5000)) { errors.add("node count exceeds " + bounds.path("maxNodes").asInt()); return; }
        String id = node.path("id").asText();
        if (!ids.add(id)) errors.add(path + ": duplicate component id '" + id + "'");
        Set<Integer> orders = new HashSet<>();
        int i = 0;
        for (JsonNode child : node.path("children")) {
            int order = child.path("order").asInt();
            if (!orders.add(order)) errors.add(path + ".children[" + i + "] (" + child.path("id").asText() + "): duplicate order " + order);
            walk(child, path + ".children[" + i + "]", depth + 1, ids, count, errors);
            i++;
        }
    }
}
