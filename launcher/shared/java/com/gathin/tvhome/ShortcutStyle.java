package com.gathin.tvhome;

/** Snapshot for one bind, including previews with no backing preferences. */
final class ShortcutStyle {
    static final int DEFAULT=0, BANNERS=1, ICONS=2;
    static final ShortcutStyle ORIGINAL=new ShortcutStyle(4,DEFAULT,true,false);
    final int capacity, presentation;
    final boolean stars, glow, adaptive, light;

    ShortcutStyle(int capacity,int presentation,boolean stars,boolean glow){
        this(capacity,presentation,stars,glow,false,false);
    }

    ShortcutStyle(int capacity,int presentation,boolean stars,boolean glow,boolean adaptive,boolean light){
        this.capacity=capacity;
        this.light=light;
        this.adaptive=adaptive && !light;
        this.presentation=presentation;
        this.stars=stars;
        this.glow=glow && !light;
    }
}
