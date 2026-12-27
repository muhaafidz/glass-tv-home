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

    Features(Activity owner,String lang,AppActions.Host host){
        this.owner=owner;
        this.host=host;
        this.lang=lang;
        prefs=owner.getSharedPreferences("optional_features",0);
    }
    private String tr(String en,String ms,String id){return DeckStyle.tr(lang,en,ms,id);}
    boolean minimal(){return prefs.getBoolean("minimal",false);}
    boolean folders(){return prefs.getBoolean("folders",false);}
    int icons(){return prefs.getInt("icons",0);}
    int icon(String key){return FeatureRules.icon(icons(),prefs.getInt(ICON+key,-1));}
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
    void tryStartup(boolean setup,boolean child){
        if(attempted || startup().isEmpty() || !owner.hasWindowFocus() || owner.isFinishing()
                || owner.isDestroyed() || owner.getIntent()==null || !owner.getIntent().hasCategory(Intent.CATEGORY_HOME))return;
        attempted=true;
        int now=boot(),last=prefs.getInt("boot",-1);
        if(now<0 || now==last)return;
        String app=startup();
        // Consume the attempt even for missing or blocked apps. Never retry in a Home loop.
        if(!prefs.edit().putInt("boot",now).commit())return;
        if(FeatureRules.due(now,last,defaultHome(),setup,child,host.visible().contains(app)))host.launch(app);
    }

    void open(Runnable back){this.back=back;panel(0);}
    private void panel(int index){
        String app=startup();
        String startupLabel=app.isEmpty()?on(false):host.visible().contains(app)?host.label(app):tr("Unavailable","Tiada","Tidak tersedia");
        String[] rows={
                tr("Minimal mode","Mod minimal","Mode minimal")+"   ·   "+on(minimal()),
                folderTitle()+"   ·   "+on(folders()),
                tr("App icons","Ikon aplikasi","Ikon aplikasi")+"   ·   "+styles()[icons()],
                tr("Startup app","Aplikasi mula","Aplikasi awal")+"   ·   "+startupLabel,
                tr("Reset features","Tetap semula","Atur ulang")};
        String[] notes={
                tr("Hide branding, tips and extra captions. Controls stay available.","Sembunyikan jenama, petua dan kapsyen tambahan.","Sembunyikan merek, petunjuk dan keterangan tambahan."),
                tr("Group apps locally. Turning this off keeps your folders.","Kumpul aplikasi. Folder disimpan apabila dimatikan.","Kelompokkan aplikasi. Folder tetap tersimpan saat dimatikan."),
                tr("Change all icons. Hold OK on an app to override its style.","Tukar ikon. Tahan OK untuk pilih gaya setiap aplikasi.","Ubah ikon. Tahan OK untuk memilih gaya tiap aplikasi."),
                tr("Once after reboot when Glass TV is default Home. No extra permission.","Sekali selepas but semula jika Glass TV pelancar lalai.","Sekali setelah mulai ulang jika Glass TV peluncur utama."),
                tr("Disable extras and clear folders and icon choices. Your pins stay.","Padam folder dan pilihan ikon. Kegemaran dikekalkan.","Hapus folder dan pilihan ikon. Favorit tetap tersimpan.")};
        ControlPanel.show(owner,heading(),rows,index,(view,i)->view.feature(i,rows[i],notes[i],
                i==0?minimal():i==1?folders():i==2?icons()!=0:i==3&&!app.isEmpty()),i->{
            switch(i){
                case 0: prefs.edit().putBoolean("minimal",!minimal()).apply();changed(i);break;
                case 1: folderOptions();break;
                case 2: chooseIcon(null);break;
                case 3: chooseStartup();break;
                case 4:
                    new AlertDialog.Builder(owner).setTitle(rows[i]).setMessage(notes[i])
                        .setPositiveButton(android.R.string.ok,(d,n)->{prefs.edit().clear().apply();changed(i);})
                        .setNegativeButton(android.R.string.cancel,(d,n)->panel(i))
                        .setOnCancelListener(d->panel(i)).show();
                    break;
            }
        }).setOnCancelListener(d->{if(back!=null)back.run();});
    }
    private void changed(int index){
        host.featureChanged();
        panel(index);
    }
    void chooseIcon(String key){
        boolean global=key==null;
        List<String> labels=new ArrayList<>(Arrays.asList(styles()));
        if(!global)labels.add(0,tr("Follow theme","Ikut tema","Ikuti tema"));
        int active=global?icons():prefs.getInt(ICON+key,-1)+1;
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
                    if(n>0 && count<0){
                        Toast.makeText(owner,tr("Boot count unavailable","Kiraan but tiada","Jumlah boot tidak tersedia"),Toast.LENGTH_LONG).show();
                    } else {
                        prefs.edit().putString("startup",n==0?"":ids.get(n-1)).putInt("boot",count).apply();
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
    private void create(Consumer<String> next){
        EditText text=new EditText(owner);
        text.setSingleLine();
        text.setHint(tr("Folder name","Nama folder","Nama folder"));
        text.setFilters(new InputFilter[]{new InputFilter.LengthFilter(24)});
        AlertDialog dialog=new AlertDialog.Builder(owner).setTitle(tr("New folder","Folder baharu","Folder baru"))
                .setView(text).setPositiveButton(android.R.string.ok,null).setNegativeButton(android.R.string.cancel,null).show();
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
            if(i==0)create(name->toggle(name,key));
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
    void library(Runnable all){
        DeckMenu.show(owner,folderTitle(),new String[]{tr("All apps","Semua aplikasi","Semua aplikasi"),folderTitle()},-1,
                i->{if(i==0)all.run();else browse(false);});
    }
    void browse(boolean manage){
        if(!folders())return;
        List<String> groups=names();
        List<String> labels=new ArrayList<>();
        List<String> visible=host.visible();
        for(String name:groups)labels.add(name+"    ·    "+FeatureRules.members(visible,saved(name)).size());
        if(manage) labels.add(tr("+ New folder","+ Folder baharu","+ Folder baru"));
        if(labels.isEmpty()){
            Toast.makeText(owner,tr("Hold OK on an app to create a folder","Tahan OK pada aplikasi untuk buat folder","Tahan OK pada aplikasi untuk membuat folder"),Toast.LENGTH_LONG).show();
            return;
        }
        new AlertDialog.Builder(owner).setTitle(folderTitle()).setItems(labels.toArray(new String[0]),(dialog,i)->{
            if(i==groups.size()){create(this::edit);return;}
            String name=groups.get(i);
            if(!manage){launchFolder(name);return;}
            DeckMenu.show(owner,name,new String[]{tr("Open","Buka","Buka"),tr("Edit apps","Ubah aplikasi","Ubah aplikasi"),
                    tr("Delete folder","Padam folder","Hapus folder")},-1,n->{
                if(n==0) launchFolder(name);
                else if(n==1)edit(name);
                else new AlertDialog.Builder(owner).setTitle(name).setMessage(tr("Delete folder? Apps stay installed.","Padam folder? Aplikasi kekal.","Hapus folder? Aplikasi tetap terpasang."))
                        .setNegativeButton(android.R.string.cancel,null).setPositiveButton(android.R.string.ok,(d,which)->{
                            prefs.edit().remove(DIR+name).apply();browse(true);
                        }).show();
            });
        }).show();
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
        }).setNegativeButton(android.R.string.cancel,null).show();
    }
    private void launchFolder(String name){
        List<String> ids=FeatureRules.members(host.visible(),saved(name));
        if(ids.isEmpty()){
            Toast.makeText(owner,tr("No visible apps","Tiada aplikasi","Tidak ada aplikasi"),Toast.LENGTH_SHORT).show();
            return;
        }
        String[] apps=new String[ids.size()];
        for(int i=0;i<ids.size();i++)apps[i]=host.label(ids.get(i));
        new AlertDialog.Builder(owner).setTitle(name).setItems(apps,(d,i)->{
            String id=ids.get(i);
            if(host.visible().contains(id))host.launch(id);
        }).show();
    }
}
