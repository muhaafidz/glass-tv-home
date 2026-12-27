package com.gathin.tvhome;

import org.junit.Test;
import static org.junit.Assert.*;

public class PanelOptionsTest {
    @Test public void columnsOnlyApplyToGridLayouts() {
        assertFalse(PanelOptions.grid("lautan"));
        assertFalse(PanelOptions.grid("petak"));
        assertTrue(PanelOptions.grid("tenang"));
        assertTrue(PanelOptions.grid("sorot"));
    }
    @Test public void morningRuleRequiresTenangAuto() {
        assertTrue(PanelOptions.morning("tenang", "auto"));
        assertFalse(PanelOptions.morning("tenang", "malam"));
        assertFalse(PanelOptions.morning("lautan", "auto"));
        assertFalse(PanelOptions.morning("sorot", "auto"));
    }
    @Test public void reducedMotionPreservesPhotoChoice() {
        assertArrayEquals(new String[]{"still", "photos"}, PanelOptions.backgrounds(false));
        assertEquals("still", PanelOptions.background("moving", false));
        assertEquals("photos", PanelOptions.background("photos", false));
        assertEquals("moving", PanelOptions.background("moving", true));
        assertArrayEquals(new String[]{"moving", "still", "photos"}, PanelOptions.backgrounds(true));
    }
}
