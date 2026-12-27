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
