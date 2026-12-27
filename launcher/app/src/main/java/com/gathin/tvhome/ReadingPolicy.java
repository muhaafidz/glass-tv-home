package com.gathin.tvhome;

final class ReadingPolicy {
    static boolean weather(double temp,int code) {
        return Double.isFinite(temp) && temp>=-100 && temp<=70 && code>=0 && code<=99;
    }
    static boolean fresh(long stamp,long now,long interval){
        return stamp>0 && stamp<=now && now-stamp<interval;
    }
    static String stamp(long at){
        return new java.text.SimpleDateFormat("dd MMM HH:mm",java.util.Locale.getDefault()).format(new java.util.Date(at));
    }
}
