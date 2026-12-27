package com.gathin.tvhome;
import org.junit.Test;
import static org.junit.Assert.*;
import java.util.*;

public class ShelfOrderTest {
    private final ShelfOrder shelf=new ShelfOrder("","","");
    private List<String> sorted(String... ids){
        List<String> data=new ArrayList<>(Arrays.asList(ids));
        shelf.apply(data,x->x);
        return data;
    }
    @Test public void pinNeverCapturesSuggestions(){
        shelf.pinVisible("e");
        assertEquals(Arrays.asList("e","a","b","c","d"),sorted("a","b","c","d","e"));
        assertEquals(Collections.singletonList("e"),shelf.pins);
        assertEquals(Arrays.asList("e","A","a","b"),sorted("A","a","b","e"));
    }
    @Test public void hideAndRestoreKeepManualOrder(){
        shelf.move(sorted("a","b","c"),"c","a");
        shelf.hidden.add("b");
        assertEquals(Arrays.asList("c","a"),sorted("a","b","c"));
        shelf.hidden.clear();
        assertEquals(Arrays.asList("c","a","b"),sorted("a","b","c"));
    }
    @Test public void movingOtherAppsNeverPinsThem(){
        shelf.pinVisible("b");
        shelf.move(sorted("a","b","c"),"c","a");
        assertEquals(Arrays.asList("b","c","a"),sorted("a","b","c"));
        assertEquals(Collections.singletonList("b"),shelf.pins);
    }
    @Test public void explicitPinsCanBeReordered(){
        shelf.pinVisible("a");shelf.pinVisible("b");
        shelf.move(sorted("a","b","c"),"a","b");
        assertEquals(Arrays.asList("a","b"),shelf.pins);
        shelf.pins.remove("a");
        assertEquals(Arrays.asList("b","a","c"),sorted("a","b","c"));
    }
    @Test public void fullShelfDropsOnlyLastPinAfterConfirmation(){
        for(String id:Arrays.asList("a","b","c","d","e")){
            sorted("a","b","c","d","e");
            shelf.pinVisible(id);
        }
        assertEquals(Arrays.asList("e","d","c","b"),shelf.pins);
        assertEquals(Arrays.asList("d","b"),sorted("b","d"));
        assertEquals(Arrays.asList("e","d","c","b"),shelf.pins);
    }
    @Test public void ambiguousLegacyPinsOnlyRestoreOrder(){
        ShelfOrder migrated=new ShelfOrder("","d,c,b,a","");
        assertTrue(migrated.pins.isEmpty());
        assertEquals(Arrays.asList("d","c","b","a"),migrated.order);
    }

    @Test public void partialCatalogDoesNotForgetChoices(){
        shelf.pinVisible("a");
        shelf.order.addAll(Arrays.asList("b","a","c"));
        shelf.hidden.add("c");
        assertEquals(Arrays.asList("b","d"),sorted("b","d"));
        assertNull(shelf.replacement());
        assertEquals(Arrays.asList("a","b","d"),sorted("d","c","b","a"));
        assertTrue(shelf.pinned("a"));
        assertEquals(Arrays.asList("b","a","c"),shelf.order);
    }
    @Test public void missingPinDoesNotEvictAnotherVisiblePin(){
        shelf.pins.addAll(Arrays.asList("gone","a","b","c"));
        sorted("a","b","c","d");
        assertNull(shelf.replacement());
        shelf.pinVisible("d");
        assertEquals(Arrays.asList("d","a","b","c"),sorted("a","b","c","d"));
        assertEquals("c",shelf.replacement());
        sorted("gone","a","b","c","d");
        assertTrue(shelf.pinned("gone"));
        assertFalse(shelf.pinned("c"));
        sorted("a","b","c","d");
        assertTrue(shelf.pinned("c"));
    }
    @Test public void reinstallAndLegacySelectionsRequireConsent(){
        assertTrue(FeatureRules.sameInstall(40,40));
        assertFalse(FeatureRules.sameInstall(40,80));
        assertFalse(FeatureRules.sameInstall(-1,40));
        assertFalse(FeatureRules.sameInstall(-1,-1));
    }

    @Test public void smallerCapacityKeepsDormantFavourites(){
        ShelfOrder model=new ShelfOrder("a,b,c,d,e,f,g,h,i,j,k,l","","");
        List<String> apps=new ArrayList<>(model.pins);
        for(int capacity:new int[]{4,6,8,12,4,12}){
            model.capacity(capacity);
            model.apply(apps,k->k);
            assertEquals(apps.get(capacity-1),model.replacement());
            for(int i=0;i<12;i++)assertEquals(i<capacity,model.pinned(apps.get(i)));
        }
        model.capacity(6);
        model.apply(apps,k->k);
        model.pinVisible("z");
        assertFalse(model.pins.contains("f"));
        assertTrue(model.pins.contains("g"));
        assertEquals(12,model.pins.size());
        model.capacity(0);
        assertEquals(4,model.capacity());
    }

    @Test public void largeCatalogKeepsPinsHiddenAppsAndManualOrder(){
        ShelfOrder shelf=new ShelfOrder("app8999,app9998","app7000,app3000","");
        java.util.List<String> apps=new java.util.ArrayList<>();
        for(int i=0;i<10000;i++){
            apps.add("app"+i);
            if(i%2==1 && i!=8999)shelf.hidden.add("app"+i);
        }
        shelf.apply(apps,x->x);
        assertEquals(5001,apps.size());
        assertEquals("app8999",apps.get(0));
        assertEquals("app9998",apps.get(1));
        assertEquals("app7000",apps.get(2));
        shelf.move(apps,"app9996","app7000");
        apps.add("new");
        shelf.apply(apps,x->x);
        assertEquals("app9996",apps.get(2));
        assertEquals("new",apps.get(5001));
        assertEquals(apps.size(),new java.util.HashSet<>(apps).size());
    }
}
