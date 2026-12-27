package com.gathin.tvhome;

import java.util.*;

/** Explicit favourites are independent of the automatically filled Home slots. */
final class ShelfOrder {
    private int capacity=4;
    int capacity(){return capacity;}
    void capacity(int value){
        capacity=value==6 || value==8 || value==12?value:4;
    }
    final List<String> pins, order, hidden;
    ShelfOrder(String pinned,String arranged,String excluded) {
        pins=parse(pinned);
        order=parse(arranged);
        hidden=parse(excluded);
    }
    private static List<String> parse(String s) {
        Set<String> values=new LinkedHashSet<>(Arrays.asList(s.split("[,\n]")));
        values.remove("");
        return new ArrayList<>(values);
    }
    // A query is only a snapshot. Dormant choices survive updates and profile restrictions.
    private final Set<String> active=new LinkedHashSet<>();
    boolean pinned(String key){return active.contains(key);}
    String replacement(){
        return active.size()<capacity?null:new ArrayList<>(active).get(capacity-1);
    }
    void pinVisible(String key){
        String last=replacement();
        if(last!=null)pins.remove(last);
        pins.remove(key);
        pins.add(0,key);
    }
    void move(List<String> visible,String id,String target) {
        if(id.equals(target) || !visible.contains(id) || !visible.contains(target)) return;
        List<String> group=new ArrayList<>();
        boolean pinned=pinned(id);
        for(String key:visible) if(pinned(key)==pinned) group.add(key);
        if(!group.contains(target)) return;
        int to=group.indexOf(target);
        group.remove(id);
        group.add(to,id);
        List<String> store=pinned?pins:order;
        store.removeAll(new HashSet<>(group));
        store.addAll(0,group);
    }
    <T> void apply(List<T> apps,java.util.function.Function<T,String> id) {
        if(!hidden.isEmpty()){
            Set<String> excluded=new HashSet<>(hidden);
            apps.removeIf(a->excluded.contains(id.apply(a)));
        }
        Map<String,Integer> rank=new HashMap<>();
        Set<String> visible=new HashSet<>();
        for(T item:apps)visible.add(id.apply(item));
        active.clear();
        for(String key:pins)if(visible.contains(key) && active.size()<capacity){
            active.add(key);
            rank.putIfAbsent(key,rank.size());
        }
        for(String key:order) rank.putIfAbsent(key,rank.size());
        apps.sort(Comparator.comparingInt(a->rank.getOrDefault(id.apply(a),Integer.MAX_VALUE)));
    }
}
