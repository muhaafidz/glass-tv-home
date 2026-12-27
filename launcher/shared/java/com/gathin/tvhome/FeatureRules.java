package com.gathin.tvhome;

import java.util.*;

final class FeatureRules {
    static final int ORIGINAL=0, MONO=1, LETTER=2;

    static int mode(int raw){
        return raw>=0 && raw<=2?raw:0;
    }
    static boolean quickMenu(long down,long up,boolean cancelled){
        return !cancelled && up-down>=500;
    }
    static int cacheBudget(boolean light,long heap){
        return (int)Math.max(1,Math.min((light?2:6)*1024*1024,heap/16));
    }
    static int artLimit(boolean light,boolean banner){
        return banner?(light?288:420):(light?128:192);
    }

    static boolean sameInstall(long selected,long current){
        return selected>0 && selected==current;
    }
    static boolean due(int boot,int last,boolean home,boolean setup,boolean child,boolean available){
        return boot>=0 && last>=0 && boot>last && home && setup && !child && available;
    }
    static List<String> members(List<String> visible,Set<String> saved){
        List<String> result=new ArrayList<>();
        for(String id:visible) if(saved.contains(id))result.add(id);
        return result;
    }
    static String name(String input){
        return input.replaceAll("[\\p{Cc}\\p{Cf}\\p{Zl}\\p{Zp}]","").trim();
    }
    static int icon(int global,int override){
        if(global==ORIGINAL)return ORIGINAL;
        return override>=ORIGINAL && override<=LETTER?override:global;
    }
}
