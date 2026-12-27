package com.gathin.tvhome;

import java.util.*;
import org.junit.Test;
import static org.junit.Assert.*;

public class FeatureRulesTest {
    @Test public void graphicsBudgetsNeverExceedHeapFraction(){
        for(int heap:new int[]{16,32,64,128,256,512}){
            long bytes=heap*1024L*1024;
            assertEquals(Math.min(2*1024*1024,bytes/16),FeatureRules.cacheBudget(true,bytes));
            assertEquals(Math.min(6*1024*1024,bytes/16),FeatureRules.cacheBudget(false,bytes));
        }
        assertEquals(288,FeatureRules.artLimit(true,true));
        assertEquals(128,FeatureRules.artLimit(true,false));
        assertEquals(420,FeatureRules.artLimit(false,true));
        assertEquals(192,FeatureRules.artLimit(false,false));
    }
    @Test public void longMenuOnlyOnCompletedHold(){
        assertFalse(FeatureRules.quickMenu(100,599,false));
        assertTrue(FeatureRules.quickMenu(100,600,false));
        assertFalse(FeatureRules.quickMenu(100,700,true));
        assertFalse(FeatureRules.quickMenu(600,100,false));
    }
    @Test public void invalidPreferencesFallBackToDefault(){
        for(int raw:new int[]{-1,3,15,Integer.MAX_VALUE})assertEquals(0,FeatureRules.mode(raw));
        for(int raw=0;raw<3;raw++)assertEquals(raw,FeatureRules.mode(raw));
    }
    @Test public void allSharedStylesRespectGraphicsAndReachability(){
        int checks=0;
        for(String look:DeckStyle.LOOKS)for(String palette:DeckStyle.colors(look))
        for(String layout:DeckStyle.signature(look)?new String[]{"auto","columns","grid","dock"}:new String[]{"auto"}){
            DeckStyle theme=new DeckStyle(look,palette,layout);
            int cols=theme.sea?1:theme.dock?6:theme.forest?2:3;
            for(int capacity:new int[]{4,6,8,12})for(int mode=0;mode<=2;mode++)
            for(int flags=0;flags<16;flags++){
                boolean stars=(flags&1)!=0,glow=(flags&2)!=0,tint=(flags&4)!=0,low=(flags&8)!=0;
                ShortcutStyle style=new ShortcutStyle(capacity,mode,stars,glow,tint,low);
                assertEquals(glow&&!low,style.glow);
                assertEquals(tint&&!low,style.adaptive);
                assertEquals(stars,style.stars);
                assertEquals(mode,style.presentation);
                int last=DeckNav.homePosition(style.capacity-1);
                int page=DeckNav.lastPage(style.capacity);
                assertEquals(page,last/6*6);
                assertEquals(last,DeckNav.shortcuts(last,cols,capacity,0,0));
                checks++;
            }
        }
        assertEquals(19200,checks);
    }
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
