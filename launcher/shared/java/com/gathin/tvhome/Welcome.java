package com.gathin.tvhome;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

/** One reversible setup flow. Nothing is written until the final confirmation. */
final class Welcome extends LinearLayout {
    interface Apply { void save(String lang, String look, boolean reduce, boolean location, boolean online); }
    private final boolean offline;
    private final Apply apply;
    private final float unit;
    private final Typeface bold, regular;
    private final LinearLayout content;
    private final FrameLayout poster;
    private final Runnable cancel;
    private String language, look;
    private boolean reduce, online;
    private int step;

    static Dialog show(Activity owner, boolean offline, boolean connected, String lang, String look, boolean reduced, Apply save, Runnable skip) {
        Dialog dialog=new Dialog(owner,android.R.style.Theme_Material_NoActionBar_Fullscreen);
        Welcome page=new Welcome(owner,offline,lang,look,reduced,(l,t,r,z,o)->{
            dialog.dismiss();
            save.save(l,t,r,z,o);
        },()->{dialog.dismiss();skip.run();});
        page.online=connected;
        dialog.setContentView(page);
        dialog.setCanceledOnTouchOutside(false);
        dialog.setOnKeyListener((d,key,event)->{
            if (key!=KeyEvent.KEYCODE_BACK && key!=KeyEvent.KEYCODE_ESCAPE) return false;
            if (event.getAction()==KeyEvent.ACTION_UP) page.previous();
            return true;
        });
        dialog.show();
        if(android.os.Build.VERSION.SDK_INT>=33)dialog.getOnBackInvokedDispatcher().registerOnBackInvokedCallback(
                android.window.OnBackInvokedDispatcher.PRIORITY_OVERLAY,page::previous);
        dialog.getWindow().setLayout(WindowManager.LayoutParams.MATCH_PARENT,WindowManager.LayoutParams.MATCH_PARENT);
        return dialog;
    }

    Welcome(Context ctx, boolean offline, String lang, String look, boolean reduced, Apply save, Runnable cancel) {
        super(ctx);
        this.offline=offline;
        language=lang;
        this.look=look;
        reduce=reduced;
        apply=save;
        this.cancel=cancel;
        unit=DeckStyle.unit(ctx);
        regular=getResources().getFont(R.font.outfit_regular);
        bold=getResources().getFont(R.font.outfit_bold);
        setBackgroundColor(0xff0b1422);
        setGravity(Gravity.CENTER);
        content=new LinearLayout(ctx);
        content.setOrientation(VERTICAL);
        content.setGravity(Gravity.CENTER_VERTICAL);
        addView(content,new LayoutParams(px(400),-1));
        poster=new FrameLayout(ctx);
        addView(poster,new LayoutParams(px(438),px(404)));
        render(0);
    }

    private int px(int n){return Math.round(n*unit);}
    private String tr(String en,String ms,String id){return DeckStyle.tr(language,en,ms,id);}
    private TextView text(String label,int size,int color,boolean strong){
        TextView v=new TextView(getContext());
        v.setText(label);
        v.setTextColor(color);
        v.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX,px(size));
        v.setTypeface(strong?bold:regular);
        return v;
    }

    private TextView choice(String title, Runnable action) {
        TextView b=text(title,17,Color.WHITE,true);
        b.setPadding(px(17),0,px(12),0);
        b.setGravity(Gravity.CENTER_VERTICAL);
        b.setFocusable(true);
        b.setBackground(DeckStyle.box(0xff1b2b40,px(13),0,0));
        b.setOnFocusChangeListener((v,f)->{
            b.setBackground(DeckStyle.box(f?0xffa9eedb:0xff1b2b40,px(13),0,0));
            b.setTextColor(f?0xff0a2330:Color.WHITE);
        });
        b.setOnClickListener(v->action.run());
        LayoutParams lp=new LayoutParams(px(340),px(step==1?(offline?37:30):48));
        lp.topMargin=px(step==1?4:9);
        content.addView(b,lp);
        return b;
    }

    private void header(String heading,String description) {
        TextView mark=text("glass tv     /     0"+(step+1)+"   —   03",15,0xff9be0db,true);
        content.addView(mark);
        TextView title=text(heading,33,Color.WHITE,true);
        title.setPadding(0,px(step==1?6:15),0,px(7));
        content.addView(title);
        TextView intro=text(description,16,0xffc2d1e3,false);
        intro.setPadding(0,0,px(45),px(step==1?5:13));
        content.addView(intro);
    }

    private void preview(String name){
        poster.removeAllViews();
        boolean paper="petak".equals(name);
        boolean sea="lautan".equals(name);
        int bg=paper?0xfff1eee6:sea?0xff061747:"sorot".equals(name)?0xff352244:0xff113a40;
        poster.setBackground(DeckStyle.box(bg,px(24),0,0));
        poster.setClipToOutline(true);
        if (sea) {
            View ocean=new View(getContext());
            ocean.setBackground(new DeckStyle(true,"biru").ocean(getContext()));
            FrameLayout.LayoutParams lp=new FrameLayout.LayoutParams(px(583),px(328));
            lp.leftMargin=px(-139);
            poster.addView(ocean,lp);
        }
        if (DeckStyle.signature(name)) {
            DeckStyle style=new DeckStyle(name,DeckStyle.colors(name)[0],DeckStyle.arrangement(getContext(),name));
            poster.setBackground(DeckStyle.box(style.background,px(24),0,0));
            poster.addView(new ControlPanel.Miniature(getContext(),name,style,null),
                    new FrameLayout.LayoutParams(px(438),px(247),Gravity.CENTER_VERTICAL));
        } else if ("ufuk".equals(name) || "rimba".equals(name)) {
            DeckStyle style=new DeckStyle(name,DeckStyle.colors(name)[0]);
            poster.setBackground(DeckStyle.box(style.background,px(24),0,0));
            View sky=new View(getContext());
            sky.setBackground(new Landscape(style));
            poster.addView(sky,new FrameLayout.LayoutParams(px(438),px(298)));
            TextView time=text("7:18",40,style.text,false);
            time.setPadding(px(24),px(48),0,0);
            poster.addView(time);
            for(int i=0;i<6;i++){
                View tile=new View(getContext());
                tile.setBackground(DeckStyle.box(i==0?style.accent:style.tile,px(style.dock?10:24),0,0));
                FrameLayout.LayoutParams lp=new FrameLayout.LayoutParams(px(style.dock?58:96),px(style.dock?60:44));
                lp.leftMargin=px(style.dock?24+i*66:212+(i%2)*104);
                lp.topMargin=px(style.dock?185:60+(i/2)*56);
                poster.addView(tile,lp);
            }
        } else if (paper) {
            for(int i=0;i<6;i++) {
                View tile=new View(getContext());
                tile.setBackground(DeckStyle.box(i==1?0xff19483c:0xffffffff,px(13),0,0));
                FrameLayout.LayoutParams lp=new FrameLayout.LayoutParams(px(112),px(100));
                lp.leftMargin=px(40+123*(i%3));
                lp.topMargin=px(48+112*(i/3));
                poster.addView(tile,lp);
            }
        } else if (!sea) {
            TextView time=text("7:18",68,0xfff8fcff,false);
            time.setPadding(px(34),px(52),0,0);
            poster.addView(time);
            for(int i=0;i<5;i++){
                View tile=new View(getContext());
                tile.setBackground(DeckStyle.box(i==0?0xffffffff:0x44ffffff,px(10),0,0));
                FrameLayout.LayoutParams lp=new FrameLayout.LayoutParams(px(64),px(55));
                lp.leftMargin=px(36+i*75);
                lp.topMargin=px(201);
                poster.addView(tile,lp);
            }
        }
        TextView caption=text(name.substring(0,1).toUpperCase(java.util.Locale.ROOT)+name.substring(1),34,
                "kaca".equals(name)?0xff122248:paper?0xff19483c:Color.WHITE,true);
        caption.setPadding(px(32),0,0,px(24));
        poster.addView(caption,new FrameLayout.LayoutParams(-1,-2,Gravity.BOTTOM));
    }

    void previous(){if (step>0) render(step-1); else cancel.run();}

    void render(int page){
        step=page;
        content.removeAllViews();
        preview(look);
        TextView focus=null;
        if(step==0){
            header("Glass TV","Choose a language   /   Pilih bahasa");
            String[] codes={"ms","en","id"}, titles={"Bahasa Melayu","English","Bahasa Indonesia"};
            for(int i=0;i<3;i++){
                String code=codes[i];
                TextView b=choice(titles[i],()->{language=code;render(1);});
                if (code.equals(language)) focus=b;
            }
            choice(tr("Skip setup","Langkau persediaan","Lewati pengaturan"),cancel);
        } else if(step==1){
            header(tr("Your home","Skrin utama","Beranda Anda"),
                    tr("Move to preview. Press OK to choose.","Gerak untuk pratonton. Tekan OK untuk pilih.","Geser untuk pratinjau. Tekan OK untuk memilih."));
            String[] options=offline?DeckStyle.LOOKS:new String[]{"lautan","petak","ufuk","rimba","kaca","senyap","angkasa","warisan","tenang","sorot"};
            for(String name:options){
                TextView b=choice(name.substring(0,1).toUpperCase(java.util.Locale.ROOT)+name.substring(1),
                        ()->{look=name;render(2);});
                OnFocusChangeListener base=b.getOnFocusChangeListener();
                b.setOnFocusChangeListener((v,f)->{base.onFocusChange(v,f);if(f)preview(name);});
                if (name.equals(look)) focus=b;
            }
        } else {
            header(tr("Ready to go","Sedia untuk mula","Siap digunakan"),
                    offline?tr("Offline. Hold OK for app options. Change your default Home later in settings.",
                            "Luar talian. Tahan OK untuk pilihan. Pilih pelancar utama dalam tetapan.",
                            "Luring. Tahan OK untuk opsi. Pilih peluncur utama di pengaturan."):
                    tr("Stay offline or allow weather, prayer times, readings and updates. Services use your town or the default region.",
                            "Kekal luar talian atau benarkan cuaca, solat, bacaan dan kemas kini menggunakan lokasi pilihan atau lalai.",
                            "Tetap luring atau izinkan cuaca, salat, bacaan dan pembaruan memakai lokasi pilihan atau bawaan."));
            TextView motion=choice(motionText(),()->{});
            motion.setOnClickListener(v->{reduce=!reduce;motion.setText(motionText());});
            if(!offline) {
                choice(tr("Online services","Servis dalam talian","Layanan daring")+"   ·   "+
                        (online?tr("On","Aktif","Aktif"):tr("Off","Mati","Mati")),()->{online=!online;render(2);});
            }
            if(!offline && online) choice(tr("Choose town & finish","Pilih bandar dan selesai","Pilih kota dan selesai"),
                    ()->apply.save(language,look,reduce,true,online));
            focus=choice(tr("Start Glass TV","Mulakan Glass TV","Mulai Glass TV"),()->apply.save(language,look,reduce,false,online));
        }
        if(focus!=null) {
            focus.requestFocus();
            if (!isAttachedToWindow()) {
                focus.getOnFocusChangeListener().onFocusChange(focus,true);
                post(focus::requestFocus);
            }
        }
    }

    private String motionText(){
        return tr("Reduce motion","Kurangkan gerakan","Kurangi gerakan")+"   ·   "+
                (reduce?tr("On","Aktif","Aktif"):tr("Off","Mati","Mati"));
    }
}
