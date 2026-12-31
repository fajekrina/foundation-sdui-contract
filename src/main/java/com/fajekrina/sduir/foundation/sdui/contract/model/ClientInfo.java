package com.fajekrina.sduir.foundation.sdui.contract.model;

import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public record ClientInfo(String platform, String appVersion, String spec) {
    public static final String HEADER = com.fajekrina.sduir.foundation.sdui.contract.constant.SduiHeaders.CLIENT;
    public static final Set<String> NATIVE = Set.of("android", "ios", "mpaas");
    private static final String VERSION = "[0-9]{1,9}(?:\\.[0-9]{1,9}){0,3}";
    private static final Pattern FORMAT = Pattern.compile(
            "^\\s*([a-z]+)/(" + VERSION + ")\\s*(?:;\\s*spec=(" + VERSION + "))?\\s*$");
    private static final ClientInfo UNKNOWN = new ClientInfo(null, null, null);

    public static ClientInfo parse(String header) {
        if (header == null) return UNKNOWN;
        Matcher m = FORMAT.matcher(header.toLowerCase(Locale.ROOT));
        return m.matches() ? new ClientInfo(m.group(1), m.group(2), m.group(3)) : UNKNOWN;
    }

    public boolean isNative() { return platform != null && NATIVE.contains(platform); }

    public boolean meets(String minimum) { return appVersion != null && compare(appVersion, minimum) >= 0; }

    public static int compare(String a, String b) {
        String[] x = a.split("\\.");
        String[] y = b.split("\\.");
        for (int i = 0; i < Math.max(x.length, y.length); i++) {
            long p = i < x.length ? Long.parseLong(x[i]) : 0;
            long q = i < y.length ? Long.parseLong(y[i]) : 0;
            if (p != q) return Long.compare(p, q);
        }
        return 0;
    }

    public static boolean isVersion(String v) { return v != null && v.matches("^[0-9]{1,9}(\\.[0-9]{1,9}){0,3}$"); }
}
