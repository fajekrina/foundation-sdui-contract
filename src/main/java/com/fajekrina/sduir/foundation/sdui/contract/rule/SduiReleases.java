package com.fajekrina.sduir.foundation.sdui.contract.rule;

import com.fajekrina.sduir.foundation.sdui.contract.model.ClientInfo;

import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.Supplier;

/// Which release of a page an app gets (`X-Sdui-Client`, {@link ClientInfo}). A native app builds
/// every template itself, so it can show a page release only when its version carries that
/// release's template release: the minimum app version recorded per platform for it. A browser
/// (or an app that does not say) gets the live release.
///
/// When a native app's version does not carry the live release, the {@link Fallback} decides:
/// `NO_CONTENT` — nothing (the app shows its own screen, HTTP 204); `PREVIOUS_RELEASE` — the
/// newest older release of the page whose template it carries, else nothing.
public final class SduiReleases {
    private SduiReleases() {}

    /// what a native app gets when its version does not carry the live release
    public enum Fallback {
        NO_CONTENT, PREVIOUS_RELEASE;

        /// `no-content` | `previous-release` (the configuration spelling)
        public static Fallback parse(String value) {
            if ("no-content".equals(value)) return NO_CONTENT;
            if ("previous-release".equals(value)) return PREVIOUS_RELEASE;
            throw new IllegalArgumentException("sdui.delivery.fallback: no-content | previous-release");
        }

        /// the configuration spelling
        public String spelling() { return name().toLowerCase(Locale.ROOT).replace('_', '-'); }
    }

    /// Whether `client` can show a release whose template release needs app version `minimum` on
    /// the client's platform (null: no version of that platform carries it).
    public static boolean carries(ClientInfo client, String minimum) {
        if (!client.isNative()) return true;
        return minimum != null && client.meets(minimum);
    }

    /// The release `client` gets: `live`, or — with `PREVIOUS_RELEASE` — the first of `older`
    /// (newest first; asked for only when needed) it carries; empty for nothing (HTTP 204).
    /// `minimum` answers a release's minimum app version on the client's platform, or null.
    public static <R> Optional<R> choose(ClientInfo client, R live, Supplier<List<R>> older, Function<R, String> minimum, Fallback fallback) {
        if (!client.isNative() || carries(client, minimum.apply(live))) return Optional.of(live);
        if (fallback == Fallback.PREVIOUS_RELEASE) {
            for (R release : older.get()) if (carries(client, minimum.apply(release))) return Optional.of(release);
        }
        return Optional.empty();
    }
}
