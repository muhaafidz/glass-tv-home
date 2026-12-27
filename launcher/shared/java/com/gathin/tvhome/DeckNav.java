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

    // Virtual Home positions include two permanent controls after each four shortcuts.
    static int homePosition(int index){return index/4*SIZE+index%4;}
    static int lastPage(int count){return Math.max(0,count-1)/4*SIZE;}
    static int shortcutPage(int at,int count,int direction){
        int start=at/SIZE*SIZE+direction*SIZE;
        if(start<0 || start>lastPage(count))return at;
        int slot=at%SIZE;
        return start+(slot>=4?slot:Math.min(slot,count-1-start/SIZE*4));
    }
    static int shortcuts(int at,int columns,int count,int dx,int dy){
        if(count<=0)return 5;
        int slot=at%SIZE,start=at-slot;
        int visible=Math.min(4,count-start/SIZE*4);
        if(columns==SIZE){
            if(dx>0 && slot==3 && start<lastPage(count))return start+SIZE;
            if(dx<0 && slot==0 && start>0)return start-SIZE+3;
            if(dy>0 && slot<4)return start+4;
        }else{
            if(dy>0 && slot+columns>=SIZE && start<lastPage(count)){
                int remaining=count-(start/SIZE+1)*4;
                return start+SIZE+Math.min(slot%columns,remaining-1);
            }
            if(dy<0 && slot<columns && start>0)return start-columns+slot;
        }
        return start+home(slot,columns,visible,dx,dy);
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
