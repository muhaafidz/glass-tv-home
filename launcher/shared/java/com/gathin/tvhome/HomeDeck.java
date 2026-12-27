package com.gathin.tvhome;

import android.content.Context;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/** Six genuine focus targets. Only the visible page owns image views, even with hundreds of apps. */
final class HomeDeck extends FrameLayout {
    interface Host {
        default Features features(){return null;}
        int count();
        String label(int index);
        Drawable art(int index);
        void open(int index, View source);
        void pin(int index);
        default String key(int index){return Integer.toString(index);}
        default boolean pinned(int index){return false;}
        default boolean studio(){return false;}
        void settings();
        void tools();
    }

    private final DeckStyle style;
    private final Host host;
    private final boolean motion;
    private final String lang;
    private final FrameLayout[] cells = new FrameLayout[DeckNav.SIZE];
    private final ImageView[] icons = new ImageView[DeckNav.SIZE];
    private final TextView[] names = new TextView[DeckNav.SIZE];
    private final Typeface regular, bold, light;
    private final float u;
    private final TextView clock, date, counter, status, info, brand;
    private int selected, homeSlot;
    private boolean library;
    private boolean empty=true;
    private boolean binding;
    private final String[] keys=new String[6];
    String focusedKey(){return keys[selected%6];}
    void restore(String key){
        if(key!=null) for(int i=0;i<host.count();i++) if(key.equals(host.key(i))){
            selected=i;
            if(i>=4 && !library){library=true;homeSlot=4;}
            break;
        }
        // Removing a focused tile can make Android give focus to the header during bind.
        boolean inHeader=status.hasFocus();
        bind();
        if(!inHeader) focusCurrent();
    }

    HomeDeck(Context ctx, DeckStyle style, String lang, boolean motion, Host host) {
        super(ctx);
        this.host=host;
        this.style=style;
        this.lang=lang;
        this.motion=motion;
        u=DeckStyle.unit(ctx);
        regular=getResources().getFont(R.font.outfit_regular);
        light=getResources().getFont(R.font.outfit_light);
        bold=getResources().getFont(R.font.outfit_bold);
        setClipChildren(false);
        setBackground(style.artwork(ctx));
        boolean sea=style.sea;
        brand=label(this, "glass tv", 23,bold,style.text,52,34,302,40);
        brand.setAutoSizeTextTypeUniformWithConfiguration(px(14),px(23),1,TypedValue.COMPLEX_UNIT_PX);
        brand.setLetterSpacing(-.045f);
        status=label(this,"",16,regular,style.text,422,34,486,40);
        status.setGravity(Gravity.END|Gravity.CENTER_VERTICAL);
        status.setFocusable(true);
        status.setOnClickListener(v -> {
            if(folderShortcut())host.features().browse(false);
            else host.tools();
        });
        status.setOnFocusChangeListener((v,f)-> {
            status.setTextColor(f ? style.selected : style.text);
            status.setBackground(DeckStyle.box(f ? (sea ? 0xffffffff : style.accent) :
                    (sea ? 0xdc041544 : 0),px(20),0,0));
        });
        status.setOnKeyListener((v,k,e) -> {
            if (k != KeyEvent.KEYCODE_DPAD_DOWN && k != KeyEvent.KEYCODE_DPAD_LEFT) return false;
            if (e.getAction()==KeyEvent.ACTION_DOWN) focusCurrent();
            return true;
        });
        if (style.quiet && style.dock) {
            clock=label(this,"",112,light,style.text,190,94,580,140);
            clock.setGravity(Gravity.CENTER);
        } else if (style.dock || style.forest) {
            clock=label(this,"",style.dock?98:84,light,style.text,50,82,390,116);
        } else clock=label(this,"",sea?69:62,sea?bold:light,style.text,sea?586:50,sea?353:156,sea?318:276,82);
        clock.setLetterSpacing(-.046f);
        if (sea) {
            clock.setGravity(Gravity.END|Gravity.CENTER_VERTICAL);
            clock.getPaint().setTextSkewX(-.12f);
            clock.setPadding(0,0,px(8),0);
            clock.setShadowLayer(px(8),0,px(2),0x99001642);
        }
        if (style.quiet && style.dock) {
            date=label(this,"",18,regular,style.text,190,228,580,36);
            date.setGravity(Gravity.CENTER);
        } else if (style.dock || style.forest) date=label(this,"",19,bold,style.text,56,194,370,32);
        else date=label(this,"",16,regular,style.text,sea?607:54,sea?428:236,sea?296:255,28);
        if (sea) date.setGravity(Gravity.END|Gravity.CENTER_VERTICAL);
        counter=label(this,"",14,bold,style.accent,54,472,375,35);
        info=label(this,"",16,regular,style.text,430,472,476,35);
        info.setGravity(Gravity.END|Gravity.CENTER_VERTICAL);
        if (!sea && !style.forest && !style.signature) {
            View line=new View(ctx);
            line.setBackgroundColor((style.text & 0xffffff)|0x30000000);
            addView(line,rect(53,458,854,1));
        }
        for (int i=0;i<cells.length;i++) {
            final int slot=i;
            FrameLayout cell=cells[i]=new FrameLayout(ctx);
            cell.setFocusable(true);
            cell.setClickable(true);
            cell.setClipChildren(false);
            if (sea) {
                cell.setRotation(-4.5f);
                addView(cell,rect(66-i*4,104+56*i,366,56));
            } else if (style.dock) addView(cell,rect(54+i*144,325,132,114));
            else if (style.forest) addView(cell,rect(456+(i%2)*231,117+(i/2)*108,219,90));
            else addView(cell,rect(333+(i%3)*196,119+(i/3)*161,180,145));
            ImageView art=icons[i]=new ImageView(ctx);
            art.setScaleType(ImageView.ScaleType.FIT_CENTER);
            cell.addView(art,style.dock?rect(39,13,54,50):style.forest?rect(17,21,48,48):sea?rect(21,10,41,36):rect(20,17,74,60));
            TextView name;
            if (style.dock) {
                name=label(cell,"",17,bold,style.text,8,65,116,38);
                name.setGravity(Gravity.CENTER);
            } else if (style.forest) name=label(cell,"",18,bold,style.text,76,0,128,90);
            else name=label(cell,"",sea?29:19,bold,style.text,
                    sea?73:19,sea?0:88,sea?270:142,sea?56:41);
            if(style.dock || style.forest){
                name.setSingleLine(false);
                name.setMaxLines(2);
            }
            names[i]=name;
            name.setLetterSpacing(sea?-.035f:-.012f);
            if (sea) name.getPaint().setTextSkewX(-.16f);
            name.setAutoSizeTextTypeUniformWithConfiguration(px(sea?17:14),px(sea?30:style.dock?17:20),1,TypedValue.COMPLEX_UNIT_PX);
            cell.setOnClickListener(v->activate(slot));
            cell.setOnLongClickListener(v->{
                if(!library && slot==4 && host.count()>0){
                    showIndex();
                    return true;
                }
                int app=appIndex(slot);
                if (app<0) return false;
                host.pin(app);
                return true;
            });
            cell.setOnFocusChangeListener((v,f)->{
                if (f && !binding) {
                    selected=pageStart()+slot;
                    updateCounter();
                }
                paint(slot,f);
            });
            cell.setOnKeyListener((v,key,event)->move(key,event));
        }
        bind();
        update(new Date(),"","");
    }

    private int px(float n) { return Math.round(n*u); }

    private LayoutParams rect(int x,int y,int w,int h) {
        LayoutParams lp=new LayoutParams(px(w),px(h),Gravity.TOP|Gravity.LEFT);
        lp.leftMargin=px(x);
        lp.topMargin=px(y);
        return lp;
    }

    private TextView label(FrameLayout parent,String text,int size,Typeface face,int color,int x,int y,int w,int h) {
        TextView t=new TextView(getContext());
        t.setText(text);
        t.setTypeface(face);
        t.setTextColor(color);
        t.setTextSize(TypedValue.COMPLEX_UNIT_PX,px(size));
        t.setGravity(Gravity.CENTER_VERTICAL);
        t.setSingleLine();
        t.setEllipsize(TextUtils.TruncateAt.END);
        parent.addView(t,rect(x,y,w,h));
        return t;
    }

    private boolean folderShortcut(){
        return library && host.features()!=null && host.features().folders();
    }

    private String tr(String en,String ms,String id) { return DeckStyle.tr(lang,en,ms,id); }

    void update(Date now,String weather,String next) {
        Locale locale=Locale.forLanguageTag(lang);
        boolean full=android.text.format.DateFormat.is24HourFormat(getContext());
        clock.setText(new SimpleDateFormat(full?"HH:mm":"h:mm",locale).format(now));
        date.setText(new SimpleDateFormat(full?"EEE, d MMMM":"a   ·   EEE, d MMMM",locale).format(now));
        this.weather=weather;
        updateStatus();
        info.setText(next);
    }
    private String weather="";
    private void updateStatus(){
        String more=folderShortcut()?host.features().folderTitle():host.studio()?tr("Settings","Tetapan","Pengaturan"):tr("Quick menu","Menu pantas","Menu cepat");
        status.setText(more+"   ›   "+(weather.isEmpty()?"":"    /    "+weather));
        if (!status.hasFocus() && style.sea) status.setBackground(DeckStyle.box(0xd9041544,px(20),0,0));
    }

    private int pageStart() { return selected/DeckNav.SIZE*DeckNav.SIZE; }
    private int appIndex(int slot) {
        int app=pageStart()+slot;
        return (library || slot<4) && app<host.count() ? app : -1;
    }

    void bind() {
        binding=true;
        if (empty && host.count()>0) selected=0;
        empty=host.count()==0;
        if (library && empty) library=false;
        selected=Math.max(0,Math.min(selected,(library?host.count():6)-1));
        Features features=host.features();
        boolean minimal=style.quiet || features!=null && features.minimal();
        updateStatus();
        brand.setVisibility(minimal&&!library?INVISIBLE:VISIBLE);
        counter.setVisibility(minimal&&!library&&!empty?INVISIBLE:VISIBLE);
        String all=tr("All apps","Semua aplikasi","Semua aplikasi");
        brand.setText(library?all+"   ·   "+(1+selected/DeckNav.SIZE)+" / "+(1+(host.count()-1)/DeckNav.SIZE):"glass tv");
        for(int i=0;i<cells.length;i++){
            int app=appIndex(i);
            keys[i]=app<0?null:host.key(app);
            boolean show=app>=0 || (!library && (i==5 || (i==4 && !empty)));
            cells[i].setVisibility(show?VISIBLE:INVISIBLE);
            if (!show) { icons[i].setImageDrawable(null); continue; }
            String text=app>=0?host.label(app):i==4?all+" · "+host.count():
                    tr("Settings","Tetapan","Pengaturan");
            if(!minimal && app>=0 && host.pinned(app)) text="★ "+text;
            names[i].setText(style.sea?text.toUpperCase(Locale.forLanguageTag(lang)):text);
            cells[i].setContentDescription(text);
            int mode=app>=0 && features!=null?features.icon(keys[i]):0;
            Drawable icon=mode==FeatureRules.LETTER?new LetterIcon(host.label(app),style.accent):
                    app>=0?host.art(app):getContext().getDrawable(i==4?R.drawable.glass_library:R.drawable.glass_controls);
            if (icon!=null && icon.getConstantState()!=null) icon=icon.getConstantState().newDrawable(getResources());
            icons[i].setImageDrawable(icon);
            paint(i,cells[i].hasFocus());
        }
        binding=false;
        updateCounter();
    }

    void updateIcon(String id,Drawable drawable) {
        for(int i=0;i<keys.length;i++) if(id.equals(keys[i]) && !(icons[i].getDrawable() instanceof LetterIcon)) {
            Drawable.ConstantState state=drawable.getConstantState();
            icons[i].setImageDrawable(state==null?drawable:state.newDrawable(getResources()));
        }
    }

    private void paint(int slot,boolean focused) {
        FrameLayout cell=cells[slot];
        int foreground=focused?style.selected:style.text;
        names[slot].setTextColor(foreground);
        names[slot].setVisibility(style.quiet && !focused && !library && appIndex(slot)>=0?INVISIBLE:VISIBLE);
        if (appIndex(slot)<0) icons[slot].setColorFilter(foreground);
        else LetterIcon.style(icons[slot],host.features()==null?0:host.features().icon(keys[slot]));
        Drawable art=icons[slot].getDrawable();
        if(art instanceof LetterIcon)((LetterIcon)art).focus(focused&&!style.sea,style.selected);
        if (style.sea) {
            cell.setBackground(focused?new Blade():null);
        } else {
            cell.setBackground(DeckStyle.box(focused?style.accent:style.tile,px(style.forest?45:style.dock?24:16),
                    focused?px(3):style.signature&&!style.quiet?px(1):0,
                    focused?style.text:"kaca".equals(style.look)?0xddffffff:(style.accent&0xffffff)|0x55000000));
        }
        cell.animate().cancel();
        float lift=style.sea&&focused?px(13):0;
        float scale=!style.sea&&focused?1.035f:1f;
        if (motion && cell.isLaidOut()) cell.animate().translationX(lift).scaleX(scale).scaleY(scale).setDuration(130).start();
        else {cell.setTranslationX(lift);cell.setScaleX(scale);cell.setScaleY(scale);}
    }

    private void updateCounter() {
        if(empty) {
            counter.setText(tr("No apps visible · Open Settings","Tiada aplikasi · Buka Tetapan","Aplikasi kosong · Buka Pengaturan"));
            return;
        }
        int count=library?host.count():Math.min(4,host.count())+2;
        int at=library || selected<4?selected:count-6+selected;
        String hint=!library && selected==5?tr("OK for settings","OK untuk tetapan","OK untuk pengaturan"):
                !library && selected==4?tr("OK to browse · Hold OK for A–Z","OK untuk lihat · Tahan OK untuk A–Z","OK untuk lihat · Tahan OK untuk A–Z"):
                library && host.count()>6 ? (style.dock?"←   →   ":"↑   ↓   ")+tr("Hold OK for options","Tahan OK untuk pilihan","Tahan OK untuk opsi") :
                tr("Hold OK for options","Tahan OK untuk pilihan","Tahan OK untuk opsi");
        counter.setText(String.format(Locale.ROOT,"%02d  /  %02d     ·     %s",at+1,count,hint));
    }

    private void activate(int slot) {
        int app=appIndex(slot);
        if (app>=0) host.open(app,cells[slot]);
        else if (slot==4 && host.count()>0) {
            openLibrary();
        } else if (slot==5) host.settings();
        else android.widget.Toast.makeText(getContext(),tr("No TV apps installed","Tiada aplikasi TV","Belum ada aplikasi TV"),android.widget.Toast.LENGTH_SHORT).show();
    }

    private void showIndex(){
        AppIndex index=new AppIndex(Locale.forLanguageTag(lang));
        for(int i=0;i<host.count();i++)index.add(host.key(i),host.label(i));
        if(index.labels.size()<=36 || index.groups.size()<2){
            showGroup(index,null);
            return;
        }
        String[] groups=index.groups.keySet().toArray(new String[0]);
        String[] rows=new String[groups.length];
        for(int i=0;i<groups.length;i++)rows[i]=groups[i]+"    ·    "+index.groups.get(groups[i]).size();
        new android.app.AlertDialog.Builder(getContext())
                .setTitle(tr("All apps","Semua aplikasi","Semua aplikasi")+"   ·   A–Z")
                .setItems(rows,(dialog,which)->showGroup(index,groups[which])).show();
    }

    private void showGroup(AppIndex index,String group){
        java.util.List<String> ids=index.sorted(group);
        String[] rows=new String[ids.size()];
        for(int i=0;i<rows.length;i++)rows[i]=index.labels.get(ids.get(i));
        new android.app.AlertDialog.Builder(getContext())
                .setTitle(tr("All apps","Semua aplikasi","Semua aplikasi")+"   ·   "+(group==null?"A–Z":group))
                .setItems(rows,(dialog,which)->{
                    for(int i=0;i<host.count();i++)if(ids.get(which).equals(host.key(i))){
                        openLibrary(i);
                        return;
                    }
                    android.widget.Toast.makeText(getContext(),tr("App unavailable","Aplikasi tiada","Aplikasi tidak tersedia"),
                            android.widget.Toast.LENGTH_SHORT).show();
                }).show();
    }

    private void openLibrary(){openLibrary(0);}

    void openLibrary(int index){
        if(index<0 || index>=host.count())return;
        homeSlot=4;
        library=true;
        selected=index;
        bind();
        focusCurrent();
    }

    private boolean move(int key,KeyEvent event) {
        int dx=key==KeyEvent.KEYCODE_DPAD_LEFT?-1:key==KeyEvent.KEYCODE_DPAD_RIGHT?1:0;
        int dy=key==KeyEvent.KEYCODE_DPAD_UP?-1:key==KeyEvent.KEYCODE_DPAD_DOWN?1:0;
        int page=key==KeyEvent.KEYCODE_PAGE_DOWN || key==KeyEvent.KEYCODE_CHANNEL_DOWN?1:
                key==KeyEvent.KEYCODE_PAGE_UP || key==KeyEvent.KEYCODE_CHANNEL_UP?-1:0;
        if (dx==0 && dy==0 && (!library || page==0)) return false;
        if (event.getAction()!=KeyEvent.ACTION_DOWN) return true;
        int cols=style.sea?1:style.dock?6:style.forest?2:3;
        if(empty) {
            if(dy<0)status.requestFocus();
            return true;
        }
        if (style.sea && dx!=0) {
            if (event.getRepeatCount()==0) host.tools();
            return true;
        }
        if (dy<0 && (style.dock || selected<cols)) { status.requestFocus(); return true; }
        int next=page!=0?DeckNav.page(selected,host.count(),page):library ? DeckNav.library(selected,cols,host.count(),dx,dy)
                : DeckNav.home(selected,cols,host.count(),dx,dy);
        if (next<0) {status.requestFocus();return true;}
        if (next!=selected) {
            int before=pageStart();
            selected=next;
            if (before!=pageStart()) bind();
            focusCurrent();
        }
        return true;
    }

    void focusCurrent() {
        if (!library && selected>=host.count() && selected<4) selected=host.count()==0?5:4;
        if (!cells[selected%6].requestFocus() && isAttachedToWindow()) cells[5].requestFocus();
        if (!isAttachedToWindow()) paint(selected%6,true);
        updateCounter();
    }

    boolean back() {
        if (!library && !status.hasFocus()) return false;
        if (library) {library=false;selected=homeSlot;bind();}
        focusCurrent();
        return true;
    }

    void first() {
        library=false;
        selected=0;
        bind();
        focusCurrent();
    }

    private static final class Blade extends android.graphics.drawable.Drawable {
        final android.graphics.Paint paint=new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        final android.graphics.Path path=new android.graphics.Path();
        @Override protected void onBoundsChange(android.graphics.Rect bounds) {
            float w=bounds.width(), h=bounds.height();
            path.reset();
            path.moveTo(.045f*w,.09f*h);path.lineTo(w,0);path.lineTo(.92f*w,.94f*h);path.lineTo(.015f*w,h);path.close();
        }
        @Override public void draw(android.graphics.Canvas c) {
            paint.setColor(0xffff4567);
            c.save();c.translate(-getBounds().width()*.032f,0);c.drawPath(path,paint);c.restore();
            paint.setColor(0xfff8fdff);c.drawPath(path,paint);
        }
        @Override public void setAlpha(int alpha) {paint.setAlpha(alpha);}
        @Override public void setColorFilter(android.graphics.ColorFilter f) {paint.setColorFilter(f);}
        @Override public int getOpacity() {return android.graphics.PixelFormat.TRANSLUCENT;}
    }
}
