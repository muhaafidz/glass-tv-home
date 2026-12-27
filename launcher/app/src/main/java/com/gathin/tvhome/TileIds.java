package com.gathin.tvhome;

import java.util.HashMap;
import java.util.Map;

/** One ID per component for this adapter's lifetime, including after sorting or filtering. */
final class TileIds {
    private final Map<String,Long> ids=new HashMap<>();
    long id(String key){
        Long known=ids.get(key);
        if(known!=null)return known;
        long next=ids.size();
        ids.put(key,next);
        return next;
    }
}
