package com.gathin.tvhome;

import android.content.Context;
import android.graphics.*;
import android.view.View;

/** One composited gradient, reused while the same app is selected. */
final class FocusTint extends View {
    private final Paint brush=new Paint();
    private int tint;
    FocusTint(Context context){
        super(context);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        setVisibility(INVISIBLE);
    }
    void select(int color){
        if(tint==color)return;
        tint=color;
        setVisibility(color==0?INVISIBLE:VISIBLE);
        shade();
    }
    private void shade(){
        if(tint==0 || getWidth()==0)return;
        int rgb=tint&0xffffff;
        brush.setShader(new RadialGradient(getWidth()*.55f,getHeight()*.98f,getWidth()*.81f,
                rgb|0x65000000,rgb,Shader.TileMode.CLAMP));
        invalidate();
    }
    @Override protected void onSizeChanged(int w,int h,int oldW,int oldH){shade();}
    @Override protected void onDraw(Canvas canvas){canvas.drawPaint(brush);}
}
