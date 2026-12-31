package com.fajekrina.sduir.foundation.sdui.contract.rule;

import com.fajekrina.sduir.foundation.sdui.contract.model.ClientInfo;

import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.Supplier;

public final class SduiReleases {
    private SduiReleases() {}

    public enum Fallback {
        NO_CONTENT, PREVIOUS_RELEASE;

        public static Fallback parse(String value) {
            if ("no-content".equals(value)) return NO_CONTENT;
            if ("previous-release".equals(value)) return PREVIOUS_RELEASE;
            throw new IllegalArgumentException("sdui.delivery.fallback: no-content | previous-release");
        }

        public String spelling() { return name().toLowerCase(Locale.ROOT).replace('_', '-'); }
    }

    public static boolean carries(ClientInfo client, String minimum) {
        if (!client.isNative()) return true;
        return minimum != null && client.meets(minimum);
    }

    public static <R> Optional<R> choose(ClientInfo client, R live, Supplier<List<R>> older,
            Function<R, String> minimum, Fallback fallback) {
        if (!client.isNative() || carries(client, minimum.apply(live))) return Optional.of(live);
        if (fallback == Fallback.PREVIOUS_RELEASE) {
            for (R release : older.get()) if (carries(client, minimum.apply(release))) return Optional.of(release);
        }
        return Optional.empty();
    }
}
