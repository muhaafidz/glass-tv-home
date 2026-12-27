package com.gathin.tvhome;

import android.graphics.*;
import android.graphics.drawable.Drawable;
import android.widget.ImageView;
import java.util.Locale;

final class LetterIcon extends Drawable {
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final int background;
    private int fill;
    void focus(boolean selected,int contrast){
        fill=selected?contrast:background;
        invalidateSelf();
    }
    private final String letter;
    private static final ColorMatrixColorFilter MONO;
    static {
        ColorMatrix matrix=new ColorMatrix();
        matrix.setSaturation(0);
        MONO=new ColorMatrixColorFilter(matrix);
    }
    static void style(ImageView image,int mode){
        image.setColorFilter(mode==FeatureRules.MONO?MONO:null);
    }
    LetterIcon(String label,int background){
        this.background=fill=background;
        String name=label.trim();
        letter=name.isEmpty()?"?":name.substring(0,name.offsetByCodePoints(0,1)).toUpperCase(Locale.ROOT);
        paint.setTypeface(Typeface.DEFAULT_BOLD);
        paint.setTextAlign(Paint.Align.CENTER);
    }
    @Override public void draw(Canvas c){
        Rect r=getBounds();
        float x=r.exactCenterX(),y=r.exactCenterY(),s=Math.min(r.width(),r.height())*.47f;
        paint.setColor(fill);
        c.drawRoundRect(x-s,y-s,x+s,y+s,s*.55f,s*.55f,paint);
        paint.setColor(Color.luminance(fill)>.18?Color.BLACK:Color.WHITE);
        paint.setTextSize(s*1.23f);
        c.drawText(letter,x,y-(paint.ascent()+paint.descent())/2,paint);
    }
    @Override public void setAlpha(int a){paint.setAlpha(a);}
    @Override public void setColorFilter(ColorFilter f){paint.setColorFilter(f);}
    @Override public int getOpacity(){return PixelFormat.TRANSLUCENT;}
}
