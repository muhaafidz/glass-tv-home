package com.gathin.tvhome;

import android.graphics.*;
import android.graphics.drawable.Drawable;
import java.util.Random;

/** Static artwork. Paths, star positions and shaders are built once per background. */
final class SignatureArt extends Drawable {
    private static final Shader.TileMode EDGE=Shader.TileMode.CLAMP;
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path[] waves=new Path[4];
    private final Shader[] silk=new Shader[4];
    private final Path weave=new Path(), blossom=new Path(), thread=new Path();
    private final DeckStyle style;
    private final Shader sky, planet;
    private final float[] stars=new float[600];

    SignatureArt(DeckStyle s) {
        style=s;
        int dark=s.background, mid=s.haze, light=s.accent;
        planet=new RadialGradient(742,226,186,new int[]{dark,dark,mid,light,0xffffffff},
                new float[]{0,.51f,.84f,.97f,1},EDGE);
        if ("kaca".equals(s.look)) {
            sky=new LinearGradient(15,45,830,550,new int[]{dark,0xfffaf7ff,mid},null,EDGE);
            for(int i=0;i<4;i++){
                Path ribbon=waves[i]=new Path();
                ribbon.moveTo(-10,274+i*56);
                ribbon.cubicTo(300,638-i*115,431,87+i*166,1000,-230+i*185);
                ribbon.lineTo(1000,570);
                ribbon.lineTo(-10,570);
                ribbon.close();
                silk[i]=new LinearGradient(80,410,867,118,
                        new int[]{mid,0x7affffff,i%2==0?0xb3ffdaef:0x99aaffff,mid},
                        new float[]{0,.36f,.69f,1},EDGE);
            }
        } else if ("warisan".equals(s.look)) {
            sky=new RadialGradient(160,220,680,mid,dark,EDGE);
            for(int x=-30;x<1020;x+=52) for(int y=-32;y<620;y+=52){
                diamond(weave,x,y,26);
                diamond(weave,x,y,5);
            }
            for(int i=0;i<8;i++){
                Path petal=new Path();
                petal.moveTo(0,-5);
                petal.quadTo(-13,-16,0,-30);
                petal.quadTo(13,-16,0,-5);
                Matrix rotation=new Matrix();
                rotation.setRotate(i*45);
                blossom.addPath(petal,rotation);
            }
            for(int y=-34;y<610;y+=76){
                diamond(thread,0,y,37);
                diamond(thread,0,y,33);
                diamond(thread,-31,y+38,4);
                diamond(thread,31,y+38,4);
            }
        } else {
            sky=new RadialGradient(680,182,432,mid,dark,EDGE);
            Random random=new Random(1806);
            for(int i=0;i<stars.length;i++) stars[i]=random.nextFloat()*(i%2==0?960:540);
        }
    }

    private static void diamond(Path path,int x,int y,int r){
        path.moveTo(x-r,y);
        path.lineTo(x,y-r);
        path.lineTo(x+r,y);
        path.lineTo(x,y+r);
        path.close();
    }

    @Override public void draw(Canvas c){
        Rect b=getBounds();
        c.save();
        c.translate(b.left,b.top);
        c.scale(b.width()/960f,b.height()/540f);
        p.setStyle(Paint.Style.FILL);
        p.setColor(Color.WHITE);
        p.setShader(sky);
        c.drawRect(0,0,960,540,p);
        p.setShader(null);
        if ("kaca".equals(style.look)){
            for(int i=0;i<waves.length;i++){
                p.setStyle(Paint.Style.FILL);
                p.setShader(silk[i]);
                p.setAlpha(196);
                c.drawPath(waves[i],p);
                p.setShader(null);
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(1.6f);
                p.setColor(0xcaffffff);
                c.drawPath(waves[i],p);
            }
        } else if ("warisan".equals(style.look)){
            p.setStyle(Paint.Style.STROKE);
            p.setColor(style.accent);
            p.setAlpha(28);
            p.setStrokeWidth(.65f);
            c.drawPath(weave,p);
            c.translate(style.dock?735:style.forest?381:275,0);
            p.setColor(style.background);
            p.setStyle(Paint.Style.FILL);
            c.drawRect(-43,0,43,540,p);
            p.setStyle(Paint.Style.STROKE);
            p.setColor(style.accent);
            p.setAlpha(193);
            for(int x=-1;x<=1;x+=2){
                c.drawLine(x*40,0,x*40,540,p);
                c.drawLine(x*44,0,x*44,540,p);
            }
            c.drawPath(thread,p);
            c.translate(0,-34);
            for(int i=0;i<9;i++){
                c.drawPath(blossom,p);
                c.drawCircle(0,0,3,p);
                c.translate(0,76);
            }
        } else {
            p.setColor(Color.WHITE);
            for(int i=0;i<3;i++){
                p.setAlpha(100+i*60);
                p.setStrokeWidth(.7f+i*.45f);
                c.drawPoints(stars,i*200,200,p);
            }
            p.setAlpha(255);
            c.drawLine(488,104,488,118,p);
            c.drawLine(481,111,495,111,p);
            c.drawLine(888,201,888,209,p);
            c.drawLine(884,205,892,205,p);
            c.rotate(-19,692,182);
            rings(c,180);
            p.setStyle(Paint.Style.FILL);
            p.setShader(planet);
            p.setAlpha(255);
            c.drawCircle(692,182,108,p);
            p.setShader(null);
            rings(c,0);
        }
        c.restore();
    }

    private void rings(Canvas c,int start){
        p.setStyle(Paint.Style.STROKE);
        p.setColor(style.accent);
        for(int i=0;i<12;i++){
            float r=142+i*6;
            p.setStrokeWidth(i==3?6:i==6?2:.65f);
            p.setAlpha(i==6?214:i==3?72:101);
            c.drawArc(692-r,182-r*.2f,692+r,182+r*.2f,start,180,false,p);
        }
    }

    @Override public void setAlpha(int alpha){}
    @Override public void setColorFilter(ColorFilter filter){}
    @Override public int getOpacity(){return PixelFormat.OPAQUE;}
}
