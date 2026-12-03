package com.fajekrina.sduir.foundation.sdui.contract.constant;

/// The spec versions of this contract.
public final class SduiSpec {
    private SduiSpec() {}

    /// the version this backend writes (envelopes); documents of any version it knows are accepted
    public static final String SCHEMA_VERSION = "2.8";
    /// 2.1 – 2.3 are additive (2.1: `text.align`, `text.markup`; 2.2: layout fill / overlap,
    /// outline, per-side padding, shadow, pin, button icons and choices; 2.3: screen `state`, the
    /// state-bound props `visibleWhen` / `disabledWhen` / `maskedWhen`, `transition`, `toggle` —
    /// their shape is checked by the schema; 2.4: the interactive bar chart — `selectState`, `initialSelection`,
    /// `selectedColor`, `tip`; 2.5: the same on every chart kind; 2.6: a value set may override any prop and the action,
    /// `list.items` may be an array, a navigate / openURL target may be one {{token}}; 2.7: per-corner radii and a vstack child's
    /// `overlap`; 2.8: `language` and `locales` on a template and a value set, {@link com.fajekrina.sduir.foundation.sdui.contract.rule.SduiLocales}), so an older 2.x document
    /// is a valid 2.8 document
    public static final java.util.Set<String> ACCEPTED_VERSIONS = java.util.Set.of("2.0", "2.1", "2.2", "2.3", "2.4", "2.5", "2.6", "2.7", "2.8");
    /// the first minor whose value sets may override any prop and the action
    public static final int OVERRIDES_SINCE_MINOR = 6;
}
