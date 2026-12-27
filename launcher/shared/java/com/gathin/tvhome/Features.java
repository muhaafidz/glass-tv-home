package com.gathin.tvhome;

import android.app.*;
import android.content.*;
import android.content.pm.*;
import android.provider.Settings;
import android.text.InputFilter;
import android.widget.*;
import java.util.*;
import java.util.function.Consumer;

/** Optional features are local to this installation. No services or boot receiver. */
final class Features {
    private static final String DIR="folder/", ICON="icon/";
    private final Activity owner;
    private final AppActions.Host host;
    private final SharedPreferences prefs;
    private final String lang;
    private Runnable back;
    private boolean attempted;

    private final ShelfOrder model;
    private final Runnable save;
    private final boolean lowRam;
    Features(Activity owner,String lang,AppActions.Host host,ShelfOrder model,Runnable save){
        this.model=model;
        this.save=save;
        this.owner=owner;
        ActivityManager am=owner.getSystemService(ActivityManager.class);
        lowRam=am!=null && (am.isLowRamDevice() || am.getMemoryClass()<=128);
        this.host=host;
        retry=host::refreshCatalog;
        this.lang=lang;
        prefs=owner.getSharedPreferences("optional_features",0);
        model.capacity(prefs.getInt("capacity",4));
    }
    private String tr(String en,String ms,String id){return DeckStyle.tr(lang,en,ms,id);}
    int capacity(){return model.capacity();}
    int presentation(){return FeatureRules.mode(prefs.getInt("presentation",0));}
    boolean stars(){return prefs.getBoolean("stars",true);}
    int graphics(){return FeatureRules.mode(prefs.getInt("graphics",lowRam?1:0));}
    boolean light(){return graphics()!=0;}
    boolean safe(){return graphics()==2;}
    boolean adaptive(){return prefs.getBoolean("adaptive",false);}
    ShortcutStyle shortcuts(){
        return new ShortcutStyle(capacity(),presentation(),stars(),glow(),adaptive(),light());
    }
    boolean glow(){return prefs.getBoolean("glow",false);}
    boolean minimal(){return prefs.getBoolean("minimal",false);}
    boolean folders(){return prefs.getBoolean("folders",false);}
    int icons(){return FeatureRules.mode(prefs.getInt("icons",0));}
    int icon(String key){return safe()?FeatureRules.LETTER:FeatureRules.icon(icons(),prefs.getInt(ICON+key,-1));}
    String folderTitle(){return tr("Folders","Folder","Folder");}
    String heading(){return tr("Features","Ciri pilihan","Fitur");}
    private String on(boolean yes){return yes?tr("On","Aktif","Aktif"):tr("Off","Mati","Mati");}
    private String startup(){return prefs.getString("startup","");}
    private String[] styles(){return new String[]{tr("Original","Asal","Asli"),tr("Monochrome","Monokrom","Monokrom"),
            tr("Themed initials","Huruf bertema","Inisial bertema")};}

    private int boot(){
        try{return Settings.Global.getInt(owner.getContentResolver(),Settings.Global.BOOT_COUNT,-1);}
        catch(SecurityException e){return -1;}
    }
    private boolean defaultHome(){
        Intent intent=new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME);
        ResolveInfo ri=owner.getPackageManager().resolveActivity(intent,PackageManager.MATCH_DEFAULT_ONLY);
        return ri!=null && ri.activityInfo!=null && owner.getPackageName().equals(ri.activityInfo.packageName);
    }
    private long deadline;
    private boolean interrupted;
    private final android.os.Handler timer=new android.os.Handler(android.os.Looper.getMainLooper());
    private final Runnable retry;
    private boolean homeVisit(){
        return owner.getIntent()!=null && owner.getIntent().hasCategory(Intent.CATEGORY_HOME);
    }
    private long installed(String id){
        ComponentName c=ComponentName.unflattenFromString(id);
        if(c!=null)try{
            return owner.getPackageManager().getPackageInfo(c.getPackageName(),0).firstInstallTime;
        }catch(PackageManager.NameNotFoundException | SecurityException ignored){}
        return -1;
    }
    void cancelStartup(){
        interrupted=true;
        timer.removeCallbacks(retry);
        if(attempted || startup().isEmpty())return;
        attempted=true;
        int count=boot();
        if(count>=0)prefs.edit().putInt("boot",count).apply();
    }
    void tryStartup(boolean setup,boolean child){
        if(safe() || attempted || startup().isEmpty() || !owner.hasWindowFocus() || owner.isFinishing()
                || owner.isDestroyed() || !homeVisit())return;
        int now=boot(),last=prefs.getInt("boot",-1);
        if(now<0 || now==last){attempted=true;return;}
        String app=startup();
        boolean available=host.visible().contains(app);
        long elapsed=android.os.SystemClock.elapsedRealtime();
        if(deadline==0)deadline=elapsed+3000;
        timer.removeCallbacks(retry);
        if(!available && setup && !child && elapsed<deadline){
            timer.postDelayed(retry,1000);
            return;
        }
        attempted=true;
        // Persist before launch so an activity restart cannot cause a Home loop.
        boolean eligible=FeatureRules.due(now,last,defaultHome(),setup,child,available);
        new Thread(()->{
            if(!prefs.edit().putInt("boot",now).commit() || !eligible)return;
            long current=installed(app);
            timer.post(()->{
                if(safe() || interrupted || owner.isFinishing() || owner.isDestroyed() || !owner.hasWindowFocus()
                        || !homeVisit() || !app.equals(startup()) || !defaultHome()
                        || !host.startupAllowed() || !host.visible().contains(app))return;
                if(FeatureRules.sameInstall(prefs.getLong("installed",-1),current))host.launch(app);
            });
        },"glass-startup").start();
    }

    private String startupState(String app){
        if(app.isEmpty())return on(false);
        if(safe())return tr("Paused","Dijeda","Dijeda");
        if(boot()<0)return tr("Unsupported","Tidak disokong","Tidak didukung");
        if(!host.visible().contains(app))return tr("Unavailable","Tiada","Tidak tersedia");
        if(!FeatureRules.sameInstall(prefs.getLong("installed",-1),installed(app)))
            return tr("Reselect app","Pilih semula","Pilih ulang");
        if(!defaultHome())return tr("Set default Home","Pilih pelancar lalai","Pilih peluncur utama");
        return host.label(app);
    }

    private void forgetMissing(){
        Set<String> ids=new TreeSet<>(model.pins);
        ids.addAll(model.order);
        ids.addAll(model.hidden);
        if(!startup().isEmpty())ids.add(startup());
        for(String name:names())ids.addAll(saved(name));
        for(String key:prefs.getAll().keySet())if(key.startsWith(ICON))ids.add(key.substring(ICON.length()));
        ids.removeIf(host::inCatalog);
        if(ids.isEmpty()){
            Toast.makeText(owner,tr("No missing apps","Tiada aplikasi hilang","Tidak ada aplikasi hilang"),Toast.LENGTH_SHORT).show();
            panel(5);
            return;
        }
        String[] keys=ids.toArray(new String[0]);
        new AlertDialog.Builder(owner).setTitle(tr("Forget missing app","Lupakan aplikasi","Lupakan aplikasi"))
                .setItems(keys,(dialog,i)->{
                    String key=keys[i];
                    new AlertDialog.Builder(owner).setTitle(key)
                            .setMessage(tr("Forget pins, order, hiding, folders, icon and startup choice for this app?",
                                    "Padam semua pilihan termasuk status tersembunyi aplikasi ini?",
                                    "Hapus semua pilihan termasuk status tersembunyi aplikasi ini?"))
                            .setNegativeButton(android.R.string.cancel,(d,n)->panel(5))
                            .setOnCancelListener(d->panel(5))
                            .setPositiveButton(android.R.string.ok,(d,n)->{
                                if(!host.inCatalog(key)){
                                    SharedPreferences.Editor editor=prefs.edit().remove(ICON+key);
                                    if(startup().equals(key))editor.remove("startup").remove("installed");
                                    for(String name:names()){
                                        Set<String> items=saved(name);
                                        if(items.remove(key))editor.putStringSet(DIR+name,items);
                                    }
                                    editor.apply();
                                    model.pins.remove(key);
                                    model.order.remove(key);
                                    model.hidden.remove(key);
                                    save.run();
                                    host.changed(null);
                                }
                                panel(5);
                            }).show();
                }).setOnCancelListener(d->panel(5)).show();
    }

    void open(Runnable back){this.back=back;panel(0);}
    private void panel(int index){
        String app=startup();
        String startupLabel=startupState(app);
        String[] rows={
                tr("Minimal mode","Mod minimal","Mode minimal")+"   ·   "+on(minimal()),
                folderTitle()+"   ·   "+on(folders()),
                tr("App icons","Ikon aplikasi","Ikon aplikasi")+"   ·   "+styles()[icons()],
                tr("Startup app","Aplikasi mula","Aplikasi awal")+"   ·   "+startupLabel,
                tr("Reset features","Tetap semula","Atur ulang"),
                tr("Forget missing app","Lupakan aplikasi","Lupakan aplikasi"),
                shortcutsTitle()};
        String[] notes={
                tr("Hide branding, tips and extra captions. Controls stay available.","Sembunyikan jenama, petua dan kapsyen tambahan.","Sembunyikan merek, petunjuk dan keterangan tambahan."),
                tr("Open folders above All apps or on the top bar. Turning this off keeps your groups.","Kumpul aplikasi. Folder disimpan apabila dimatikan.","Kelompokkan aplikasi. Folder tetap tersimpan saat dimatikan."),
                tr("Change all icons. Hold OK on an app to override its style.","Tukar ikon. Tahan OK untuk pilih gaya setiap aplikasi.","Ubah ikon. Tahan OK untuk memilih gaya tiap aplikasi."),
                tr("Once after reboot when Glass TV is default Home. No extra permission.","Sekali selepas but semula jika Glass TV pelancar lalai.","Sekali setelah mulai ulang jika Glass TV peluncur utama."),
                tr("Disable extras and clear folders and icon choices. Your pins stay.","Padam folder dan pilihan ikon. Kegemaran dikekalkan.","Hapus folder dan pilihan ikon. Favorit tetap tersimpan."),
                tr("Remove saved choices for one unavailable app. Only use this after uninstalling it.",
                    "Padam pilihan aplikasi yang telah dinyahpasang.","Hapus pilihan aplikasi yang telah dicopot."),
                tr("Choose the number of favourites, banners, stars and focus glow.",
                    "Pilih bilangan kegemaran, sepanduk, bintang dan cahaya fokus.",
                    "Pilih jumlah favorit, spanduk, bintang dan cahaya fokus.")};
        ControlPanel.show(owner,heading(),rows,index,(view,i)->{
            if(i==6)view.shortcuts(shortcuts(),rows[i],notes[i]);
            else view.feature(i,rows[i],notes[i],i==0?minimal():i==1?folders():i==2?icons()!=0:i==3&&!app.isEmpty(),icons());
        },i->{
            switch(i){
                case 0: prefs.edit().putBoolean("minimal",!minimal()).apply();changed(i);break;
                case 1: folderOptions();break;
                case 2: chooseIcon(null);break;
                case 3: chooseStartup();break;
                case 5: forgetMissing();break;
                case 6: shortcuts(0);break;
                case 4:
                    new AlertDialog.Builder(owner).setTitle(rows[i]).setMessage(notes[i])
                        .setPositiveButton(android.R.string.ok,(d,n)->{prefs.edit().clear().apply();model.capacity(4);host.changed(null);changed(i);})
                        .setNegativeButton(android.R.string.cancel,(d,n)->panel(i))
                        .setOnCancelListener(d->panel(i)).show();
                    break;
            }
        }).setOnCancelListener(d->{if(back!=null)back.run();});
    }
    private String shortcutsTitle(){return tr("Home shortcuts","Pintasan utama","Pintasan beranda");}

    void quick(){shortcuts(0,()->{});}
    private void shortcuts(int focus){shortcuts(focus,()->panel(6));}

    private void shortcuts(int focus,Runnable exit){
        String[] modes={tr("Default","Asal","Bawaan"),tr("Banners","Sepanduk","Spanduk"),tr("Icons only","Ikon sahaja","Ikon saja")};
        String[] graphics={tr("Standard","Standard","Standar"),tr("Low memory","Memori rendah","Memori rendah"),
                tr("Safe graphics","Grafik selamat","Grafis aman")};
        String[] labels={tr("Favourites","Kegemaran","Favorit"),tr("Artwork","Paparan","Tampilan"),
                tr("Pin stars","Bintang kegemaran","Bintang favorit"),tr("Focus glow","Cahaya fokus","Cahaya fokus"),
                tr("Graphics","Grafik","Grafis"),tr("Adaptive tint","Warna adaptif","Warna adaptif")};
        String[] hints={
                tr("Choose 4, 6, 8 or 12. Smaller groups keep your extra pins.","Pilih 4, 6, 8 atau 12. Pin tambahan disimpan.","Pilih 4, 6, 8 atau 12. Pin tambahan disimpan."),
                tr("TV banners use icons when artwork is missing. Initials take priority.","Ikon mengganti sepanduk jika tiada. Huruf diutamakan.","Ikon menggantikan spanduk jika tidak ada. Inisial diutamakan."),
                tr("Mark pinned apps. Minimal mode and Senyap hide stars.","Tanda aplikasi disemat. Mod minimal dan Senyap menyembunyikan bintang.","Tandai favorit. Mode minimal dan Senyap menyembunyikan bintang."),
                tr("Use the focused app’s colour around its tile.","Serlahkan petak dengan warna aplikasi.","Sorot ubin dengan warna aplikasi."),
                tr("Smaller artwork cache. Pauses glow and adaptive tint without changing your choices.","Cache lebih kecil. Cahaya dan warna adaptif dijeda.","Cache lebih kecil. Cahaya dan warna adaptif dijeda."),
                tr("Tint the background with the focused app’s colour.","Warnakan latar mengikut aplikasi.","Warnai latar sesuai aplikasi.")};
        boolean[] enabled={false,false,stars(),glow(),light(),adaptive()};
        String[] keys={"capacity","presentation","stars","glow","graphics","adaptive"};
        String[] rows=new String[host.classic()?5:6];
        for(int n=0;n<rows.length;n++){
            String value=n==0?String.valueOf(capacity()):n==1?modes[presentation()]:n==4?graphics[graphics()]:on(enabled[n]);
            if((n==3 || n==5) && enabled[n] && light())value=tr("Paused","Dijeda","Dijeda");
            rows[n]=labels[n]+"   ·   "+value;
        }
        ControlPanel.show(owner,shortcutsTitle(),rows,focus,
                (view,i)->view.shortcuts(shortcuts(),rows[i],hints[i]),i->{
            String[] values=i==0?new String[]{"4","6","8","12"}:i==1?modes:i==4?graphics:new String[]{on(false),on(true)};
            int current=i==0?Arrays.asList(values).indexOf(String.valueOf(capacity())):i==1?presentation():i==4?graphics():enabled[i]?1:0;
            String[] choices=values.clone();
            choices[current]="✓   "+choices[current];
            ControlPanel.show(owner,labels[i],choices,current,(view,n)->{
                boolean low=i==4?n!=0:light();
                ShortcutStyle sample=new ShortcutStyle(i==0?Integer.parseInt(values[n]):capacity(),i==1?n:presentation(),
                        i==2?n==1:stars(),i==3?n==1:glow(),i==5?n==1:adaptive(),low);
                String note=low && (i==3 || i==5)?hints[4]:hints[i];
                if(i==4 && n==2)note=tr("Use initials and pause startup launch. Keeps your settings.",
                        "Guna huruf dan jeda aplikasi mula. Tetapan disimpan.",
                        "Gunakan inisial dan jeda aplikasi awal. Pengaturan disimpan.");
                if(i==4 && n==0)note=tr("Full artwork detail. Use your saved effects.","Paparan penuh dengan kesan pilihan.","Tampilan penuh dengan efek pilihan.");
                view.shortcuts(sample,labels[i]+"   ·   "+values[n],note);
            },n->{
                if(n!=current){
                    if(i==0){
                        model.capacity(Integer.parseInt(values[n]));
                        prefs.edit().putInt(keys[i],capacity()).apply();
                        host.changed(null);
                    }else if(i==1 || i==4){
                        prefs.edit().putInt(keys[i],n).apply();
                        if(i==4 && n==2)cancelStartup();
                    }
                    else prefs.edit().putBoolean(keys[i],n==1).apply();
                    host.featureChanged();
                }
                shortcuts(i,exit);
            }).setOnCancelListener(d->shortcuts(i,exit));
        }).setOnCancelListener(d->exit.run());
    }

    private void changed(int index){
        host.featureChanged();
        panel(index);
    }
    void chooseIcon(String key){
        boolean global=key==null;
        List<String> labels=new ArrayList<>(Arrays.asList(styles()));
        if(!global)labels.add(0,tr("Follow theme","Ikut tema","Ikuti tema"));
        int active=global?icons():Math.max(0,Math.min(3,prefs.getInt(ICON+key,-1)+1));
        DeckMenu.show(owner,tr("App icons","Ikon aplikasi","Ikon aplikasi"),labels.toArray(new String[0]),active,n->{
            if(global){
                prefs.edit().putInt("icons",n).apply();
                changed(2);
            } else {
                prefs.edit().putInt(ICON+key,n-1).apply();
                host.featureChanged();
            }
        }).setOnCancelListener(d->{if(global)panel(2);});
    }
    private void chooseStartup(){
        List<String> ids=host.visible();
        String[] names=new String[ids.size()+1];
        names[0]=on(false);
        for(int i=0;i<ids.size();i++)names[i+1]=host.label(ids.get(i));
        new AlertDialog.Builder(owner).setTitle(tr("Startup app","Aplikasi mula","Aplikasi awal"))
                .setSingleChoiceItems(names,ids.indexOf(startup())+1,(dialog,n)->{
                    dialog.dismiss();
                    int count=boot();
                    long stamp=n==0?-1:installed(ids.get(n-1));
                    if(n>0 && stamp<=0){
                        Toast.makeText(owner,tr("Unavailable","Tiada","Tidak tersedia"),Toast.LENGTH_LONG).show();
                    }else if(n>0 && count<0){
                        Toast.makeText(owner,tr("Boot count unavailable","Kiraan but tiada","Jumlah boot tidak tersedia"),Toast.LENGTH_LONG).show();
                    } else {
                        prefs.edit().putString("startup",n==0?"":ids.get(n-1)).putInt("boot",count).putLong("installed",stamp).apply();
                        if(n>0 && !defaultHome())Toast.makeText(owner,tr("Select Glass TV as default Home first","Pilih Glass TV sebagai pelancar lalai","Pilih Glass TV sebagai peluncur utama"),Toast.LENGTH_LONG).show();
                    }
                    panel(3);
                }).setOnCancelListener(d->panel(3)).show();
    }

    private void folderOptions(){
        if(!folders()){
            prefs.edit().putBoolean("folders",true).apply();
            changed(1);
            return;
        }
        DeckMenu.show(owner,folderTitle(),new String[]{tr("Manage folders","Urus folder","Kelola folder"),
                tr("Turn off","Matikan","Nonaktifkan")},-1,i->{
            if(i==0)browse(true);
            else {prefs.edit().putBoolean("folders",false).apply();changed(1);}
        }).setOnCancelListener(d->panel(1));
    }
    private List<String> names(){
        List<String> result=new ArrayList<>();
        for(String k:prefs.getAll().keySet())if(k.startsWith(DIR))result.add(k.substring(DIR.length()));
        Collections.sort(result,String.CASE_INSENSITIVE_ORDER);
        return result;
    }
    private Set<String> saved(String name){return new HashSet<>(prefs.getStringSet(DIR+name,Collections.emptySet()));}
    private void create(Consumer<String> next,Runnable cancel){
        EditText text=new EditText(owner);
        text.setSingleLine();
        text.setHint(tr("Folder name","Nama folder","Nama folder"));
        text.setFilters(new InputFilter[]{new InputFilter.LengthFilter(24)});
        AlertDialog dialog=new AlertDialog.Builder(owner).setTitle(tr("New folder","Folder baharu","Folder baru"))
                .setView(text).setPositiveButton(android.R.string.ok,null).setNegativeButton(android.R.string.cancel,(v,n)->cancel.run()).setOnCancelListener(v->cancel.run()).show();
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{
            String name=FeatureRules.name(text.getText().toString());
            if(name.isEmpty() || names().stream().anyMatch(name::equalsIgnoreCase)){
                text.setError(tr("Choose a unique name","Pilih nama unik","Pilih nama unik"));return;
            }
            dialog.dismiss();
            next.accept(name);
        });
        text.requestFocus();
    }
    void assign(String key){
        if(!folders())return;
        List<String> groups=names();
        List<String> labels=new ArrayList<>();
        labels.add(tr("+ New folder","+ Folder baharu","+ Folder baru"));
        for(String group:groups)labels.add((saved(group).contains(key)?"✓   ":"")+group);
        new AlertDialog.Builder(owner).setTitle(host.label(key)).setItems(labels.toArray(new String[0]),(dialog,i)->{
            if(i==0)create(name->toggle(name,key),()->assign(key));
            else toggle(groups.get(i-1),key);
        }).show();
    }
    private void toggle(String name,String key){
        if(!host.visible().contains(key))return;
        Set<String> items=saved(name);
        boolean added=items.add(key);
        if(!added)items.remove(key);
        prefs.edit().putStringSet(DIR+name,items).apply();
        Toast.makeText(owner,(added?"+ ":"− ")+name,Toast.LENGTH_SHORT).show();
    }
    void browse(boolean manage){
        if(!folders())return;
        List<String> groups=names();
        List<String> labels=new ArrayList<>();
        List<String> visible=host.visible();
        Set<String> shown=new HashSet<>(visible);
        for(String name:groups){
            int count=0;
            for(String key:saved(name))if(shown.contains(key))count++;
            labels.add(name+"    ·    "+count);
        }
        if(manage) labels.add(tr("+ New folder","+ Folder baharu","+ Folder baru"));
        if(labels.isEmpty()){
            Toast.makeText(owner,tr("Hold OK on an app to create a folder","Tahan OK pada aplikasi untuk buat folder","Tahan OK pada aplikasi untuk membuat folder"),Toast.LENGTH_LONG).show();
            return;
        }
        new AlertDialog.Builder(owner).setTitle(folderTitle()).setItems(labels.toArray(new String[0]),(dialog,i)->{
            if(i==groups.size()){create(this::edit,()->browse(true));return;}
            String name=groups.get(i);
            if(!manage){launchFolder(name,manage);return;}
            DeckMenu.show(owner,name,new String[]{tr("Open","Buka","Buka"),tr("Edit apps","Ubah aplikasi","Ubah aplikasi"),
                    tr("Delete folder","Padam folder","Hapus folder")},-1,n->{
                if(n==0) launchFolder(name,manage);
                else if(n==1)edit(name);
                else new AlertDialog.Builder(owner).setTitle(name).setMessage(tr("Delete folder? Apps stay installed.","Padam folder? Aplikasi kekal.","Hapus folder? Aplikasi tetap terpasang."))
                        .setOnCancelListener(d->browse(true)).setNegativeButton(android.R.string.cancel,(d,n2)->browse(true)).setPositiveButton(android.R.string.ok,(d,which)->{
                            prefs.edit().remove(DIR+name).apply();browse(true);
                        }).show();
            }).setOnCancelListener(d->browse(true));
        }).setOnCancelListener(d->{if(manage)panel(1);}).show();
    }
    private void edit(String name){
        List<String> ids=host.visible();
        String[] apps=new String[ids.size()];
        boolean[] checked=new boolean[ids.size()];
        Set<String> selected=saved(name);
        for(int i=0;i<apps.length;i++){
            apps[i]=host.label(ids.get(i));
            checked[i]=selected.contains(ids.get(i));
        }
        new AlertDialog.Builder(owner).setTitle(name).setMultiChoiceItems(apps,checked,(dialog,i,on)->{
            if(on)selected.add(ids.get(i));else selected.remove(ids.get(i));
        }).setPositiveButton(android.R.string.ok,(dialog,n)->{
            prefs.edit().putStringSet(DIR+name,selected).apply();
            browse(true);
        }).setNegativeButton(android.R.string.cancel,(d,n)->browse(true)).setOnCancelListener(d->browse(true)).show();
    }
    private void launchFolder(String name,boolean manage){
        List<String> ids=FeatureRules.members(host.visible(),saved(name));
        if(ids.isEmpty()){
            Toast.makeText(owner,tr("No visible apps","Tiada aplikasi","Tidak ada aplikasi"),Toast.LENGTH_SHORT).show();
            browse(manage);
            return;
        }
        String[] apps=new String[ids.size()];
        for(int i=0;i<ids.size();i++)apps[i]=host.label(ids.get(i));
        new AlertDialog.Builder(owner).setTitle(name).setItems(apps,(d,i)->{
            String id=ids.get(i);
            if(host.visible().contains(id))host.launch(id);
        }).setOnCancelListener(d->browse(manage)).show();
    }
}
