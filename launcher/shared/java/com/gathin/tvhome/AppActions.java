package com.gathin.tvhome;

import android.app.*;
import android.content.*;
import android.provider.Settings;
import android.net.Uri;
import android.widget.Toast;
import java.util.*;

final class AppActions {
    interface Host {
        default boolean classic(){return false;}
        List<String> visible();
        String label(String id);
        void changed(String focus);
        void featureChanged();
        void refreshCatalog();
        boolean inCatalog(String key);
        boolean startupAllowed();
        void launch(String id);
    }
    private final Activity owner;
    private final Host host;
    private final String lang;
    private final SharedPreferences prefs;
    final ShelfOrder model;
    final Features features;

    AppActions(Activity owner,String lang,Host host) {
        this.owner=owner;
        this.lang=lang;
        this.host=host;
        prefs=owner.getSharedPreferences("shelf_v3",0);
        // RC2 saved suggested fillers as pins. Preserve their order without assuming intent.
        String legacy=owner.getSharedPreferences("home",0).getString("pins","");
        model=new ShelfOrder(prefs.getString("pins",""),prefs.getString("order",legacy),prefs.getString("hidden",""));
        features=new Features(owner,lang,host,model,this::save);
    }
    String tr(String en,String ms,String id){return DeckStyle.tr(lang,en,ms,id);}
    void save() {
        prefs.edit().putString("pins",String.join("\n",model.pins))
                .putString("order",String.join("\n",model.order))
                .putString("hidden",String.join("\n",model.hidden)).apply();
    }
    private void commit(String id){
        save();
        host.changed(id);
    }
    private String label(String id) {
        String text=host.label(id);
        if(text!=null && !text.isEmpty()) return text;
        ComponentName c=ComponentName.unflattenFromString(id);
        if(c==null) return id;
        try {return owner.getPackageManager().getActivityInfo(c,0).loadLabel(owner.getPackageManager()).toString();}
        catch(android.content.pm.PackageManager.NameNotFoundException e){return c.getPackageName();}
    }
    private Runnable parent;
    private void back(){if(parent!=null){Runnable r=parent;parent=null;r.run();}}
    private void pick(String title,List<String> keys,String current,java.util.function.Consumer<String> choose) {
        List<String> ids=new ArrayList<>(keys);
        if(ids.isEmpty()) {
            Toast.makeText(owner,tr("No apps here","Tiada aplikasi","Tidak ada aplikasi"),Toast.LENGTH_SHORT).show();
            back();
            return;
        }
        String[] rows=new String[ids.size()];
        for(int i=0;i<ids.size();i++) rows[i]=(i+1)+"    "+label(ids.get(i));
        new AlertDialog.Builder(owner).setTitle(title).setSingleChoiceItems(rows,ids.indexOf(current),(dialog,i)->{
            dialog.dismiss();
            choose.accept(ids.get(i));
        }).setOnCancelListener(d->back()).show();
    }
    void manage(Runnable parent){this.parent=parent;manage();}
    void restore(Runnable parent){this.parent=parent;restore();}
    void manage() {
        pick(tr("My apps","Aplikasi saya","Aplikasi saya"),host.visible(),null,this::options);
    }
    void restore() {
        pick(tr("Show again","Papar semula","Tampilkan kembali"),model.hidden,null,id->{
            model.hidden.remove(id);
            commit(id);
        });
    }
    void show(String id){parent=null;options(id);}
    private void options(String id) {
        if(id==null || !host.visible().contains(id)) return;
        boolean pinned=model.pinned(id);
        String title=label(id);
        List<String> rows=new ArrayList<>(Arrays.asList(
            pinned?tr("Unpin","Nyahsemat","Lepas pin"):tr("Pin to favourites","Semat kegemaran","Pin ke favorit"),
            tr("Move","Pindah","Pindahkan"),
            tr("Hide from Home","Sembunyi dari Utama","Sembunyikan dari Beranda"),
            tr("App info","Info aplikasi","Info aplikasi")));
        int folder=features.folders()?rows.size():-1;
        if(folder>=0)rows.add(features.folderTitle());
        int icon=features.icons()!=0?rows.size():-1;
        if(icon>=0)rows.add(tr("Icon style","Gaya ikon","Gaya ikon"));
        rows.add(tr("Cancel","Batal","Batal"));
        DeckMenu.show(owner,title,rows.toArray(new String[0]),-1,i->{
            if(!host.visible().contains(id)) return;
            if(i==rows.size()-1){back();return;}
            if(i==folder){features.assign(id);return;}
            if(i==icon){features.chooseIcon(id);return;}
            switch(i) {
                case 0:
                    if(pinned){model.pins.remove(id);commit(id);}
                    else if(model.replacement()!=null) {
                        String last=model.replacement();
                        new AlertDialog.Builder(owner).setTitle(tr("Replace favourite?","Ganti kegemaran?","Ganti favorit?"))
                                .setMessage(label(last)+"   →   "+title)
                                .setOnCancelListener(d->options(id)).setNegativeButton(android.R.string.cancel,(d,n)->options(id))
                                .setPositiveButton(android.R.string.ok,(d,n)->{
                                    if(host.visible().contains(id) && last.equals(model.replacement())){model.pinVisible(id);commit(id);}
                                }).show();
                    } else {model.pinVisible(id);commit(id);}
                    break;
                case 1:
                    List<String> group=host.visible();
                    group.removeIf(key->model.pinned(key)!=pinned);
                    pick(pinned?tr("Move within favourites","Pindah dalam kegemaran","Pindah dalam favorit"):
                            tr("Move within other apps","Pindah dalam aplikasi lain","Pindah dalam aplikasi lain"),group,id,target->{
                        model.move(host.visible(),id,target);
                        commit(id);
                    });
                    break;
                case 2:
                    new AlertDialog.Builder(owner).setTitle(title)
                            .setMessage(tr("Hide this app? Restore it in Settings.","Sembunyi? Pulih di Tetapan → Aplikasi saya.","Sembunyikan? Pulihkan di Pengaturan → Aplikasi saya."))
                            .setOnCancelListener(d->options(id)).setNegativeButton(android.R.string.cancel,(d,n)->options(id))
                            .setPositiveButton(android.R.string.ok,(d,n)->{
                                model.pins.remove(id);
                                model.hidden.add(id);
                                commit(null);
                            }).show();
                    break;
                case 3:
                    ComponentName c=ComponentName.unflattenFromString(id);
                    if(c!=null) try {
                        owner.startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.fromParts("package",c.getPackageName(),null)));
                    } catch(ActivityNotFoundException | SecurityException e) {
                        Toast.makeText(owner,tr("Unavailable","Tiada","Tidak tersedia"),Toast.LENGTH_SHORT).show();
                    }
                    break;
            }
        }).setOnCancelListener(d->back());
    }
}
