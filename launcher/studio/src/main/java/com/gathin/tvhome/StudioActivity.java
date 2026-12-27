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
    private Dialog prompt;
    private String language, look;
    private boolean reduced;
    private List<Tile> apps = Collections.emptyList();
    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private int generation;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable tick = new Runnable() {
        public void run() {
            deck.update(new Date(), "", tr("Hold OK to pin","Tahan OK untuk semat","Tahan OK untuk pin"));
            handler.postDelayed(this,60000-System.currentTimeMillis()%60000);
        }
    };
    private final BroadcastReceiver packages = new BroadcastReceiver() {
        public void onReceive(Context context, Intent intent) { refresh(); }
    };

    private String tr(String en,String ms,String id) { return DeckStyle.tr(language,en,ms,id); }

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        prefs=getSharedPreferences("home",MODE_PRIVATE);
        language=prefs.getString("language",Locale.getDefault().getLanguage());
        if (!"ms".equals(language) && !"id".equals(language)) language="en";
        look=prefs.getString("look","lautan");
        reduced=prefs.getBoolean("reduced",!android.animation.ValueAnimator.areAnimatorsEnabled());
        drawHome();
        if (!prefs.getBoolean("ready",false)) setup();
    }

    private void drawHome() {
        boolean sea="lautan".equals(look);
        deck=new HomeDeck(this,new DeckStyle(sea,prefs.getString(look,sea?"biru":"paper")),language,!reduced,this);
        setContentView(deck);
        deck.focusCurrent();
        handler.removeCallbacks(tick);
        tick.run();
    }

    private void setup() {
        prompt=Welcome.show(this,true,language,look,reduced,(lang,style,reduce,unused)->{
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
        final String label, key;
        final ComponentName component;
        Tile(ResolveInfo info, PackageManager pm) {
            activity=info;
            component=new ComponentName(info.activityInfo.packageName,info.activityInfo.name);
            key=component.flattenToString();
            label=info.loadLabel(pm).toString().trim();
        }
    }

    private void refresh() {
        int request=++generation;
        worker.execute(()->{
            PackageManager pm=getPackageManager();
            Intent query=new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER);
            List<Tile> found=new ArrayList<>();
            for (ResolveInfo info:pm.queryIntentActivities(query,0)) {
                if (!info.activityInfo.exported || getPackageName().equals(info.activityInfo.packageName)) continue;
                found.add(new Tile(info,pm));
            }
            found.sort(Comparator.comparing(a->a.label,String.CASE_INSENSITIVE_ORDER));
            handler.post(()->{
                if (request!=generation || isDestroyed()) return;
                apps=found;
                List<String> pins=pins();
                apps.sort(Comparator.comparingInt(a->pins.contains(a.key)?pins.indexOf(a.key):4));
                deck.bind();
                deck.focusCurrent();
            });
        });
    }

    private List<String> pins() {
        List<String> result=new ArrayList<>();
        String keys=prefs.getString("pins","");
        if (!keys.isEmpty()) Collections.addAll(result,keys.split(","));
        return result;
    }

    public int count(){return apps.size();}
    public String label(int i){return apps.get(i).label;}
    public Drawable art(int i){return apps.get(i).activity.loadIcon(getPackageManager());}
    public void pin(int i) {
        Tile app=apps.remove(i);
        apps.add(0,app);
        List<String> order=new ArrayList<>();
        for (int n=0;n<Math.min(4,count());n++) order.add(apps.get(n).key);
        prefs.edit().putString("pins",String.join(",",order)).apply();
        deck.first();
        Toast.makeText(this,tr("Pinned","Disemat","Disematkan")+" · "+app.label,Toast.LENGTH_SHORT).show();
    }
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
    private void choose(String title,String[] options,int selected,java.util.function.IntConsumer apply) {
        prompt=DeckMenu.show(this,title,options,selected,apply);
    }
    public void settings() {
        String[] rows={tr("Layout","Susun atur","Tata letak")+"    /    "+look,
            tr("Colour","Warna","Warna")+"    /    "+prefs.getString(look,"lautan".equals(look)?"biru":"paper"),
            tr("Reduce motion","Kurangkan gerakan","Kurangi gerakan")+"    /    "+(reduced?tr("On","Aktif","Aktif"):tr("Off","Mati","Mati")),
            tr("Default home","Pelancar utama","Peluncur utama"),
            tr("Run setup again","Ulang persediaan","Ulang pengaturan"),
            tr("Licences","Lesen","Lisensi")};
        choose("Glass TV Studio",rows,-1,i->{
            boolean sea="lautan".equals(look);
            switch(i) {
                case 0:
                    choose(rows[0],new String[]{"Lautan","Petak"},sea?0:1,n->{
                        look=n==0?"lautan":"petak";
                        prefs.edit().putString("look",look).apply();
                        drawHome();
                    });
                    break;
                case 1:
                    String[] colors=sea?DeckStyle.SEA:DeckStyle.PAPER;
                    choose(rows[1],colors,Arrays.asList(colors).indexOf(prefs.getString(look,colors[0])),n->{
                        prefs.edit().putString(look,colors[n]).apply();
                        drawHome();
                    });
                    break;
                case 2:
                    reduced=!reduced;
                    prefs.edit().putBoolean("reduced",reduced).apply();
                    drawHome();
                    Toast.makeText(this,rows[2].split("/")[0]+(reduced?tr("On","Aktif","Aktif"):tr("Off","Mati","Mati")),Toast.LENGTH_SHORT).show();
                    break;
                case 3:
                    for(String action:new String[]{Settings.ACTION_HOME_SETTINGS,Settings.ACTION_SETTINGS}) {
                        try { startActivity(new Intent(action)); return; }
                        catch(ActivityNotFoundException | SecurityException ignored) {}
                    }
                    Toast.makeText(this,tr("Unavailable","Tiada","Tidak tersedia"),Toast.LENGTH_SHORT).show();
                    break;
                case 4: setup(); break;
                case 5: notices(); break;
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

    @Override public boolean dispatchKeyEvent(KeyEvent event) {
        int key=event.getKeyCode();
        if (key==KeyEvent.KEYCODE_MENU || key==KeyEvent.KEYCODE_BACK || key==KeyEvent.KEYCODE_ESCAPE) {
            if (event.getAction()==KeyEvent.ACTION_UP) {
                if (key==KeyEvent.KEYCODE_MENU) settings();
                else if (!deck.back() && !moveTaskToBack(true)) deck.first();
            }
            return true;
        }
        return super.dispatchKeyEvent(event);
    }

    @Override protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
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
