package com.gathin.tvhome;

/** Home reserves its last two slots for the library and settings. Library pages hold six apps. */
final class DeckNav {
    static final int SIZE = 6;
    static int page(int at,int count,int direction) {
        if(count<=0)return -1;
        int current=at/SIZE;
        int target=current+direction;
        if(target<0 || target>(count-1)/SIZE)return at;
        return Math.min(count-1,target*SIZE+at%SIZE);
    }

    static int home(int at, int columns, int apps, int dx, int dy) {
        if (columns==6 && dx!=0) {
            if (at==4 && dx<0) return apps==0?4:Math.min(3,apps-1);
            if (at<4 && dx>0 && at+1>=apps) return 4;
        }
        int next=step(at,columns,SIZE,dx,dy);
        if (next>=4 || next<apps) return next;
        if (dy<0) return apps-1;
        return dy>0 ? 4 : at;
    }

    static int library(int at,int columns,int count,int dx,int dy) {
        if (columns==6 && dx!=0) return Math.max(0,Math.min(count-1,at+dx));
        return step(at,columns,count,dx,dy);
    }

    static int step(int at, int columns, int count, int dx, int dy) {
        if (count <= 0) return -1;
        int row = at / columns;
        if (dx != 0) {
            int to = at + dx;
            return to < 0 || to >= count || to / columns != row ? at : to;
        }
        if (row + dy < 0 || (row + dy) * columns >= count) return at;
        return Math.min(count - 1, at + dy * columns);
    }
}
