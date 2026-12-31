package com.fajekrina.sduir.foundation.sdui.contract.constant;

public final class SduiSpec {
    private SduiSpec() {}

    public static final String SCHEMA_VERSION = "2.8";
    public static final java.util.Set<String> ACCEPTED_VERSIONS = java.util.Set.of(
            "2.0", "2.1", "2.2", "2.3", "2.4", "2.5", "2.6", "2.7", "2.8");
    public static final int OVERRIDES_SINCE_MINOR = 6;
}
