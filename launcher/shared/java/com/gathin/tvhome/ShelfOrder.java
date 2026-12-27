package com.gathin.tvhome;

import java.util.*;

/** Explicit favourites are independent of the automatically filled Home slots. */
final class ShelfOrder {
    static final int LIMIT=4;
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
    void retain(Set<String> installed) {
        pins.retainAll(installed);
        order.retainAll(installed);
        hidden.retainAll(installed);
    }
    void pin(String id) {
        pins.remove(id);
        pins.add(0,id);
        if(pins.size()>LIMIT) pins.remove(LIMIT);
    }
    void move(List<String> visible,String id,String target) {
        if(id.equals(target) || !visible.contains(id) || !visible.contains(target)) return;
        List<String> group=new ArrayList<>();
        boolean pinned=pins.contains(id);
        for(String key:visible) if(pins.contains(key)==pinned) group.add(key);
        if(!group.contains(target)) return;
        int to=group.indexOf(target);
        group.remove(id);
        group.add(to,id);
        List<String> store=pinned?pins:order;
        store.removeAll(group);
        store.addAll(0,group);
    }
    <T> void apply(List<T> apps,java.util.function.Function<T,String> id) {
        apps.removeIf(a->hidden.contains(id.apply(a)));
        Map<String,Integer> rank=new HashMap<>();
        for(String key:pins) rank.putIfAbsent(key,rank.size());
        for(String key:order) rank.putIfAbsent(key,rank.size());
        apps.sort(Comparator.comparingInt(a->rank.getOrDefault(id.apply(a),Integer.MAX_VALUE)));
    }
}
