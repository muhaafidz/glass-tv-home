package com.gathin.tvhome;

/** Snapshot for one bind, including previews with no backing preferences. */
final class ShortcutStyle {
    static final int DEFAULT=0, BANNERS=1, ICONS=2;
    static final ShortcutStyle ORIGINAL=new ShortcutStyle(4,DEFAULT,true,false);
    final int capacity, presentation;
    final boolean stars, glow;

    ShortcutStyle(int capacity,int presentation,boolean stars,boolean glow){
        this.capacity=capacity;
        this.presentation=presentation;
        this.stars=stars;
        this.glow=glow;
    }
}
