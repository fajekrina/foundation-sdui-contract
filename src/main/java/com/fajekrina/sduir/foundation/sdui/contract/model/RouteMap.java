package com.fajekrina.sduir.foundation.sdui.contract.model;

import com.fajekrina.sduir.foundation.sdui.contract.constant.SduiOperation;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/// A channel's paths of the SDUI operations it serves — `{ "screen": "/client/screens/{space}/{key}", … }`,
/// keyed by {@link SduiOperation#key()}. There is no default: a channel names every path itself
/// and gives the same map to its apps and to the server conformance kit. A path is a same-origin
/// path or an absolute URL that carries exactly its operation's placeholders.
public final class RouteMap {
    private static final Pattern PLACEHOLDER = Pattern.compile("\\{(\\w+)}");
    private final Map<SduiOperation, String> paths;

    private RouteMap(Map<SduiOperation, String> paths) { this.paths = paths; }

    /// The map of `routes` (operation key → path); throws `IllegalArgumentException` listing every
    /// unknown operation and every path without exactly its placeholders.
    public static RouteMap of(Map<String, String> routes) {
        Map<SduiOperation, String> out = new LinkedHashMap<>();
        List<String> wrong = new ArrayList<>();
        routes.forEach((key, path) -> {
            SduiOperation op = SduiOperation.byKey(key);
            if (op == null) wrong.add(key + ": no such operation");
            else if (!fits(op, path)) wrong.add(key + ": a path with " + braces(op.placeholders()));
            else out.put(op, path);
        });
        if (!wrong.isEmpty()) throw new IllegalArgumentException("routes: " + String.join("; ", wrong));
        return new RouteMap(out);
    }

    /// Throws `IllegalArgumentException` naming every operation of `needed` the map has no path for.
    public RouteMap require(Collection<SduiOperation> needed) {
        List<String> missing = needed.stream().filter((o) -> !paths.containsKey(o)).map(SduiOperation::key).toList();
        if (!missing.isEmpty()) throw new IllegalArgumentException("routes: no path for " + String.join(", ", missing));
        return this;
    }

    public boolean has(SduiOperation op) { return paths.containsKey(op); }

    /// the path as the channel wrote it (with its placeholders)
    public String template(SduiOperation op) {
        String path = paths.get(op);
        if (path == null) throw new IllegalArgumentException("routes: no path for " + op.key());
        return path;
    }

    /// The path of `op` with each placeholder replaced by its value, percent-encoded.
    public String path(SduiOperation op, Map<String, ?> values) {
        Matcher m = PLACEHOLDER.matcher(template(op));
        StringBuilder out = new StringBuilder();
        while (m.find()) {
            Object value = values.get(m.group(1));
            if (value == null) throw new IllegalArgumentException(op.key() + ": no value for {" + m.group(1) + "}");
            m.appendReplacement(out, Matcher.quoteReplacement(URLEncoder.encode(String.valueOf(value), StandardCharsets.UTF_8).replace("+", "%20")));
        }
        m.appendTail(out);
        return out.toString();
    }

    private static boolean fits(SduiOperation op, String path) {
        if (path == null || path.isBlank()) return false;
        List<String> names = new ArrayList<>();
        Matcher m = PLACEHOLDER.matcher(path);
        while (m.find()) names.add(m.group(1));
        return names.size() == op.placeholders().size() && names.containsAll(op.placeholders());
    }

    private static String braces(List<String> names) {
        return names.isEmpty() ? "no placeholder" : String.join(", ", names.stream().map((n) -> "{" + n + "}").toList());
    }
}
