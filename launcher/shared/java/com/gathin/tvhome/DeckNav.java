package com.gathin.tvhome;

/** Home reserves its last two slots for the library and settings. Library pages hold six apps. */
final class DeckNav {
    static final int SIZE = 6;
    static int home(int at, int columns, int apps, int dx, int dy) {
        int next=step(at,columns,SIZE,dx,dy);
        if (next>=4 || next<apps) return next;
        if (dy<0) return apps-1;
        return dy>0 ? 4 : at;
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
