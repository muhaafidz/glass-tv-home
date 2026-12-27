package com.gathin.tvhome;

import android.content.res.Resources;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.util.LruCache;

/** Bounded, static artwork. Decode and flatten on the catalog worker. */
final class ArtworkCache extends LruCache<String,Drawable> {
    private boolean light;
    ArtworkCache(){super(FeatureRules.cacheBudget(false,Runtime.getRuntime().maxMemory()));}
    void configure(boolean low){
        if(light==low)return;
        light=low;
        evictAll();
        resize(FeatureRules.cacheBudget(low,Runtime.getRuntime().maxMemory()));
    }
    int limit(boolean wide){return FeatureRules.artLimit(light,wide);}
    @Override protected int sizeOf(String key,Drawable art){
        return art instanceof BitmapDrawable?((BitmapDrawable)art).getBitmap().getAllocationByteCount():192*192*4;
    }
    static Drawable fit(Drawable source,Resources res,int limit){
        if(source==null)return null;
        try{
            int w=source.getIntrinsicWidth(),h=source.getIntrinsicHeight();
            if(w<=0 || h<=0)w=h=limit;
            float scale=Math.min(1f,(float)limit/Math.max(w,h));
            int width=Math.max(1,Math.round(w*scale)),height=Math.max(1,Math.round(h*scale));
            Bitmap bitmap=Bitmap.createBitmap(width,height,Bitmap.Config.ARGB_8888);
            Drawable drawable=source.getConstantState()==null?source:source.getConstantState().newDrawable(res).mutate();
            drawable.setBounds(0,0,width,height);
            drawable.draw(new Canvas(bitmap));
            return new BitmapDrawable(res,bitmap);
        }catch(RuntimeException unsupported){return null;}
    }
}
