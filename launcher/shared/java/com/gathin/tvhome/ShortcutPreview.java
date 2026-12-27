package com.gathin.tvhome;

import android.content.Context;
import android.graphics.*;
import android.view.View;

/** Local sample art, with no package queries or image decoding during settings navigation. */
final class ShortcutPreview extends View {
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Shader bg;
    private final Shader[] art=new Shader[4];
    private final String[] letters={"C","P","R","P"};
    private final String[] names={"Cinema","Pulse","Reel","Play"};
    private final int[] colours={0xfffe5360,0xff9871ff,0xff26c5ad,0xffffa040};
    private final ShortcutStyle options;
    private final FocusHalo halo=new FocusHalo(0xffff334b,12,13);

    ShortcutPreview(Context ctx,ShortcutStyle style){
        super(ctx);
        options=style;
        bg=new LinearGradient(0,0,380,270,new int[]{0xff102b47,0xff0c1729,style.adaptive?0xff76233d:0xff111e34},null,Shader.TileMode.CLAMP);
        for(int i=0;i<4;i++)art[i]=new LinearGradient(0,0,76,48,colours[i],0xff171428,Shader.TileMode.CLAMP);
        p.setTypeface(getResources().getFont(R.font.outfit_bold));
        p.setTextAlign(Paint.Align.CENTER);
    }

    @Override protected void onDraw(Canvas c){
        c.scale(getWidth()/436f,getHeight()/245f);
        p.setShader(bg);
        c.drawRect(0,0,436,245,p);
        p.setShader(null);
        p.setColor(Color.WHITE);
        p.setTextSize(41);
        c.drawText("7:18",218,63,p);
        boolean wide=options.presentation==ShortcutStyle.BANNERS;
        boolean icons=options.presentation==ShortcutStyle.ICONS;
        if(options.glow){
            halo.setBounds(10,81,126,197);
            halo.draw(c);
        }
        for(int i=0;i<4;i++){
            c.save();
            c.translate(22+i*100,93);
            p.setColor(i==0?0xffedfff9:0xff263950);
            c.drawRoundRect(0,0,92,92,14,14,p);
            c.save();
            c.translate(wide?6:icons?20:25,icons?20:9);
            p.setShader(art[i]);
            float w=wide?80:icons?52:42;
            float h=wide?45:w;
            c.drawRoundRect(0,0,w,h,8,8,p);
            p.setShader(null);
            p.setColor(Color.WHITE);
            p.setTextSize(wide?15:24);
            c.drawText(wide?names[i]:letters[i],w/2,h/2+(wide?5:8),p);
            c.restore();
            if(!icons){
                p.setColor(i==0?0xff091a2b:Color.WHITE);
                p.setTextSize(14);
                c.drawText(names[i],46,75,p);
            }
            if(options.stars){
                p.setColor(0xff081322);
                c.drawCircle(77,14,10,p);
                p.setColor(0xffffdb95);
                p.setTextSize(13);
                c.drawText("★",77,19,p);
            }
            c.restore();
        }
        int pages=(options.capacity+3)/4;
        for(int i=0;i<pages;i++){
            p.setColor(i==0?0xffa9eedb:0xff53677e);
            float x=218+(i-(pages-1)/2f)*27;
            c.drawRoundRect(x-10,210,x+10,215,3,3,p);
        }
    }
}
