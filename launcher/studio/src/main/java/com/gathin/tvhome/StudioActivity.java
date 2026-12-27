package com.gathin.tvhome;

import android.app.*;
import android.content.*;
import android.content.pm.*;
import android.graphics.drawable.Drawable;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.widget.Toast;
import java.io.*;
import java.util.*;
import java.util.concurrent.*;

/** Local-only TV launcher. No analytics, network clients, installation or system modifications. */
public final class StudioActivity extends Activity implements HomeDeck.Host {
    private SharedPreferences prefs;
    private HomeDeck deck;
    private AppActions actions;
    private List<Tile> catalog=Collections.emptyList();
    private final ArtworkCache icons=new ArtworkCache();
    private final Map<String,Tile> byKey=new HashMap<>();
    private final Set<String> loading=new HashSet<>();
    private final AppActions.Host host=new AppActions.Host(){
        public List<String> visible(){
            List<String> keys=new ArrayList<>();
            for(Tile app:apps)keys.add(app.key);
            return keys;
        }
        public String label(String key){
            Tile tile=byKey.get(key);
            return tile==null?null:tile.label;
        }
        public boolean inCatalog(String key){return !catalogReady || byKey.containsKey(key);}
        public boolean startupAllowed(){return catalogReady && prefs.getBoolean("ready",false);}
        public void refreshCatalog(){refresh();}
        public void featureChanged(){
            icons.configure(actions.features.light());
            deck.bind();
        }
        public void launch(String id){
            int index=visible().indexOf(id);
            if(index>=0)open(index,deck);
        }
        public void changed(String focus){
            apps=new ArrayList<>(catalog);
            actions.model.apply(apps,app->app.key);
            deck.restore(focus);
        }
    };
    private Dialog prompt;
    private String language, look;
    private boolean reduced;
    private List<Tile> apps = Collections.emptyList();
    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private volatile int generation;
    private boolean catalogReady;
    public Features features(){return actions.features;}
    private void tryStartup(){
        if(catalogReady)actions.features.tryStartup(prefs.getBoolean("ready",false),false);
    }
    @Override public void onWindowFocusChanged(boolean focused){
        super.onWindowFocusChanged(focused);
        if(focused)tryStartup();
    }
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable tick = new Runnable() {
        public void run() {
            deck.update(new Date(), "", "");
            handler.postDelayed(this,60000-System.currentTimeMillis()%60000);
        }
    };
    private final BroadcastReceiver packages = new BroadcastReceiver() {
        public void onReceive(Context context, Intent intent) {
            if(Intent.ACTION_PACKAGE_REMOVED.equals(intent.getAction()) && intent.getBooleanExtra(Intent.EXTRA_REPLACING,false))return;
            ++generation;
            handler.removeCallbacks(reload);
            handler.postDelayed(reload,180);
        }
    };

    private String tr(String en,String ms,String id) { return DeckStyle.tr(language,en,ms,id); }

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        if(Build.VERSION.SDK_INT>=33)getOnBackInvokedDispatcher().registerOnBackInvokedCallback(
                android.window.OnBackInvokedDispatcher.PRIORITY_DEFAULT,this::back);
        prefs=getSharedPreferences("home",MODE_PRIVATE);
        language=prefs.getString("language",Locale.getDefault().getLanguage());
        if (!"ms".equals(language) && !"id".equals(language)) language="en";
        look=prefs.getString("look","lautan");
        reduced=prefs.getBoolean("reduced",!android.animation.ValueAnimator.areAnimatorsEnabled());
        drawHome();
        if (!prefs.getBoolean("ready",false)) setup();
    }

    private void drawHome() {
        String focus=deck==null?null:deck.focusedKey();
        actions=new AppActions(this,language,host);
        icons.configure(actions.features.light());
        apps=new ArrayList<>(catalog);
        actions.model.apply(apps,app->app.key);
        deck=new HomeDeck(this,new DeckStyle(look,color(look),DeckStyle.arrangement(this,look)),language,!reduced,this);
        setContentView(deck);
        deck.restore(focus);
        handler.removeCallbacks(tick);
        tick.run();
    }

    private void setup() {
        prompt=Welcome.show(this,true,false,language,look,reduced,(lang,style,reduce,unused,online)->{
            language=lang;
            look=style;
            reduced=reduce;
            prefs.edit().putString("language",lang).putString("look",look)
                    .putBoolean("reduced",reduce).putBoolean("ready",true).apply();
            drawHome();
        },()->prefs.edit().putBoolean("ready",true).apply());
    }

    private static final class Tile {
        final ResolveInfo activity;
        final String label, key, source;
        final ComponentName component;
        Tile(ResolveInfo info, PackageManager pm) {
            activity=info;
            component=new ComponentName(info.activityInfo.packageName,info.activityInfo.name);
            key=component.flattenToString();
            source=info.activityInfo.applicationInfo.sourceDir;
            label=info.loadLabel(pm).toString().replaceAll("[\\p{Cc}\\p{Cf}\\p{Zl}\\p{Zp}]"," ").trim();
        }
    }

    private final Runnable reload=this::refresh;
    private void refresh() {
        if(isDestroyed()||worker.isShutdown())return;
        catalogReady=false;
        Map<String,Tile> previous=new HashMap<>(byKey);
        int request=++generation;
        worker.execute(()->{
            if(request!=generation)return;
            PackageManager pm=getPackageManager();
            Intent query=new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER);
            List<Tile> found=new ArrayList<>();
            Set<String> seen=new HashSet<>();
            List<ResolveInfo> resolved;
            try{resolved=pm.queryIntentActivities(query,0);}
            catch(RuntimeException unavailable){
                // Keep the last good catalog. A failed query must not trigger startup or forget pins.
                android.util.Log.w("GlassTV","Catalog unavailable",unavailable);
                return;
            }
            for (ResolveInfo info:resolved) {
                if (info==null || info.activityInfo==null || info.activityInfo.applicationInfo==null || !info.activityInfo.exported || getPackageName().equals(info.activityInfo.packageName)) continue;
                if(request!=generation)return;
                String key=new ComponentName(info.activityInfo.packageName,info.activityInfo.name).flattenToString();
                if(!seen.add(key))continue;
                Tile cached=previous.get(key);
                try {found.add(cached!=null && Objects.equals(cached.source,info.activityInfo.applicationInfo.sourceDir)
                        ?cached:new Tile(info,pm));}
                catch(RuntimeException missingLabel) {
                    android.util.Log.w("GlassTV","Skipping unavailable TV activity",missingLabel);
                }
            }
            found.sort(Comparator.comparing(a->a.label,String.CASE_INSENSITIVE_ORDER));
            handler.post(()->{
                if (request!=generation || isDestroyed()) return;
                boolean same=found.size()==catalog.size();
                for(int i=0;same && i<found.size();i++){
                    Tile a=found.get(i),b=catalog.get(i);
                    same=a.key.equals(b.key) && a.label.equals(b.label) && Objects.equals(a.source,b.source);
                }
                catalogReady=true;
                if(same){tryStartup();return;}
                catalog=found;
                byKey.clear();
                for(Tile tile:found)byKey.put(tile.key,tile);
                host.changed(deck.focusedKey());
                tryStartup();
            });
        });
    }

    public int count(){return apps.size();}
    public String key(int i){return apps.get(i).key;}
    public boolean pinned(int i){return actions.model.pinned(key(i));}
    public boolean studio(){return true;}
    public String label(int i){return apps.get(i).label;}
    private String artToken(Tile app,boolean banner){
        return (banner?"banner/":"icon/")+icons.limit(banner)+"/"+app.key+"@"+app.source;
    }
    public Drawable cachedArt(int i){
        return icons.get(artToken(apps.get(i),actions.features.presentation()==ShortcutStyle.BANNERS));
    }
    public Drawable art(int i){
        Tile app=apps.get(i);
        boolean banner=actions.features.presentation()==ShortcutStyle.BANNERS;
        String token=artToken(app,banner);
        int bannerLimit=icons.limit(true),iconLimit=icons.limit(false);
        Drawable icon=icons.get(token);
        if(icon==null && loading.add(token)) worker.execute(()->{
            Drawable result=null;
            if(banner)try{result=app.activity.activityInfo.loadBanner(getPackageManager());}
            catch(RuntimeException unavailable){/* Fall back to the app icon. */}
            boolean wide=result!=null;
            if(!wide)try {result=app.activity.loadIcon(getPackageManager());}
            catch(RuntimeException unavailable){result=getPackageManager().getDefaultActivityIcon();}
            Drawable image=ArtworkCache.fit(result,getResources(),wide?bannerLimit:iconLimit);
            if(image==null && wide)try{
                image=ArtworkCache.fit(app.activity.loadIcon(getPackageManager()),getResources(),iconLimit);
            }catch(RuntimeException ignored){}
            final Drawable loaded=image!=null?image:ArtworkCache.fit(getPackageManager().getDefaultActivityIcon(),getResources(),iconLimit);
            handler.post(()->{
                loading.remove(token);
                if(isDestroyed() || actions.features.safe() || loaded==null || byKey.get(app.key)!=app || bannerLimit!=icons.limit(true))return;
                icons.put(token,loaded);
                if(banner==(actions.features.presentation()==ShortcutStyle.BANNERS))deck.updateIcon(app.key,loaded);
            });
        });
        return icon;
    }
    public void pin(int i){actions.show(key(i));}
    public void open(int i, View source) {
        try {
            startActivity(Intent.makeMainActivity(apps.get(i).component)
                    .setFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED));
        } catch (ActivityNotFoundException | SecurityException e) {
            Toast.makeText(this,tr("App unavailable","Aplikasi tiada","Aplikasi tidak tersedia"),Toast.LENGTH_SHORT).show();
            refresh();
        }
    }

    public void tools(){ settings(); }
    private String color(String layout){
        return prefs.getString(layout,DeckStyle.colors(layout)[0]);
    }
    public void settings(){ settings(0); }

    private void settings(int focus) {
        String[] rows={
            tr("Layout","Susun atur","Tata letak"),
            tr("Colour","Warna","Warna"),
            tr("Reduce motion","Kurangkan gerakan","Kurangi gerakan")+"  ·  "+(reduced?tr("On","Aktif","Aktif"):tr("Off","Mati","Mati")),
            actions.features.heading(),
            tr("My apps","Aplikasi saya","Aplikasi saya"),
            tr("Hidden apps","Aplikasi tersembunyi","Aplikasi tersembunyi")+"  ·  "+actions.model.hidden.size(),
            tr("Default home","Pelancar utama","Peluncur utama"),
            tr("Run setup again","Ulang persediaan","Ulang pengaturan"),
            tr("Licences","Lesen","Lisensi")
        };
        String[] notes={
            tr("Browse layouts. Press OK to apply or Back to cancel.","Pilih susun atur. OK untuk guna, Kembali untuk batal.","Pilih tata letak. OK untuk terapkan, Kembali untuk batal."),
            tr("Each layout remembers its colour.","Warna disimpan bagi setiap susun atur.","Warna disimpan untuk tiap tata letak."),
            tr("Turn off focus animations.","Matikan animasi fokus.","Matikan animasi fokus."),
            tr("Home shortcuts, folders, icons and startup app.","Pintasan utama, folder, ikon dan aplikasi mula.","Pintasan beranda, folder, ikon dan aplikasi awal."),
            tr("Hold OK on an app to pin, move or hide it.","Tahan OK untuk semat, pindah atau sembunyi.","Tahan OK untuk pin, pindah atau sembunyikan."),
            tr("Choose a hidden app to restore it.","Pilih aplikasi untuk dipaparkan semula.","Pilih aplikasi untuk ditampilkan kembali."),
            tr("Choose your launcher in Android settings if supported.","Pilih pelancar dalam tetapan Android jika disokong.","Pilih peluncur di pengaturan Android jika didukung."),
            tr("Language, layout and motion.","Bahasa, susun atur dan gerakan.","Bahasa, tata letak dan gerakan."),
            "Glass TV Studio 8.0   /   MIT   ·   Outfit OFL"
        };
        // Keep action IDs stable when App layout is available next to Colour.
        int[] order=DeckStyle.signature(look)?new int[]{0,1,9,2,3,4,5,6,7,8}:new int[]{0,1,2,3,4,5,6,7,8};
        String[] menu=new String[order.length];
        int selected=0;
        for(int n=0;n<order.length;n++){
            menu[n]=order[n]==9?ControlPanel.arrangementTitle(language):rows[order[n]];
            if(order[n]==focus)selected=n;
        }
        prompt=ControlPanel.show(this,"Glass TV Studio",menu,selected,
                (panel,row)->panel.preview(look,color(look),null,ControlPanel.name(look)+"   /   "+ControlPanel.name(color(look)),
                        order[row]==9?tr("Grid, dock or two columns","Grid, dok atau dua lajur","Kisi, dok atau dua kolom"):notes[order[row]]),row->{
            int i=order[row];
            switch(i){
                case 0: case 1:
                    boolean layouts=i==0;
                    String[] values=layouts?DeckStyle.LOOKS:DeckStyle.colors(look);
                    String current=layouts?look:color(look);
                    prompt=ControlPanel.show(this,rows[i],ControlPanel.names(values,current),Arrays.asList(values).indexOf(current),
                            (panel,n)->{
                                String layout=layouts?values[n]:look;
                                String palette=layouts?color(layout):values[n];
                                panel.preview(layout,palette,null,ControlPanel.name(layout)+"   /   "+ControlPanel.name(palette),layouts?notes[0]:tr("Browse colours. Press OK to apply or Back to cancel.","Pilih warna. OK untuk guna, Kembali untuk batal.","Pilih warna. OK untuk terapkan, Kembali untuk batal."));
                            },n->{
                                if(layouts)look=values[n];
                                prefs.edit().putString(layouts?"look":look,values[n]).apply();
                                drawHome();
                                settings(i);
                            });
                    prompt.setOnCancelListener(d->settings(i));
                    break;
                case 2:
                    reduced=!reduced;
                    prefs.edit().putBoolean("reduced",reduced).apply();
                    drawHome();
                    settings(i);
                    break;
                case 3: actions.features.open(()->settings(3)); break;
                case 4: actions.manage(()->settings(4)); break;
                case 5: actions.restore(()->settings(5)); break;
                case 6:
                    for(String action:new String[]{Settings.ACTION_HOME_SETTINGS,Settings.ACTION_SETTINGS}) {
                        try {startActivity(new Intent(action));return;}
                        catch(ActivityNotFoundException | SecurityException ignored){}
                    }
                    Toast.makeText(this,tr("Unavailable","Tiada","Tidak tersedia"),Toast.LENGTH_SHORT).show();
                    break;
                case 7: setup(); break;
                case 8: notices(); break;
                case 9:
                    prompt=ControlPanel.arrange(this,language,look,color(look),()->{drawHome();settings(9);});
                    prompt.setOnCancelListener(dialog->settings(9));
                    break;
            }
        });
    }

    private void notices() {
        StringBuilder content=new StringBuilder();
        for(String name:new String[]{"Glass-TV-MIT.txt","Outfit-OFL.txt"}) {
            try (BufferedReader reader=new BufferedReader(new InputStreamReader(getAssets().open(name)))) {
                String line;
                while((line=reader.readLine())!=null) content.append(line).append('\n');
            } catch(IOException e) {content.append(name);}
        }
        prompt=new AlertDialog.Builder(this).setTitle("Glass TV Studio 8").setMessage(content)
                .setPositiveButton(android.R.string.ok,null).show();
    }

    private void back(){
        if(!deck.back() && !moveTaskToBack(true))deck.first();
    }
    @Override public void onUserInteraction(){
        super.onUserInteraction();
        if(actions!=null)actions.features.cancelStartup();
    }
    @Override public void onTrimMemory(int level){
        super.onTrimMemory(level);
        icons.evictAll();
    }
    @Override public boolean dispatchKeyEvent(KeyEvent event) {
        int key=event.getKeyCode();
        if (key==KeyEvent.KEYCODE_MENU || key==KeyEvent.KEYCODE_BACK || key==KeyEvent.KEYCODE_ESCAPE) {
            if (event.getAction()==KeyEvent.ACTION_UP) {
                if(event.isCanceled())return true;
                if(key==KeyEvent.KEYCODE_MENU && FeatureRules.quickMenu(event.getDownTime(),event.getEventTime(),false))
                    actions.features.quick();
                else if (key==KeyEvent.KEYCODE_MENU) settings();
                else back();
            }
            return true;
        }
        return super.dispatchKeyEvent(event);
    }

    @Override protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        if(intent!=null)setIntent(intent);
        deck.first();
    }
    @Override protected void onResume() {
        super.onResume();
        IntentFilter filter=new IntentFilter(Intent.ACTION_PACKAGE_ADDED);
        filter.addAction(Intent.ACTION_PACKAGE_REMOVED);
        filter.addAction(Intent.ACTION_PACKAGE_CHANGED);
        filter.addDataScheme("package");
        if (Build.VERSION.SDK_INT>=33) registerReceiver(packages,filter,RECEIVER_NOT_EXPORTED);
        else registerReceiver(packages,filter);
        handler.removeCallbacks(tick);
        tick.run();
        refresh();
    }
    @Override protected void onPause() {
        ++generation;
        catalogReady=false;
        handler.removeCallbacks(reload);
        actions.features.cancelStartup();
        unregisterReceiver(packages);
        handler.removeCallbacks(tick);
        super.onPause();
    }
    @Override protected void onDestroy() {
        worker.shutdownNow();
        if(prompt!=null) prompt.dismiss();
        super.onDestroy();
    }
}
