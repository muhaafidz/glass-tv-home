package com.gathin.tvhome;

import java.util.*;
import org.junit.Test;

public class NavigationCoverageTest {
    @Test public void allNonemptyGraphsAreReachable(){
        for(int cols:new int[]{1,2,3,6})for(int apps=1;apps<=100;apps++){
            check(cols,apps,true);
            check(cols,apps,false);
        }
    }
    @Test public void largeLibrariesRemainReachable(){
        for(int cols:new int[]{1,2,3,6})for(int count:new int[]{101,250,500,999,1000,1001,10000}){
            check(cols,count,true);
            check(cols,count,false);
        }
    }
    @Test public void expandedHomeIsReachableFromEverySlot(){
        for(int cols:new int[]{1,2,3,6})for(int count=1;count<=12;count++){
            Set<Integer> valid=new HashSet<>();
            for(int i=0;i<count;i++)valid.add(DeckNav.homePosition(i));
            for(int page=0;page<=DeckNav.lastPage(count);page+=6){
                valid.add(page+4);
                valid.add(page+5);
            }
            for(int start:valid){
                Set<Integer> seen=new HashSet<>();
                Queue<Integer> queue=new ArrayDeque<>();
                queue.add(start);
                while(!queue.isEmpty()){
                    int at=queue.remove();
                    if(!seen.add(at))continue;
                    for(int[] d:new int[][]{{1,0},{-1,0},{0,1},{0,-1}}){
                        if(cols==1 && d[0]!=0 || d[1]<0 && (at<cols || cols==6))continue;
                        int next=DeckNav.shortcuts(at,cols,count,d[0],d[1]);
                        if(!valid.contains(next))throw new AssertionError("Bad shortcut "+next);
                        queue.add(next);
                    }
                    for(int dir:new int[]{-1,1})if(!valid.contains(DeckNav.shortcutPage(at,count,dir)))
                        throw new AssertionError("Invalid page");
                }
                if(!seen.equals(valid))throw new AssertionError(cols+" cols "+count+" apps from "+start+" got "+seen);
            }
        }
    }
    @Test public void dockMovesDirectlyBetweenFavourites(){
        for(int count=5;count<=12;count++)for(int i=0;i<count-1;i++){
            int from=DeckNav.homePosition(i),to=DeckNav.homePosition(i+1);
            org.junit.Assert.assertEquals(to,DeckNav.shortcuts(from,6,count,1,0));
            org.junit.Assert.assertEquals(from,DeckNav.shortcuts(to,6,count,-1,0));
        }
    }
    static void check(int cols,int apps,boolean library){
        Set<Integer> seen=new HashSet<>();
        Queue<Integer> queue=new ArrayDeque<>(); queue.add(0);
        while(!queue.isEmpty()){
            int a=queue.remove();
            if(!seen.add(a))continue;
            for(int[] d:new int[][]{{1,0},{-1,0},{0,1},{0,-1}}){
                if(cols==1 && d[0]!=0 || d[1]<0 && a<cols)continue;
                int n=library?DeckNav.library(a,cols,apps,d[0],d[1]):DeckNav.home(a,cols,apps,d[0],d[1]);
                if(n<0)continue;
                if(library?n>=apps:n>=6 || n<4&&n>=apps)throw new AssertionError(cols+" cols "+apps+" apps, invalid "+n);
                queue.add(n);
            }
        }
        if(seen.size()!=(library?apps:Math.min(4,apps)+2))throw new AssertionError(cols+" cols "+apps+" apps "+library+" "+seen);
    }
}
