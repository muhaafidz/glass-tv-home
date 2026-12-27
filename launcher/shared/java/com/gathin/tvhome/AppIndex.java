package com.gathin.tvhome;

import java.text.Collator;
import java.util.*;

/** Snapshot visible activity IDs so an install while the picker is open cannot retarget a choice. */
final class AppIndex {
    final Map<String,String> labels=new LinkedHashMap<>();
    final SortedMap<String,List<String>> groups;
    private final Locale locale;
    private final Collator collator;

    AppIndex(Locale locale){
        this.locale=locale;
        collator=Collator.getInstance(locale);
        groups=new TreeMap<>(collator);
    }

    void add(String id,String label){
        if(labels.containsKey(id))return;
        String text=label==null?"":label.trim();
        if(text.isEmpty())text=id;
        labels.put(id,text);
        int first=text.codePointAt(0);
        String group=Character.isLetter(first)?text.substring(0,Character.charCount(first)).toUpperCase(locale):"#";
        groups.computeIfAbsent(group,k->new ArrayList<>()).add(id);
    }

    List<String> sorted(String group){
        List<String> ids=new ArrayList<>(group==null?labels.keySet():groups.get(group));
        ids.sort((a,b)->collator.compare(labels.get(a),labels.get(b)));
        return ids;
    }
}
