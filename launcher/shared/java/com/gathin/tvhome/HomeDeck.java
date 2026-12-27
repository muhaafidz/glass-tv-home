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
        default ShortcutStyle shortcuts(){
            Features f=features();
            return f==null?ShortcutStyle.ORIGINAL:f.shortcuts();
        }
        int count();
        String label(int index);
        Drawable art(int index);
        default Drawable cachedArt(int index){return null;}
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
    private ShortcutStyle options;
    private final View halo;
    private final FocusTint tint;
    private final TextView[] badges=new TextView[DeckNav.SIZE];
    private final int[] geometry={-1,-1,-1,-1,-1,-1};
    private final Drawable[] resting=new Drawable[DeckNav.SIZE], active=new Drawable[DeckNav.SIZE];
    private final android.view.animation.Interpolator liftCurve=new android.view.animation.DecelerateInterpolator();
    private final Runnable loadVisible=this::loadVisibleArtwork;
    private final int[] colours=new int[DeckNav.SIZE];
    private final LayoutParams[] originalArt=new LayoutParams[DeckNav.SIZE];
    private final LayoutParams[] originalNames=new LayoutParams[DeckNav.SIZE];
    private int selected, homeSlot;
    private int shortcuts(){return Math.min(options.capacity,host.count());}
    private int pageNumber(){return selected/DeckNav.SIZE;}
    private int homePage(){return pageNumber()*4;}
    private int homeCount(){return Math.min(4,shortcuts()-homePage());}
    private boolean library;
    private boolean empty=true;
    private boolean binding;
    private final String[] keys=new String[6];
    String focusedKey(){return keys[selected%6];}
    void restore(String key){
        if(key!=null) for(int i=0;i<host.count();i++) if(key.equals(host.key(i))){
            if(!library && i>=Math.min(host.shortcuts().capacity,host.count())){
                homeSlot=pageStart()+4;
                library=true;
            }
            selected=library?i:DeckNav.homePosition(i);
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
        tint=new FocusTint(ctx);
        halo=new View(ctx);
        addView(tint,new LayoutParams(-1,-1));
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
            if(f){tint.select(0);halo.setVisibility(INVISIBLE);}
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
        halo.setVisibility(INVISIBLE);
        addView(halo,rect(0,0,1,1));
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
            art.setOutlineProvider(new android.view.ViewOutlineProvider(){
                @Override public void getOutline(View v, android.graphics.Outline o){
                    o.setRoundRect(0,0,v.getWidth(),v.getHeight(),px(style.sea?6:10));
                }
            });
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
            originalArt[i]=(LayoutParams)art.getLayoutParams();
            originalNames[i]=(LayoutParams)name.getLayoutParams();
            names[i]=name;
            TextView badge=badges[i]=label(cell,"★",13,bold,0xffffe2a2,
                    sea?277:style.forest?169:style.dock?99:146,sea?17:10,22,22);
            badge.setGravity(Gravity.CENTER);
            badge.setBackground(DeckStyle.box(0xe60b1422,px(11),0,0));
            badge.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
            int radius=px(style.forest?45:style.dock?24:16);
            resting[i]=sea?null:DeckStyle.box(style.tile,radius,style.signature&&!style.quiet?px(1):0,
                    "kaca".equals(style.look)?0xddffffff:(style.accent&0xffffff)|0x55000000);
            active[i]=sea?new Blade():DeckStyle.box(style.accent,radius,px(3),style.text);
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
        if(!library)return slot<homeCount()?homePage()+slot:-1;
        int app=pageStart()+slot;
        return app<host.count()?app:-1;
    }

    void bind(){bind(false);}

    // On rapid page changes only the final page should enqueue missing artwork.
    private void loadVisibleArtwork(){
        for(int i=0;i<cells.length;i++){
            int app=appIndex(i);
            if(app<0 || keys[i]==null || icons[i].getDrawable()!=null || !keys[i].equals(host.key(app)))continue;
            Drawable art=host.art(app);
            if(art!=null)updateIcon(keys[i],art);
        }
    }
    @Override protected void onDetachedFromWindow(){
        removeCallbacks(loadVisible);
        super.onDetachedFromWindow();
    }
    private void bind(boolean paging) {
        removeCallbacks(loadVisible);
        boolean defer=paging && isAttachedToWindow();
        binding=true;
        options=host.shortcuts();
        tint.select(0);
        halo.setVisibility(INVISIBLE);
        if (empty && host.count()>0) selected=0;
        empty=host.count()==0;
        if (library && empty) library=false;
        if(library)selected=Math.max(0,Math.min(selected,host.count()-1));
        else{
            selected=Math.min(pageStart(),DeckNav.lastPage(shortcuts()))+selected%DeckNav.SIZE;
            if(empty)selected=5;
            else if(selected%6<4 && selected%6>=homeCount())selected=pageStart()+homeCount()-1;
        }
        Features features=host.features();
        boolean minimal=style.quiet || features!=null && features.minimal();
        updateStatus();
        boolean multiple=!library && shortcuts()>4;
        brand.setVisibility(minimal&&!library?INVISIBLE:VISIBLE);
        counter.setVisibility(minimal&&!library&&!empty&&!multiple?INVISIBLE:VISIBLE);
        String all=tr("All apps","Semua aplikasi","Semua aplikasi");
        brand.setText(library?all+"   ·   "+(1+selected/DeckNav.SIZE)+" / "+(1+(host.count()-1)/DeckNav.SIZE):multiple?
                "glass tv   ·   "+(1+pageNumber())+" / "+(1+(shortcuts()-1)/4):"glass tv");
        for(int i=0;i<cells.length;i++){
            int app=appIndex(i);
            keys[i]=app<0?null:host.key(app);
            boolean show=app>=0 || (!library && (i==5 || (i==4 && !empty)));
            cells[i].setVisibility(show?VISIBLE:INVISIBLE);
            if (!show) { icons[i].setImageDrawable(null); continue; }
            String text=app>=0?host.label(app):i==4?all+" · "+host.count():
                    tr("Settings","Tetapan","Pengaturan");
            boolean pinned=!minimal && options.stars && app>=0 && host.pinned(app);
            boolean badge=pinned && options.presentation!=ShortcutStyle.DEFAULT;
            badges[i].setVisibility(badge?VISIBLE:INVISIBLE);
            if(pinned && !badge)text="★ "+text;
            names[i].setText(style.sea?text.toUpperCase(Locale.forLanguageTag(lang)):text);
            cells[i].setContentDescription(badge?"★ "+text:text);
            int mode=app>=0 && features!=null?features.icon(keys[i]):0;
            Drawable icon=mode==FeatureRules.LETTER?new LetterIcon(host.label(app),style.accent):
                    app>=0?(defer?host.cachedArt(app):host.art(app)):getContext().getDrawable(i==4?R.drawable.glass_library:R.drawable.glass_controls);
            if (icon!=null && icon.getConstantState()!=null) icon=icon.getConstantState().newDrawable(getResources());
            arrange(i,app>=0);
            icons[i].setImageDrawable(icon);
            colours[i]=options.glow || options.adaptive?FocusHalo.sample(icon,style.accent):style.accent;
            paint(i,cells[i].hasFocus());
        }
        binding=false;
        if(defer)postDelayed(loadVisible,55);
        updateCounter();
    }

    private void arrange(int slot,boolean app){
        int mode=app?options.presentation:ShortcutStyle.DEFAULT;
        if(geometry[slot]==mode)return;
        geometry[slot]=mode;
        ImageView image=icons[slot];
        boolean banner=mode==ShortcutStyle.BANNERS;
        image.setClipToOutline(banner);
        LayoutParams art=originalArt[slot],name=originalNames[slot];
        if(app && options.presentation==ShortcutStyle.ICONS){
            art=style.sea?rect(146,6,44,44):style.dock?rect(34,25,64,64):
                    style.forest?rect(77,13,64,64):rect(47,29,86,86);
        }else if(app && options.presentation==ShortcutStyle.BANNERS){
            if(style.sea){art=rect(20,7,75,42);name=rect(106,0,238,56);}
            else if(style.forest){art=rect(16,19,92,52);name=rect(116,0,92,90);}
            else if(style.dock){art=rect(6,6,120,68);name=rect(6,74,120,35);}
            else {art=rect(7,7,166,93);name=rect(13,100,154,39);}
        }
        icons[slot].setLayoutParams(art);
        names[slot].setLayoutParams(name);
    }

    private void highlight(int slot){
        tint.select(options.adaptive && appIndex(slot)>=0?colours[slot]:0);
        if(!options.glow || appIndex(slot)<0){halo.setVisibility(INVISIBLE);return;}
        LayoutParams box=(LayoutParams)cells[slot].getLayoutParams();
        int pad=px(style.sea?10:18);
        LayoutParams lp=new LayoutParams(box.width+2*pad,box.height+2*pad,box.gravity);
        lp.leftMargin=box.leftMargin-pad+(style.sea?px(13):0);
        lp.topMargin=box.topMargin-pad;
        halo.setLayoutParams(lp);
        halo.setRotation(cells[slot].getRotation());
        halo.setBackground(new FocusHalo(colours[slot],pad,px(style.forest?45:style.dock?24:style.sea?3:16)));
        halo.setVisibility(VISIBLE);
    }

    void updateIcon(String id,Drawable drawable) {
        for(int i=0;i<keys.length;i++) if(id.equals(keys[i]) && !(icons[i].getDrawable() instanceof LetterIcon)) {
            Drawable.ConstantState state=drawable.getConstantState();
            icons[i].setImageDrawable(state==null?drawable:state.newDrawable(getResources()));
            if(options.presentation==ShortcutStyle.ICONS || style.quiet && !library && !cells[i].hasFocus())
                names[i].setVisibility(INVISIBLE);
            if(options.glow || options.adaptive){
                colours[i]=FocusHalo.sample(drawable,style.accent);
                if(cells[i].hasFocus())highlight(i);
            }
        }
    }

    private void paint(int slot,boolean focused) {
        FrameLayout cell=cells[slot];
        int foreground=focused?style.selected:style.text;
        names[slot].setTextColor(foreground);
        boolean hide=options.presentation==ShortcutStyle.ICONS || (style.quiet && !focused && !library);
        names[slot].setVisibility(hide && appIndex(slot)>=0 && icons[slot].getDrawable()!=null?INVISIBLE:VISIBLE);
        if(focused)highlight(slot);
        else if(!binding && selected%6==slot)halo.setVisibility(INVISIBLE);
        if (appIndex(slot)<0) icons[slot].setColorFilter(foreground);
        else LetterIcon.style(icons[slot],host.features()==null?0:host.features().icon(keys[slot]));
        Drawable art=icons[slot].getDrawable();
        if(art instanceof LetterIcon)((LetterIcon)art).focus(focused&&!style.sea,style.selected);
        Drawable background=focused?active[slot]:resting[slot];
        if(cell.getBackground()!=background)cell.setBackground(background);
        cell.animate().cancel();
        float lift=style.sea&&focused?px(13):0;
        float scale=!style.sea&&focused?1.035f:1f;
        if (motion && !options.light && !binding && cell.isLaidOut()) cell.animate()
                .translationX(lift).scaleX(scale).scaleY(scale).setInterpolator(liftCurve)
                .setDuration(focused?145:95).start();
        else {cell.setTranslationX(lift);cell.setScaleX(scale);cell.setScaleY(scale);}
    }

    private void updateCounter() {
        if(empty) {
            counter.setText(tr("No apps visible · Open Settings","Tiada aplikasi · Buka Tetapan","Aplikasi kosong · Buka Pengaturan"));
            return;
        }
        int count=library?host.count():shortcuts()+2;
        int slot=selected%6;
        int at=library?selected:slot<4?homePage()+slot:count-6+slot;
        boolean expanded=!library && shortcuts()>4;
        if(expanded && (style.quiet || host.features()!=null && host.features().minimal())){
            counter.setText((pageNumber()+1)+" / "+(1+(shortcuts()-1)/4)+(style.dock?"    ←   →":"    ↑   ↓"));
            return;
        }
        String hint=!library && slot==5?tr("OK for settings","OK untuk tetapan","OK untuk pengaturan"):
                !library && slot==4?tr("OK to browse · Hold OK for A–Z","OK untuk lihat · Tahan OK untuk A–Z","OK untuk lihat · Tahan OK untuk A–Z"):
                options.presentation==ShortcutStyle.ICONS?host.label(at):
                (library && host.count()>6 || !library && shortcuts()>4) ? (style.dock?"←   →   ":"↑   ↓   ")+tr("Hold OK for options","Tahan OK untuk pilihan","Tahan OK untuk opsi") :
                tr("Hold OK for options","Tahan OK untuk pilihan","Tahan OK untuk opsi");
        if(expanded && slot>=4)counter.setText(hint);
        else counter.setText(String.format(Locale.ROOT,"%02d  /  %02d     ·     %s",at+1,expanded?shortcuts():count,hint));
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
        homeSlot=pageStart()+4;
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
        if (dx==0 && dy==0 && (page==0 || !library && shortcuts()<=4)) return false;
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
        int next;
        if(library)next=page!=0?DeckNav.page(selected,host.count(),page):DeckNav.library(selected,cols,host.count(),dx,dy);
        else next=page!=0?DeckNav.shortcutPage(selected,shortcuts(),page):DeckNav.shortcuts(selected,cols,shortcuts(),dx,dy);
        if (next<0) {status.requestFocus();return true;}
        if (next!=selected) {
            int before=pageStart();
            selected=next;
            if (before!=pageStart()) bind(true);
            focusCurrent();
        }
        return true;
    }

    void focusCurrent() {
        if(!library && selected%6<4 && selected%6>=homeCount())selected=pageStart()+(empty?5:4);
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
