package com.gathin.tvhome.installer;

import org.junit.Test;
import static org.junit.Assert.*;

public class HomeResultTest {
    @Test public void requiresResolvedHomeComponent() {
        assertTrue(HomeResult.verified("priority=0\ncom.gathin.tvhome/.MainActivity\r\n"));
        assertTrue(HomeResult.verified("com.gathin.tvhome/com.gathin.tvhome.MainActivity"));
        assertFalse(HomeResult.verified("Success"));
        assertFalse(HomeResult.verified("Permission denied for com.gathin.tvhome/.MainActivity"));
        assertFalse(HomeResult.verified("android/.ResolverActivity"));
        assertFalse(HomeResult.verified(""));
    }
}
