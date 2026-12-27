package com.gathin.tvhome;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.graphics.*;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.*;
import android.widget.*;
import java.util.function.*;

/** Remote-first settings. Browsing only changes the preview. */
final class ControlPanel extends LinearLayout {
    interface Preview { void render(ControlPanel view,int index); }
    private final float u;
    private final TextView[] rows;
    private final TextView title,detail;
    private final FrameLayout picture;
    private final LinearLayout chips;

    static Dialog show(Activity owner,String heading,String[] labels,int active,Preview preview,IntConsumer click) {
        Dialog dialog=new Dialog(owner,android.R.style.Theme_Material_Dialog_NoActionBar);
        ControlPanel panel=new ControlPanel(owner,heading,labels,active,preview,i->{
            dialog.dismiss();
            click.accept(i);
        });
        dialog.setContentView(panel);
        Window win=dialog.getWindow();
        win.setBackgroundDrawable(new ColorDrawable(0));
        win.setDimAmount(.76f);
        dialog.show();
        win.getDecorView().setPadding(0,0,0,0);
        win.setLayout(panel.px(846),panel.px(456));
        return dialog;
    }

    ControlPanel(Context ctx,String heading,String[] labels,int active,Preview preview,IntConsumer click) {
        super(ctx);
        u=DeckStyle.unit(ctx);
        setOrientation(HORIZONTAL);
        setGravity(Gravity.CENTER_VERTICAL);
        setBackground(DeckStyle.box(0xff0b1422,px(24),px(1),0xff344355));
        LinearLayout left=new LinearLayout(ctx);
        left.setOrientation(VERTICAL);
        left.setGravity(Gravity.CENTER_VERTICAL);
        left.setPadding(px(26),0,px(26),0);
        addView(left,new LayoutParams(px(353),-1));
        TextView header=text(heading,23,0xffa9eedb);
        left.addView(header,new LayoutParams(-1,px(53)));
        LinearLayout right=new LinearLayout(ctx);
        right.setOrientation(VERTICAL);
        right.setGravity(Gravity.CENTER_VERTICAL);
        right.setPadding(px(23),0,px(34),0);
        right.setBackgroundColor(0x192e5476);
        addView(right,new LayoutParams(0,-1,1));
        picture=new FrameLayout(ctx);
        picture.setBackground(DeckStyle.box(Color.BLACK,px(16),0,0));
        picture.setClipToOutline(true);
        right.addView(picture,new LayoutParams(-1,px(245)));
        title=text("",25,Color.WHITE);
        right.addView(title,new LayoutParams(-1,px(52)));
        chips=new LinearLayout(ctx);
        chips.setGravity(Gravity.CENTER_VERTICAL);
        right.addView(chips,new LayoutParams(-1,px(32)));
        detail=text("",16,0xffbfd0df);
        detail.setMaxLines(3);
        right.addView(detail,new LayoutParams(-1,px(68)));
        rows=new TextView[labels.length];
        for(int i=0;i<labels.length;i++){
            int index=i;
            TextView row=rows[i]=text(labels[i],17,0xffeff6ff);
            row.setSingleLine();
            row.setEllipsize(TextUtils.TruncateAt.END);
            row.setPadding(px(13),0,px(10),0);
            row.setFocusable(true);
            row.setOnClickListener(v->click.accept(index));
            row.setOnFocusChangeListener((v,f)->{
                if(f){mark(index);preview.render(this,index);}
            });
            LayoutParams lp=new LayoutParams(-1,px(labels.length>9?31:labels.length>8?34:labels.length>7?38:45));
            lp.topMargin=px(6);
            left.addView(row,lp);
        }
        int index=Math.max(0,Math.min(labels.length-1,active));
        mark(index);
        preview.render(this,index);
        rows[index].requestFocus();
    }
    private int px(int n){return Math.round(u*n);}
    private TextView text(String s,int size,int color){
        TextView t=new TextView(getContext());
        t.setText(s);
        t.setGravity(Gravity.CENTER_VERTICAL);
        t.setTextSize(TypedValue.COMPLEX_UNIT_PX,px(size));
        t.setTypeface(getResources().getFont(size>=17?R.font.outfit_bold:R.font.outfit_regular));
        t.setTextColor(color);
        return t;
    }
    private void mark(int index){
        for(int i=0;i<rows.length;i++){
            TextView t=rows[i];
            if(t==null)continue;
            t.setBackground(DeckStyle.box(i==index?0xffa9eedb:0xff19293d,px(11),0,0));
            t.setTextColor(i==index?0xff082337:Color.WHITE);
        }
    }
    static String name(String s){return Character.toUpperCase(s.charAt(0))+s.substring(1);}
    static String[] names(String[] values,String selected){
        String[] result=new String[values.length];
        for(int i=0;i<values.length;i++)result[i]=(values[i].equals(selected)?"✓   ":"")+name(values[i]);
        return result;
    }

    void shortcuts(ShortcutStyle style,String caption,String note){
        picture.removeAllViews();
        picture.addView(new ShortcutPreview(getContext(),style));
        title.setSingleLine();
        title.setEllipsize(TextUtils.TruncateAt.END);
        title.setText(caption);
        detail.setText(note);
        chips.removeAllViews();
        for(int i=0;i<style.capacity;i++){
            View segment=new View(getContext());
            segment.setBackground(DeckStyle.box(i<4?0xffa9eedb:0xff526b88,px(3),0,0));
            LayoutParams lp=new LayoutParams(px(18),px(6));
            lp.rightMargin=px(i%4==3?12:4);
            chips.addView(segment,lp);
        }
    }

    void feature(int index,String caption,String note,boolean enabled,int mode){
        picture.removeAllViews();
        picture.addView(new View(getContext()){
            final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
            final Shader gradient=new LinearGradient(0,0,436,245,0xff153b52,0xff302455,Shader.TileMode.CLAMP);
            final boolean initials=index==2 && mode==FeatureRules.LETTER;
            final boolean mono=index==2 && mode==FeatureRules.MONO;
            final LetterIcon[] tiles={
                new LetterIcon(initials?"A":"▶",mono?0xffcfcfcf:0xffa9eedb),
                new LetterIcon(initials?"B":"♫",mono?0xffdedede:0xfffbc992),
                new LetterIcon(initials?"C":"★",mono?0xffeeeeee:0xffe0e5ff)};
            @Override protected void onDraw(Canvas c){
                c.scale(getWidth()/436f,getHeight()/245f);
                p.setShader(gradient);
                c.drawRect(0,0,436,245,p);
                p.setShader(null);
                p.setColor(0x194fdfdf);
                c.drawCircle(84,248,181,p);
                c.drawCircle(397,0,124,p);
                if(index==1){
                    p.setColor(0xff938de5);
                    c.drawRoundRect(95,49,199,96,15,15,p);
                    c.drawRoundRect(95,68,341,193,20,20,p);
                    p.setColor(0xffc4bfff);
                    c.drawRoundRect(95,84,341,193,20,20,p);
                }
                if(index==0 && !enabled){
                    p.setColor(0x99ffffff);
                    c.drawRoundRect(40,35,112,44,4,4,p);
                    c.drawRoundRect(40,203,188,209,3,3,p);
                }
                int count=3;
                for(int i=0;i<count;i++){
                    int x=218+(i-count/2)*70,y=index==1?138:121;
                    LetterIcon tile=tiles[i];
                    tile.setBounds(x-32,y-32,x+32,y+32);
                    tile.draw(c);
                }
                if(index==3 || index==4){
                    p.setTextSize(43);
                    p.setColor(Color.WHITE);
                    c.drawText(index==3?"→":"↺",334,135,p);
                }
            }
        });
        title.setSingleLine();
        title.setEllipsize(TextUtils.TruncateAt.END);
        title.setText(caption);
        detail.setText(note);
        chips.removeAllViews();
        for(int n=0;n<rows.length;n++){
            View bar=new View(getContext());
            bar.setBackground(DeckStyle.box(n==index?(enabled?0xffa9eedb:0xffc4bfff):0xff344355,px(3),0,0));
            LayoutParams lp=new LayoutParams(px(n==index?51:19),px(5));
            lp.rightMargin=px(6);
            chips.addView(bar,lp);
        }
    }

    void preview(String look,String palette,int[] classic,String caption,String note){
        preview(look,palette,classic,caption,note,DeckStyle.arrangement(getContext(),look));
    }

    static String arrangementTitle(String language){
        return DeckStyle.tr(language,"App layout","Susunan aplikasi","Tata letak aplikasi");
    }

    static Dialog arrange(Activity owner,String language,String look,String palette,Runnable saved){
        String[] keys={"auto","grid","dock","columns"};
        String[] labels={DeckStyle.tr(language,"Default","Asal","Bawaan"),
                DeckStyle.tr(language,"Grid","Grid","Kisi"),DeckStyle.tr(language,"Dock","Dok","Dok"),
                DeckStyle.tr(language,"Two columns","Dua lajur","Dua kolom")};
        int active=Math.max(0,java.util.Arrays.asList(keys).indexOf(DeckStyle.arrangement(owner,look)));
        labels[active]="✓   "+labels[active];
        return show(owner,arrangementTitle(language),labels,active,
                (panel,i)->panel.preview(look,palette,null,name(look)+"   /   "+name(palette),
                        DeckStyle.tr(language,"OK saves. Back cancels.","OK simpan. Kembali batal.","OK simpan. Kembali batal."),keys[i]),i->{
                    owner.getSharedPreferences("theme_prefs",0).edit().putString(look+"_arrangement",keys[i]).apply();
                    saved.run();
                });
    }

    void preview(String look,String palette,int[] classic,String caption,String note,String arrangement){
        DeckStyle style=new DeckStyle(look,palette,arrangement);
        picture.removeAllViews();
        picture.addView(new Miniature(getContext(),look,style,classic));
        title.setText(caption);
        detail.setText(note);
        chips.removeAllViews();
        int[] colors=classic!=null?classic:style.sea?seaColors(style):new int[]{style.background,
                style.haze==0?style.tile:style.haze,style.accent};
        for(int color:colors){
            View chip=new View(getContext());
            chip.setBackground(DeckStyle.box(color,px(8),px(1),0x50ffffff));
            LayoutParams lp=new LayoutParams(px(47),px(23));
            lp.rightMargin=px(7);
            chips.addView(chip,lp);
        }
    }
    private int[] seaColors(DeckStyle style){
        int[] colors={0xff041544,0xff0454ec,0xff32cafa};
        for(int i=0;i<colors.length;i++)colors[i]=style.tint(colors[i]);
        return colors;
    }
    static final class Miniature extends View {
        final DeckStyle style;
        final int[] classic;
        final boolean sorot;
        final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        Miniature(Context ctx,String look,DeckStyle style,int[] classic) {
            super(ctx);
            this.style=style;
            this.classic=classic;
            sorot="sorot".equals(look);
            if(classic!=null)setBackground(new android.graphics.drawable.GradientDrawable(
                    android.graphics.drawable.GradientDrawable.Orientation.TL_BR,new int[]{classic[0],classic[1]}));
            else setBackground(style.artwork(ctx));
            p.setTypeface(getResources().getFont(R.font.outfit_bold));
        }
        void box(Canvas c,int x,int y,int w,int h,int radius,int color){
            p.setColor(color);
            c.drawRoundRect(x,y,x+w,y+h,radius,radius,p);
        }
        @Override protected void onDraw(Canvas c){
            c.save();
            c.scale(getWidth()/960f,getHeight()/540f);
            int ink=classic==null?style.text:Color.WHITE;
            p.setColor(ink);
            p.setTextSize(30);
            if(!style.quiet)c.drawText("glass tv",50,63,p);
            p.setTextSize(77);
            c.drawText("7:18",style.sea?722:style.quiet&&style.dock?404:53,style.sea?420:sorot?355:185,p);
            for(int i=0;i<6;i++){
                int color=classic==null?(i==0?style.accent:style.tile):(i==0?classic[2]:0x60ffffff);
                if(style.quiet && i>0)color=0x55ffffff;
                if(classic!=null)box(c,52+i*145,sorot?108:352,130,92,14,color);
                else if(style.sea){
                    c.save();
                    c.rotate(-5,70,120+i*57);
                    box(c,72-4*i,104+i*57,i==0?335:215-i*9,i==0?48:18,3,i==0?Color.WHITE:0xccffffff);
                    c.restore();
                } else if(style.dock)box(c,54+i*144,325,132,114,24,color);
                else if(style.forest)box(c,456+(i%2)*231,117+(i/2)*108,219,90,45,color);
                else box(c,333+(i%3)*196,119+(i/3)*161,180,145,16,color);
            }
            c.restore();
        }
    }
}
