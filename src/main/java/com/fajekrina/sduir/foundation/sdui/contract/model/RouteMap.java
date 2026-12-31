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

public final class RouteMap {
    private static final Pattern PLACEHOLDER = Pattern.compile("\\{(\\w+)}");
    private final Map<SduiOperation, String> paths;

    private RouteMap(Map<SduiOperation, String> paths) { this.paths = paths; }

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

    public RouteMap require(Collection<SduiOperation> needed) {
        List<String> missing = needed.stream().filter((o) -> !paths.containsKey(o)).map(SduiOperation::key).toList();
        if (!missing.isEmpty()) throw new IllegalArgumentException("routes: no path for " + String.join(", ", missing));
        return this;
    }

    public boolean has(SduiOperation op) { return paths.containsKey(op); }

    public String template(SduiOperation op) {
        String path = paths.get(op);
        if (path == null) throw new IllegalArgumentException("routes: no path for " + op.key());
        return path;
    }

    public String path(SduiOperation op, Map<String, ?> values) {
        Matcher m = PLACEHOLDER.matcher(template(op));
        StringBuilder out = new StringBuilder();
        while (m.find()) {
            Object value = values.get(m.group(1));
            if (value == null) throw new IllegalArgumentException(op.key() + ": no value for {" + m.group(1) + "}");
            String encoded = URLEncoder.encode(String.valueOf(value), StandardCharsets.UTF_8).replace("+", "%20");
            m.appendReplacement(out, Matcher.quoteReplacement(encoded));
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
        return names.isEmpty()
                ? "no placeholder"
                : String.join(", ", names.stream().map((n) -> "{" + n + "}").toList());
    }
}
