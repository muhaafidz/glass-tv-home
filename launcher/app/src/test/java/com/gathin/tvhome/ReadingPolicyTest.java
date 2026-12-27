package com.gathin.tvhome;
import static org.junit.Assert.*;
import org.junit.Test;

public class ReadingPolicyTest {
    @Test public void invalidReadingsNeverBecomeFresh(){
        assertFalse(ReadingPolicy.weather(Double.NaN,2));
        assertFalse(ReadingPolicy.weather(Double.POSITIVE_INFINITY,2));
        assertFalse(ReadingPolicy.weather(29,-1));
        assertTrue(ReadingPolicy.weather(0,0));
        assertTrue(ReadingPolicy.weather(-5,71));
    }
    @Test public void clocksAndCacheExpiry(){
        assertFalse(ReadingPolicy.fresh(0,100,200));
        assertFalse(ReadingPolicy.fresh(101,100,200));
        assertFalse(ReadingPolicy.fresh(99,100,1));
        assertTrue(ReadingPolicy.fresh(99,100,2));
    }
    @Test public void independentObservationTimes(){
        assertTrue(ReadingPolicy.fresh(20,22,10));
        assertFalse(ReadingPolicy.fresh(10,22,10));
    }
}
