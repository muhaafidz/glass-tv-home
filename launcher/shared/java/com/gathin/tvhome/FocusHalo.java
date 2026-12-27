package com.gathin.tvhome;

import android.graphics.*;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;

/** Soft outline underneath a focused tile, without a blur pass or offscreen layer. */
final class FocusHalo extends Drawable {
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float inset,radius;
    private int opacity=255;

    FocusHalo(int color,float inset,float radius){
        this.inset=inset;
        this.radius=radius;
        paint.setColor(color);
        paint.setStyle(Paint.Style.STROKE);
    }

    static int sample(Drawable art,int fallback){
        if(!(art instanceof BitmapDrawable))return fallback;
        Bitmap bitmap=((BitmapDrawable)art).getBitmap();
        if(bitmap==null || bitmap.isRecycled() || bitmap.getConfig()==Bitmap.Config.HARDWARE)return fallback;
        int best=36,color=fallback;
        for(int row=0;row<8;row++)for(int col=0;col<8;col++){
            int pixel=bitmap.getPixel((2*col+1)*bitmap.getWidth()/16,(2*row+1)*bitmap.getHeight()/16);
            if(Color.alpha(pixel)<160)continue;
            int r=Color.red(pixel),g=Color.green(pixel),b=Color.blue(pixel);
            int score=Math.max(r,Math.max(g,b))-Math.min(r,Math.min(g,b));
            if(score>best){best=score;color=pixel;}
        }
        return color;
    }
    @Override public void draw(Canvas c){
        Rect b=getBounds();
        for(int i=10;i>0;i--){
            paint.setStrokeWidth(inset*2*i/10f);
            paint.setAlpha(opacity*(11-i)/100);
            c.drawRoundRect(b.left+inset,b.top+inset,b.right-inset,b.bottom-inset,radius,radius,paint);
        }
    }
    @Override public void setAlpha(int value){opacity=value;invalidateSelf();}
    @Override public void setColorFilter(ColorFilter filter){paint.setColorFilter(filter);invalidateSelf();}
    @Override public int getOpacity(){return PixelFormat.TRANSLUCENT;}
}
