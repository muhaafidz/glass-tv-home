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
        shelf.pin("e");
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
        shelf.pin("b");
        shelf.move(sorted("a","b","c"),"c","a");
        assertEquals(Arrays.asList("b","c","a"),sorted("a","b","c"));
        assertEquals(Collections.singletonList("b"),shelf.pins);
    }
    @Test public void explicitPinsCanBeReordered(){
        shelf.pin("a");shelf.pin("b");
        shelf.move(sorted("a","b","c"),"a","b");
        assertEquals(Arrays.asList("a","b"),shelf.pins);
        shelf.pins.remove("a");
        assertEquals(Arrays.asList("b","a","c"),sorted("a","b","c"));
    }
    @Test public void fullShelfDropsOnlyLastPinAfterConfirmation(){
        for(String id:Arrays.asList("a","b","c","d","e"))shelf.pin(id);
        assertEquals(Arrays.asList("e","d","c","b"),shelf.pins);
        shelf.retain(new HashSet<>(Arrays.asList("b","d")));
        assertEquals(Arrays.asList("d","b"),shelf.pins);
    }
    @Test public void ambiguousLegacyPinsOnlyRestoreOrder(){
        ShelfOrder migrated=new ShelfOrder("","d,c,b,a","");
        assertTrue(migrated.pins.isEmpty());
        assertEquals(Arrays.asList("d","c","b","a"),migrated.order);
    }
}
