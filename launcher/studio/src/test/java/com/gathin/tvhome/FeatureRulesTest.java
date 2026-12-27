package com.gathin.tvhome;

import java.util.*;
import org.junit.Test;
import static org.junit.Assert.*;

public class FeatureRulesTest {
    @Test public void launchOncePerNewBoot(){
        assertTrue(FeatureRules.due(6,5,true,true,false,true));
        assertFalse(FeatureRules.due(6,6,true,true,false,true));
        assertFalse(FeatureRules.due(5,6,true,true,false,true));
    }
    @Test public void unavailableCounterFailsClosed(){
        assertFalse(FeatureRules.due(5,-1,true,true,false,true));
        assertFalse(FeatureRules.due(-1,5,true,true,false,true));
    }
    @Test public void requireHomeSetupVisibleAndNoChildMode(){
        assertFalse(FeatureRules.due(6,5,false,true,false,true));
        assertFalse(FeatureRules.due(6,5,true,false,false,true));
        assertFalse(FeatureRules.due(6,5,true,true,true,true));
        assertFalse(FeatureRules.due(6,5,true,true,false,false));
    }
    @Test public void foldersFollowVisibleOrderWithoutForgettingHiddenApps(){
        Set<String> saved=new HashSet<>(Arrays.asList("a","hidden","b"));
        assertEquals(Arrays.asList("b","a"),FeatureRules.members(Arrays.asList("b","c","a"),saved));
        assertTrue(saved.contains("hidden"));
    }
    @Test public void cleanFolderNames(){
        assertEquals("TV",FeatureRules.name("  \u202eT\nV   "));
        assertEquals("",FeatureRules.name(" \t\n "));
    }
    @Test public void originalDisablesOverrides(){
        assertEquals(0,FeatureRules.icon(0,2));
        assertEquals(0,FeatureRules.icon(2,0));
        assertEquals(2,FeatureRules.icon(1,2));
        assertEquals(1,FeatureRules.icon(1,-1));
        assertEquals(2,FeatureRules.icon(2,999));
    }
}
