package com.gathin.tvhome;

import android.graphics.*;
import android.graphics.drawable.Drawable;
import java.util.Random;

/** Original landscapes in a 960 x 540 viewport. Geometry stays fixed between focus changes. */
final class Landscape extends Drawable {
    private final DeckStyle style;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path[] ridges = new Path[4];
    private final Path birds = new Path(), ripples = new Path();
    private final Shader sky, shade, halo;

    Landscape(DeckStyle style) {
        this.style = style;
        int dark=style.background, mid=style.haze, light=style.accent;
        sky = new LinearGradient(0,0,0,style.dock?300:405,
                new int[]{dark,mid,light},new float[]{0,.7f,1},Shader.TileMode.CLAMP);
        shade = new LinearGradient(340,0,550,0,0,dark,Shader.TileMode.CLAMP);
        halo = new RadialGradient(733,213,155,light,light&0xffffff,Shader.TileMode.CLAMP);
        Random rng=new Random(457);
        for(int layer=0;layer<4;layer++){
            Path p=ridges[layer]=new Path();
            p.moveTo(-10,550);
            for(int x=-10;x<=970;x+=5){
                float y=style.dock
                        ? (float)(252+layer*17+(18*Math.sin(x*.014+layer*2)+11*Math.sin(x*.035+layer)-35)*Math.abs(x-730)/730)
                        : (float)(278+layer*51+32*Math.sin(x*.018+layer*1.8)+9*Math.sin(x*.036+layer));
                p.lineTo(x,y+rng.nextFloat()*3);
                if(style.forest && layer>0){
                    float h=(.3f+rng.nextFloat())*layer*layer*6;
                    for(int j=0;j<4;j++){
                        float w=h*(.15f-j*.022f);
                        p.lineTo(x-w,y-j*h*.19f);
                        p.lineTo(x,y-(j*.19f+.43f)*h);
                        p.lineTo(x+w,y-j*h*.19f);
                    }
                    p.lineTo(x,y);
                }
            }
            p.lineTo(970,550);
            p.close();
        }
        for(int i=0;i<30;i++){
            float x=733+(rng.nextFloat()-.5f)*(25+i*4);
            float y=255+i*2;
            ripples.addRoundRect(x,y,x+5+rng.nextInt(25),y+1.4f,1,1,Path.Direction.CW);
        }
        for(int i=0;i<5;i++){
            float x=(style.dock?555:235)+i*24;
            float y=(style.dock?135:180)+rng.nextInt(36);
            float w=5+rng.nextInt(8);
            birds.moveTo(x-w,y-4);
            birds.quadTo(x-2,y-4,x,y);
            birds.quadTo(x+3,y-5,x+w,y-6);
            birds.quadTo(x+3,y-3,x,y+2);
            birds.quadTo(x-3,y-3,x-w,y-4);
        }
    }

    @Override public void draw(Canvas c) {
        Rect b=getBounds();
        c.save();
        c.translate(b.left,b.top);
        c.scale(b.width()/960f,b.height()/540f);
        paint.setShader(sky);
        c.drawRect(0,0,960,540,paint);
        paint.setShader(null);
        if(style.dock) {
            paint.setShader(halo);
            c.drawCircle(733,213,155,paint);
            paint.setShader(null);
        }
        paint.setColor(0xfffff4d8);
        if(style.dock) c.drawCircle(733,213,58,paint);
        else c.drawCircle(366,142,34,paint);
        for(int i=0;i<4;i++){
            paint.setColor(style.background);
            paint.setAlpha(i==3?255:65+i*47);
            c.drawPath(ridges[i],paint);
            if(i==0 && style.dock){
                paint.setColor(style.accent);
                c.drawPath(ripples,paint);
            }
        }
        paint.setColor(style.background);
        c.drawPath(birds,paint);
        if(style.forest){
            paint.setShader(shade);
            c.drawRect(0,0,960,540,paint);
            paint.setShader(null);
        }
        c.restore();
    }

    @Override public int getOpacity(){return PixelFormat.OPAQUE;}
    @Override public void setAlpha(int alpha){}
    @Override public void setColorFilter(ColorFilter filter){paint.setColorFilter(filter);}
}
