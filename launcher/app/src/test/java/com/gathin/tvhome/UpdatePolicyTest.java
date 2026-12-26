package com.gathin.tvhome;

import org.junit.Test;
import static org.junit.Assert.*;

public class UpdatePolicyTest {
    @Test public void checksOnlyCanonicalSources() {
        assertTrue(UpdatePolicy.allowedUrl(UpdatePolicy.APK));
        assertTrue(UpdatePolicy.allowedUrl("https://github.com/muhaafidz/glass-tv-home/raw/main/release/glass-tv-home.apk"));
        assertFalse(UpdatePolicy.allowedUrl(UpdatePolicy.APK.replace("https:", "http:")));
        assertFalse(UpdatePolicy.allowedUrl(UpdatePolicy.APK + "?other"));
        assertFalse(UpdatePolicy.allowedUrl(null));
    }

    @Test public void enforcesCooldownAndRecoversFromClockChanges() {
        long now = 100000000L;
        assertTrue(UpdatePolicy.due(now, 0, 0));
        assertFalse(UpdatePolicy.due(now, now - 43199999, 0));
        assertTrue(UpdatePolicy.due(now, now - 43200000, now - 900000));
        assertFalse(UpdatePolicy.due(now, 0, now - 899999));
        assertTrue(UpdatePolicy.due(now, now + 100, now + 100));
    }

    @Test public void requiresAdvertisedUpgradeAndSameIdentity() {
        String[] key = {"a"};
        assertTrue(UpdatePolicy.accepts("app", "app", 70, 71, 71, key, new String[]{"a"}));
        assertFalse(UpdatePolicy.accepts("app", "other", 70, 71, 71, key, key));
        assertFalse(UpdatePolicy.accepts("app", "app", 70, 70, 70, key, key));
        assertFalse(UpdatePolicy.accepts("app", "app", 70, 69, 69, key, key));
        assertFalse(UpdatePolicy.accepts("app", "app", 70, 71, 72, key, key));
        assertFalse(UpdatePolicy.accepts("app", "app", 70, 71, 71, key, new String[]{"b"}));
        assertFalse(UpdatePolicy.accepts("app", "app", 70, 71, 71, null, null));
        assertFalse(UpdatePolicy.accepts("app", "app", 70, 71, 71, new String[0], new String[0]));
    }
}
