package com.gathin.tvhome;

import java.util.Arrays;

/** Only accept the published launcher. Fetch directly, without following repository redirects. */
final class UpdatePolicy {
    static final String APK = "https://raw.githubusercontent.com/muhaafidz/glass-tv-home/main/release/glass-tv-home.apk";
    static final int MAX_BYTES = 16 * 1024 * 1024;

    static boolean allowedUrl(String url) {
        return APK.equals(url) || "https://github.com/muhaafidz/glass-tv-home/raw/main/release/glass-tv-home.apk".equals(url);
    }

    static boolean due(long now, long lastSuccess, long lastAttempt) {
        return elapsed(now, lastSuccess, 12 * 3600000L) && elapsed(now, lastAttempt, 900000L);
    }

    private static boolean elapsed(long now, long then, long interval) {
        return then <= 0 || then > now || now - then >= interval;
    }

    static boolean accepts(String installed, String archive, long current, long candidate,
                           int advertised, Object[] trusted, Object[] signers) {
        return installed.equals(archive) && candidate == advertised && candidate > current
                && trusted != null && trusted.length > 0 && Arrays.equals(trusted, signers);
    }
}
