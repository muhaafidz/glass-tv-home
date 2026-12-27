package com.gathin.tvhome;
import org.junit.Test;
import static org.junit.Assert.*;
public class DeckNavTest {
    @Test public void landscapesUseIndependentPalettesAndFixedGeometry() {
        for (String look : new String[]{"ufuk","rimba"}) {
            assertEquals(look,Tenang.normaliseLook(look));
            assertFalse(PanelOptions.grid(look));
            assertEquals("nila",Tenang.normalisePalette(look,"nila"));
        }
        assertEquals("aprikot",Tenang.normalisePalette("ufuk","lumut"));
        assertEquals("lumut",Tenang.normalisePalette("rimba","aprikot"));
    }
    @Test public void dockSkipsGapsInBothDirections() {
        assertEquals(4,DeckNav.home(4,6,0,-1,0));
        for (int n=1;n<=4;n++) {
            assertEquals(4,DeckNav.home(n-1,6,n,1,0));
            assertEquals(n-1,DeckNav.home(4,6,n,-1,0));
        }
        assertEquals(5,DeckNav.home(4,6,0,1,0));
    }
    @Test public void dockPagesFollowLeftAndRight() {
        assertEquals(6,DeckNav.library(5,6,7,1,0));
        assertEquals(5,DeckNav.library(6,6,7,-1,0));
        assertEquals(6,DeckNav.library(6,6,7,1,0));
    }
    @Test public void forestUsesTwoColumns() {
        assertEquals(1,DeckNav.home(0,2,4,1,0));
        assertEquals(3,DeckNav.home(1,2,4,0,1));
        assertEquals(5,DeckNav.home(3,2,4,0,1));
        assertEquals(4,DeckNav.home(0,2,1,0,1));
        assertEquals(0,DeckNav.home(4,2,1,0,-1));
    }
    @Test public void sparseHomesSkipEmptyCells() {
        for (int cols : new int[]{1,3}) {
            assertEquals(-1,DeckNav.home(4,cols,0,0,-1));
            assertEquals(4,DeckNav.home(0,cols,1,0,1));
            assertEquals(0,DeckNav.home(4,cols,1,0,-1));
        }
        assertEquals(0,DeckNav.home(0,3,1,1,0));
    }
    @Test public void gridEdgesDoNotWrap() {
        assertEquals(2,DeckNav.step(2,3,8,1,0));
        assertEquals(3,DeckNav.step(3,3,8,-1,0));
    }
    @Test public void partialPagesStayReachable() {
        assertEquals(6,DeckNav.step(5,3,7,0,1));
        assertEquals(5,DeckNav.step(6,1,7,0,-1));
        assertEquals(6,DeckNav.step(6,1,7,0,1));
    }
    @Test public void petakKeepsOwnColours() {
        assertEquals("petak",Tenang.normaliseLook("petak"));
        assertEquals("ink",Tenang.normalisePalette("petak","ink"));
        assertEquals("paper",Tenang.normalisePalette("petak","biru"));
    }
}
