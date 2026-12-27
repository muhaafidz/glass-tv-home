package com.gathin.tvhome;

import android.content.ActivityNotFoundException;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.content.res.Resources;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Outline;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.provider.Settings;
import android.util.DisplayMetrics;
import android.view.KeyEvent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.view.animation.DecelerateInterpolator;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * App tiles. The first {@link MainActivity#COLUMNS} positions are the pinned dock (favourites, fixed order),
 * then the module cards the owner chose to show (by label), the rest is alphabetical. Once anyone has
 * moved a tile (hold OK, then Move), the order they made is kept instead, and apps installed later
 * join at the end.
 */
public class AppAdapter extends RecyclerView.Adapter<AppAdapter.Holder> {

    interface TileListener {
        void onTileFocused(int position, View card);

        /** Called for a D-pad direction key on a tile. Return true when handled (focus stays put). */
        boolean onTileVerticalKey(int position, int keyCode);

        /** OK was held on a tile. Return false to open the app's info page, as before. */
        boolean onTileHeld(int position, View card);
    }

    static final class Entry {
        static final int APP = 0, HOME_SETTINGS = 1, CARD = 2;

        final int kind;
        final String label;
        final ComponentName component;
        final String pkg;
        Drawable banner, icon;
        ResolveInfo source;
        String token;
        boolean bannerArt,hasBanner;
        String pending;
        /** Sorot's backdrop colours {main, second}, made on first focus. */
        int[] spot;
        /** Text under the tile when it is focused in the grid: the label, plus the caption for a card. */
        final String name;
        /** Ambient glow colour; 0 until sampled from the banner, or the card's accent from the start. */
        int ambient;

        Entry(String label, ComponentName component, Drawable banner, Drawable icon) {
            this(APP, label, component, banner, icon, null, 0);
        }

        Entry(int kind, String label, ComponentName component, Drawable banner, Drawable icon, String caption, int accent) {
            this.kind = kind;
            this.label = label;
            this.component = component;
            this.pkg = component.getPackageName();
            this.banner = banner;
            this.icon = icon;
            this.name = caption == null ? label : label + " \u00B7 " + caption;
            this.ambient = accent;
        }
    }

    static final float FOCUS_SCALE = 1.07f;   // Tenang: a calm lift, no bounce
    /** Shared by every tile's zoom, so a focus move makes no new objects. */
    private static final DecelerateInterpolator ZOOM_REDUCED = new DecelerateInterpolator();
    /** Tenang's one curve, a soft ease-out (docs/REVAMP.md §3.4). */
    private static final android.view.animation.PathInterpolator ZOOM_IN =
            new android.view.animation.PathInterpolator(0.22f, 1f, 0.36f, 1f);
    private static final android.view.animation.PathInterpolator ZOOM_OUT = ZOOM_IN;
    /** Design size of a tile (dp); tiles shrink from here when the columns don't fit, see tileWidthPx. */
    static final float DESIGN_W_DP = 180f, DESIGN_H_DP = 101f;

    /**
     * Tile width for a grid of this inner width: the cell minus room for the focus zoom and the glass
     * highlight, capped at the design size so 4 columns on a 1080p TV look exactly as before.
     */
    static int tileWidthPx(int innerWidthPx, int columns, float density) {
        int design = Math.round(DESIGN_W_DP * density);
        if (innerWidthPx <= 0 || columns <= 0) return design;
        int cell = innerWidthPx / columns;
        int fit = (int) ((cell - 18 * density) / FOCUS_SCALE);
        return Math.max(Math.round(80 * density), Math.min(design, fit));
    }

    static int tileHeightPx(int tileWidthPx) {
        return Math.round(tileWidthPx * DESIGN_H_DP / DESIGN_W_DP);
    }

    /** Height of one grid item: the tile, the name label under it and the item's own padding. */
    static int itemHeightPx(int tileHeightPx, float density) {
        return tileHeightPx + Math.round(45 * density);
    }

    private final Context ctx;
    private final TileListener listener;
    private int dockSize;
    /** Dock order (config.xml dock_apps, or a theme's config.json). */
    private final List<String> favourites;
    /** Never shown as tiles (res/values/config.xml, hidden_apps). */
    private final Set<String> hidden;
    private final boolean showHomeSettings;
    /** Calmer motion for weak GPUs (config.xml, reduced_motion): no overshoot, shorter fades. */
    private boolean reducedMotion;
    private final List<Entry> items = new ArrayList<>();
    /** The order someone arranged the tiles in, by key (see {@link #keyAt}); empty until they do. */
    ShelfOrder shelf;
    Features features;
    private final List<String> arranged = new ArrayList<>();
    private static final String ORDER_PREFS = "tiles", ORDER_KEY = "order";
    /** Rebind payload: only whether the tile's name shows, which depends on being in the dock. */
    private static final Object DOCK_CHANGED = new Object();

    AppAdapter(Context ctx, TileListener listener, int dockSize, Config cfg) {
        this.ctx = ctx;
        this.listener = listener;
        this.dockSize = dockSize;
        this.favourites = cfg.dockApps;
        this.hidden = new HashSet<>(cfg.hiddenApps);
        this.showHomeSettings = cfg.showHomeSettingsShortcut;
        this.reducedMotion = cfg.reducedMotion;
        // Tiles keep their identity across reload(), so a focused tile stays on its app instead of
        // its view being rebound to whatever app now sits in that slot.
        setHasStableIds(true);
        String saved = ctx.getSharedPreferences(ORDER_PREFS, Context.MODE_PRIVATE).getString(ORDER_KEY, "");
        if (!saved.isEmpty()) arranged.addAll(Arrays.asList(saved.split("\n")));
    }

    public void setDockSize(int dockSize) {
        this.dockSize = dockSize;
    }

    public void setReducedMotion(boolean reducedMotion) {
        this.reducedMotion = reducedMotion;
        notifyDataSetChanged();
    }

    /**
     * Rebuilds the tiles. A shown module card stands in for every tile of its package (same component,
     * so focus follows it); hidden_apps wins over a card, and a card's package in dock_apps takes that slot.
     */
    /** What the tiles were last built from; the same list next time means there is nothing to redo. */
    private List<String> builtFrom;


    /**
     * The app tiles of the last build, by component and install path: a rebuild (one app updated,
     * installed or removed) loads only what changed, and the rest keep their artwork and sampled glow.
     */
    private Map<String, Entry> builtApps = new HashMap<>();

    /**
     * Rebuilds the tiles, unless the launchable apps, their installed versions and the cards are
     * exactly what the tiles were last built from. Loading every banner, icon and label is most of
     * what coming back to Home costs, it runs before Home can draw, and almost every return finds
     * nothing changed.
     *
     * @return whether the tiles were rebuilt
     */
    private final TileIds tileIds=new TileIds();
    private final Map<String,Integer> positions=new HashMap<>();
    private final ArtworkCache artwork=new ArtworkCache();
    private final java.util.concurrent.ExecutorService decoder=java.util.concurrent.Executors.newSingleThreadExecutor();
    private final android.os.Handler main=new android.os.Handler(android.os.Looper.getMainLooper());
    private final Map<String,String> labelCache=new HashMap<>(); // catalog worker only
    void close(){decoder.shutdownNow();artwork.evictAll();}
    void trim(){artwork.evictAll();}
    static final class Catalog{
        final List<ResolveInfo> found;
        final Set<String> components=new HashSet<>();
        final Map<String,String> labels;
        final boolean settings;
        Catalog(List<ResolveInfo> found,Map<String,String> labels,boolean settings){
            this.found=found;
            this.labels=labels;
            this.settings=settings;
            for(ResolveInfo ri:found)if(ri.activityInfo!=null)
                components.add(new ComponentName(ri.activityInfo.packageName,ri.activityInfo.name).flattenToShortString());
        }
    }
    Catalog discover() {
        PackageManager pm = ctx.getPackageManager();
        Intent probe = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER);
        List<ResolveInfo> found = new ArrayList<>(pm.queryIntentActivities(probe, 0));
        // A phone-only app named in dock_apps (e.g. the phone Play Store some boxes ship) has no leanback
        // entry; take its ordinary launcher activity instead. Apps not named stay hidden.
        Set<String> listed = new HashSet<>();
        for (ResolveInfo ri : found) if (ri.activityInfo != null) listed.add(ri.activityInfo.packageName);
        for (String pkg : favourites) {
            if (listed.contains(pkg)) continue;
            Intent phone = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setPackage(pkg);
            List<ResolveInfo> more = pm.queryIntentActivities(phone, 0);
            if (!more.isEmpty() && more.get(0).activityInfo != null) {
                found.add(more.get(0));
                listed.add(pkg);
            }
        }
        Set<ComponentName> seen=new HashSet<>();
        found.removeIf(ri->ri.activityInfo==null || !seen.add(
                new ComponentName(ri.activityInfo.packageName,ri.activityInfo.name)));
        Map<String,String> labels=new HashMap<>();
        for(ResolveInfo ri:found){
            if(ri.activityInfo==null)continue;
            String pkg=ri.activityInfo.packageName;
            String token=new ComponentName(pkg,ri.activityInfo.name).flattenToShortString()+"@"+ri.activityInfo.applicationInfo.sourceDir;
            String label=labelCache.get(token);
            if(label==null)try{
                label=Cards.cleanLabel(String.valueOf(ri.loadLabel(pm)),pkg);
            }catch(RuntimeException missing){label=pkg;}
            labels.put(token,label);
        }
        labelCache.clear();
        labelCache.putAll(labels);
        return new Catalog(found,labels,showHomeSettings && pm.resolveActivity(new Intent(Settings.ACTION_HOME_SETTINGS),0)!=null);
    }

    boolean reload(List<Cards.Card> cards,Catalog catalog){
        List<ResolveInfo> found=catalog.found;
        // The install path moves when an app is updated, so it stands in for the version: an update
        // that brought a new banner still gets a rebuild.
        List<String> parts = new ArrayList<>();
        for (ResolveInfo ri : found) {
            if (ri.activityInfo == null) continue;
            parts.add(ri.activityInfo.packageName + '/' + ri.activityInfo.name + '@'
                    + ri.activityInfo.applicationInfo.sourceDir);
        }
        for (Cards.Card c : cards) {
            parts.add('#' + c.pkg + '/' + c.component.flattenToShortString() + '|' + c.label + '|'
                    + c.caption + '|' + c.accent);
        }
        Collections.sort(parts);
        // Policy changes must invalidate the catalog even when installed packages are unchanged.
        parts.add(ProfileManager.getActiveProfile(ctx).id);
        parts.add(ctx.getResources().getConfiguration().getLocales().toLanguageTags());
        boolean child=ChildModeManager.isChildModeEnabled(ctx);
        Set<String> blocked=child?new HashSet<>(ChildModeManager.getHiddenApps(ctx)):Collections.emptySet();
        parts.add(String.valueOf(child));
        parts.add(new java.util.TreeSet<>(blocked).toString());
        parts.add(arranged.toString());
        if(shelf!=null) {
            parts.add(String.valueOf(shelf.capacity()));
            parts.add(shelf.pins.toString());
            parts.add(shelf.order.toString());
            parts.add(shelf.hidden.toString());
        }
        parts.add(String.valueOf(catalog.settings));
        parts.add(String.valueOf(dockSize));
        if (parts.equals(builtFrom) && !items.isEmpty()) return false;
        Map<String, Cards.Card> cardByPkg = new HashMap<>();
        for (Cards.Card c : cards) cardByPkg.put(c.pkg, c);
        List<Entry> fresh = new ArrayList<>();
        Map<String, Entry> apps = new HashMap<>();
        for (ResolveInfo ri : found) {
            if (ri.activityInfo == null) continue;
            String pkg = ri.activityInfo.packageName;
            if (pkg.equals(ctx.getPackageName()) || hidden.contains(pkg) || blocked.contains(pkg)) continue;
            ComponentName component = new ComponentName(pkg, ri.activityInfo.name);
            Cards.Card card = cardByPkg.get(pkg);
            if (card != null && !card.component.equals(component)) continue;   // the card stands in for this tile
            String key = component.flattenToShortString() + '@' + ri.activityInfo.applicationInfo.sourceDir;
            Entry built = card == null ? builtApps.get(key) : null;
            if (built != null) {
                fresh.add(built);
                apps.put(key, built);
                continue;
            }
            Entry entry=card==null?new Entry(catalog.labels.get(key),component,null,null)
                    :new Entry(Entry.CARD,card.label,component,null,null,card.caption,card.accent);
            entry.source=ri;
            entry.token=key;
            fresh.add(entry);
            if(card==null)apps.put(key,entry);
        }
        builtApps = apps;
        Map<String, Integer> place = new HashMap<>();
        for (int i = 0; i < arranged.size(); i++) place.put(arranged.get(i), i);
        Collections.sort(fresh, (a, b) -> {
            // The order someone arranged comes first; apps it has not seen yet go after it.
            Integer pa = place.get(a.component.flattenToShortString()), pb = place.get(b.component.flattenToShortString());
            if (pa != null || pb != null) {
                if (pa == null) return 1;
                if (pb == null) return -1;
                return Integer.compare(pa, pb);
            }
            int fa = favourites.indexOf(a.pkg), fb = favourites.indexOf(b.pkg);
            if (fa >= 0 || fb >= 0) {
                if (fa < 0) return 1;
                if (fb < 0) return -1;
                return Integer.compare(fa, fb);
            }
            // Cards come right after the configured dock apps, before the alphabetical grid.
            boolean ca = a.kind == Entry.CARD, cb = b.kind == Entry.CARD;
            if (ca != cb) return ca ? -1 : 1;
            return a.label.compareToIgnoreCase(b.label);
        });
        if(shelf!=null) shelf.apply(fresh,e->e.component.flattenToShortString());
        // Optional "Default home" tile (config.xml), only when this TV actually has a home-screen picker.
        if (catalog.settings) {
            fresh.add(new Entry(Entry.HOME_SETTINGS, ctx.getString(R.string.home_settings),
                    new ComponentName(ctx, HomeSettingsActivity.class), null,
                    ctx.getDrawable(R.drawable.ic_home_settings), null, 0));
        }
        items.clear();
        items.addAll(fresh);
        indexItems();
        builtFrom = parts;
        notifyDataSetChanged();
        return true;
    }

    private Drawable loadBanner(PackageManager pm, ResolveInfo ri) {
        int id = ri.activityInfo.banner;
        if (id == 0) id = ri.activityInfo.applicationInfo.banner;
        if (id != 0) {
            try {
                Resources resources = pm.getResourcesForApplication(ri.activityInfo.applicationInfo);
                // Keep at least xhdpi detail rather than downsampling artwork before the focus zoom.
                int density = Math.max(DisplayMetrics.DENSITY_XHIGH, ctx.getResources().getDisplayMetrics().densityDpi);
                return resources.getDrawableForDensity(id, density, null);
            } catch (PackageManager.NameNotFoundException | Resources.NotFoundException ignored) {
            }
        }
        return ri.activityInfo.loadBanner(pm);
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_app, parent, false);
        float density = parent.getResources().getDisplayMetrics().density;
        int width = parent.getWidth() > 0 ? parent.getWidth() : parent.getMeasuredWidth();
        int inner = width - parent.getPaddingLeft() - parent.getPaddingRight();
        int w = tileWidthPx(inner, dockSize, density), h = tileHeightPx(w);
        View card = v.findViewById(R.id.card);
        ViewGroup.LayoutParams cardLp = card.getLayoutParams();
        cardLp.width = w;
        cardLp.height = h;
        card.setLayoutParams(cardLp);
        View name = v.findViewById(R.id.name);
        ViewGroup.MarginLayoutParams nameLp = (ViewGroup.MarginLayoutParams) name.getLayoutParams();
        nameLp.width = w;
        nameLp.topMargin = h + Math.round(7 * density);
        name.setLayoutParams(nameLp);
        return new Holder(v, listener, reducedMotion);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder h, int position) {
        h.reducedMotion = this.reducedMotion || features!=null && features.light();
        Entry e = items.get(position);
        h.name.setText(e.name);
        boolean pinned=shelf!=null && shelf.pinned(keyAt(position));
        float density=h.card.getResources().getDisplayMetrics().density;
        boolean iconsOnly=features!=null && features.presentation()==ShortcutStyle.ICONS && position<=lastMovable();
        h.card.findViewById(R.id.favouriteMark).setVisibility(pinned && (features==null||features.stars()&&!features.minimal())?View.VISIBLE:View.GONE);
        h.card.setContentDescription((pinned?"★ ":"")+e.name);
        h.name.setVisibility((features!=null && features.presentation()==ShortcutStyle.ICONS || position < dockSize) ? View.INVISIBLE : View.VISIBLE);   // the dock has no labels
        boolean focused = h.card.isFocused();   // a rebind after reload() can hit the focused tile
        h.name.setAlpha(focused ? 1f : 0f);
        h.card.setScaleX(focused ? FOCUS_SCALE : 1f);
        h.card.setScaleY(focused ? FOCUS_SCALE : 1f);
        int mode=features!=null && position<=lastMovable()?features.icon(keyAt(position)):0;
        LetterIcon.style(h.banner,mode);
        LetterIcon.style(h.icon,mode);
        Drawable art=mode==FeatureRules.LETTER?new LetterIcon(e.name,Design.ACCENT):art(e);
        h.halo=features!=null && features.glow() && !features.light() && position<=lastMovable()?
                new FocusHalo(FocusHalo.sample(art,Design.ACCENT),6*density,cornerRadius(h.card.getLayoutParams().width,density)):null;
        h.card.setForeground(focused?h.halo:null);
        if (mode!=FeatureRules.LETTER && e.bannerArt && art!=null) {
            h.banner.setImageDrawable(art);
            h.banner.setVisibility(View.VISIBLE);
            h.icon.setVisibility(View.GONE);
            h.label.setVisibility(View.GONE);
        } else {
            h.banner.setImageDrawable(null);
            h.banner.setVisibility(View.GONE);
            h.icon.setImageDrawable(art);
            h.icon.setVisibility(View.VISIBLE);
            h.label.setText(e.label);
            h.label.setVisibility(iconsOnly && art!=null?View.GONE:View.VISIBLE);
            FrameLayout.LayoutParams lp=(FrameLayout.LayoutParams)h.icon.getLayoutParams();
            lp.bottomMargin=iconsOnly?0:Math.round(14*density);
            h.icon.setLayoutParams(lp);
        }
        h.card.setOnClickListener(v -> launch(e, v));
        h.card.setOnLongClickListener(v -> {
            int pos = h.getBindingAdapterPosition();
            if (listener != null && pos != RecyclerView.NO_POSITION && listener.onTileHeld(pos, v)) return true;
            openAppInfo(e);
            return true;
        });
    }

    @Override
    public void onBindViewHolder(@NonNull Holder h, int position, @NonNull List<Object> payloads) {
        if (payloads.size() == 1 && payloads.get(0) == DOCK_CHANGED) {
            h.name.setVisibility((features!=null && features.presentation()==ShortcutStyle.ICONS || position < dockSize) ? View.INVISIBLE : View.VISIBLE);
            return;
        }
        onBindViewHolder(h, position);
    }

    /** Android's page for the app at {@code position}: storage, permissions, uninstall. */
    void openAppInfo(int position) {
        if (position >= 0 && position < items.size()) openAppInfo(items.get(position));
    }

    private void openAppInfo(Entry e) {
        Intent i = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + e.pkg));
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        try {
            ctx.startActivity(i);
        } catch (ActivityNotFoundException ignored) {
        }
    }

    /** Whether the tile at {@code position} can be moved: every app can, the Default home tile cannot. */
    boolean canMove(int position) {
        return position >= 0 && position < items.size() && items.get(position).kind != Entry.HOME_SETTINGS;
    }

    /** The last position a moved tile can take: before the Default home tile, which stays last. */
    int lastMovable() {
        int last = items.size() - 1;
        while (last >= 0 && items.get(last).kind == Entry.HOME_SETTINGS) last--;
        return last;
    }

    /**
     * Moves the tile at {@code from} to {@code to}, the tiles between shifting to make room, and keeps
     * the new order. Returns false when it cannot go there.
     */
    boolean move(int from, int to) {
        if (from == to || !canMove(from) || to < 0 || to > lastMovable()) return false;
        Entry e = items.remove(from);
        items.add(to, e);
        indexItems();
        notifyItemMoved(from, to);
        // A tile crossing into or out of the dock shows or hides its name.
        int lo = Math.min(from, to), hi = Math.max(from, to);
        if (lo < dockSize && hi >= dockSize) notifyItemRangeChanged(lo, hi - lo + 1, DOCK_CHANGED);
        arranged.clear();
        for (Entry x : items) if (x.kind != Entry.HOME_SETTINGS) arranged.add(x.component.flattenToShortString());
        ctx.getSharedPreferences(ORDER_PREFS, Context.MODE_PRIVATE).edit()
                .putString(ORDER_KEY, android.text.TextUtils.join("\n", arranged)).apply();
        return true;
    }

    /** Opens the tile's activity by explicit component, with no extras: a card can name nothing else. */
    private void launch(Entry e, View from) {
        SoundEffects.playSelect();
        if (e.kind == Entry.HOME_SETTINGS) {
            ctx.startActivity(new Intent(ctx, HomeSettingsActivity.class)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            return;
        }
        if (ChildModeManager.isAppLocked(ctx, e.pkg)) {
            ChildModeManager.promptPin(ctx, e.label, null, new ChildModeManager.PinCallback() {
                @Override
                public void onSuccess() {
                    performLaunch(e, from);
                }

                @Override
                public void onCancelled() {}
            });
            return;
        }
        performLaunch(e, from);
    }

    private void performLaunch(Entry e, View from) {
        Intent i = new Intent(Intent.ACTION_MAIN)
                .addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER)
                .setComponent(e.component)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
        try {
            RecentAppsManager.recordAppLaunch(ctx, e.pkg);
            ctx.startActivity(i, launchOptions(from));
        } catch (Exception ex) {
            Toast.makeText(ctx, ctx.getString(R.string.cant_open, e.label), Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    @Override
    public long getItemId(int position) {
        return tileIds.id(keyAt(position));
    }

    /** Stable key for the app at a position (its component), or null. */
    String keyAt(int position) {
        return position >= 0 && position < items.size() ? items.get(position).component.flattenToShortString() : null;
    }

    /** Position of the app with this key, or -1 when it is gone. */
    int positionOf(String key) {
        return key==null?-1:positions.getOrDefault(key,-1);
    }
    private void indexItems(){
        positions.clear();
        for(int i=0;i<items.size();i++)positions.put(keyAt(i),i);
    }

    void configureArtwork(boolean light){
        artwork.configure(light);
        for(Entry e:items){
            e.spot=null;
            if(e.kind==Entry.APP)e.ambient=0;
        }
    }
    private String artToken(Entry e,boolean iconsOnly){
        return (iconsOnly?"icon/":"banner/")+artwork.limit(!iconsOnly)+"/"+e.token;
    }
    Drawable cachedDeckArt(int position){
        if(position<0 || position>=items.size())return null;
        Entry e=items.get(position);
        return e.source==null?e.icon:artwork.get(artToken(e,features!=null && features.presentation()==ShortcutStyle.ICONS));
    }
    private Drawable art(Entry e){
        if(e.source==null)return e.icon;
        if(features!=null && features.safe())return new LetterIcon(e.name,Design.ACCENT);
        boolean iconsOnly=features!=null && features.presentation()==ShortcutStyle.ICONS;
        String token=artToken(e,iconsOnly);
        Drawable cached=artwork.get(token);
        if(cached!=null){
            e.bannerArt=!iconsOnly && e.hasBanner;
            return cached;
        }
        if(token.equals(e.pending) || decoder.isShutdown())return null;
        e.pending=token;
        int bannerLimit=artwork.limit(true),iconLimit=artwork.limit(false);
        decoder.execute(()->{
            PackageManager pm=ctx.getPackageManager();
            Drawable raw=null;
            if(!iconsOnly)try{raw=loadBanner(pm,e.source);}
            catch(RuntimeException unavailable){/* Try the icon instead. */}
            Drawable banner=ArtworkCache.fit(raw,ctx.getResources(),bannerLimit);
            final boolean wide=banner!=null;
            if(!wide)try{raw=e.source.loadIcon(pm);}
            catch(RuntimeException unavailable){raw=pm.getDefaultActivityIcon();}
            Drawable result=wide?banner:ArtworkCache.fit(raw,ctx.getResources(),iconLimit);
            Drawable image=result!=null?result:ArtworkCache.fit(pm.getDefaultActivityIcon(),ctx.getResources(),iconLimit);
            main.post(()->{
                if(!token.equals(e.pending))return;
                e.pending=null;
                if(decoder.isShutdown() || image==null || bannerLimit!=artwork.limit(true)
                        || features!=null && features.safe())return;
                String key=e.component.flattenToShortString();
                int pos=positionOf(key);
                if(pos<0 || items.get(pos)!=e)return;
                artwork.put(token,image);
                if(!iconsOnly)e.hasBanner=wide;
                if(iconsOnly!=(features!=null && features.presentation()==ShortcutStyle.ICONS))return;
                e.bannerArt=wide;
                e.spot=null;
                if(e.kind==Entry.APP)e.ambient=0;
                if(ctx instanceof MainActivity)((MainActivity)ctx).artReady(this,pos,key,image);
            });
        });
        return null;
    }

    /** For Lautan's list (LautanList): the app's name, banner, icon, and opening it. */
    String nameAt(int position) {
        return position >= 0 && position < items.size() ? items.get(position).name : "";
    }

    Drawable deckArt(int position){
        return position>=0 && position<items.size()?art(items.get(position)):null;
    }

    Drawable bannerAt(int position) {
        return position>=0 && position<items.size() && items.get(position).bannerArt?art(items.get(position)):null;
    }

    Drawable iconAt(int position) {
        return position>=0 && position<items.size() && !items.get(position).bannerArt?art(items.get(position)):null;
    }

    void launchAt(int position, View from) {
        if (position >= 0 && position < items.size()) launch(items.get(position), from);
    }

    /**
     * The opening transition: the app grows out of the pressed tile (Android's scale-up, nothing of ours runs),
     * or a plain fade when there is no tile or motion is reduced.
     */
    private android.os.Bundle launchOptions(View from) {
        try {
            if (from != null && from.isAttachedToWindow() && !reducedMotion) {
                return android.app.ActivityOptions.makeScaleUpAnimation(from, 0, 0, from.getWidth(), from.getHeight()).toBundle();
            }
            return android.app.ActivityOptions.makeCustomAnimation(ctx, android.R.anim.fade_in, android.R.anim.fade_out).toBundle();
        } catch (RuntimeException ignored) {
            return null;
        }
    }

    String labelAt(int position) {
        return position >= 0 && position < items.size() ? items.get(position).label : "";
    }

    /**
     * Sorot's backdrop colours for an app: {main, second}. The main colour is the vivid one sampled from the
     * banner (ambientColorAt); the second is the most colourful pixel at least 35° of hue away from it, or the
     * main colour turned 35° and dimmed when the banner has only one colour. Cached per entry.
     */
    private Drawable colourSource(Entry entry){
        return features!=null && features.icon(entry.component.flattenToShortString())==FeatureRules.LETTER
                ?new LetterIcon(entry.name,Design.ACCENT):art(entry);
    }
    int[] spotColoursAt(int position) {
        if (position < 0 || position >= items.size()) return new int[]{0xFF444444, 0xFF333333};
        Entry e = items.get(position);
        if (e.spot == null) {
            int main = ambientColorAt(position);
            e.spot = new int[]{main, secondColor(colourSource(e), main)};
        }
        return e.spot;
    }

    static int secondColor(Drawable live, int main) {
        float[] m = new float[3], hsv = new float[3];
        Color.colorToHSV(main, m);
        int best = 0;
        float bestScore = 0.2f;
        if (live != null) {
            Drawable d = live.getConstantState() != null ? live.getConstantState().newDrawable().mutate() : live;
            Rect saved = new Rect(d.getBounds());
            int n = 12;
            Bitmap bmp = Bitmap.createBitmap(n, n, Bitmap.Config.ARGB_8888);
            d.setBounds(0, 0, n, n);
            d.draw(new Canvas(bmp));
            d.setBounds(saved);
            for (int y = 0; y < n; y++) {
                for (int x = 0; x < n; x++) {
                    int px = bmp.getPixel(x, y);
                    Color.colorToHSV(px, hsv);
                    float dh = Math.abs(hsv[0] - m[0]);
                    if (Math.min(dh, 360f - dh) < 35f) continue;
                    float score = hsv[1] * Math.min(1f, hsv[2] * 1.4f);
                    if (score > bestScore) {
                        bestScore = score;
                        best = px;
                    }
                }
            }
            bmp.recycle();
        }
        if (best != 0) {
            Color.colorToHSV(best, hsv);
            hsv[2] = Math.max(0.45f, hsv[2]);
            return Color.HSVToColor(hsv);
        }
        m[0] = (m[0] + 35f) % 360f;
        m[1] = m[1] * 0.8f;
        m[2] = m[2] * 0.75f;
        return Color.HSVToColor(m);
    }

    /** A vivid colour sampled from the app's banner (or icon), cached per entry; a card's accent when it set one. */
    int ambientColorAt(int position) {
        if (position < 0 || position >= items.size()) return 0xFF444444;
        Entry e = items.get(position);
        if (e.ambient == 0) e.ambient = vividColor(colourSource(e));
        return e.ambient;
    }

    private static int vividColor(Drawable live) {
        if (live == null) return 0xFF444444;
        // Draw a private copy: changing the bounds of the drawable an ImageView shows would blank the tile.
        Drawable d = live.getConstantState() != null ? live.getConstantState().newDrawable().mutate() : live;
        Rect saved = new Rect(d.getBounds());
        int n = 12;
        Bitmap bmp = Bitmap.createBitmap(n, n, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        d.setBounds(0, 0, n, n);
        d.draw(c);
        d.setBounds(saved);
        float[] hsv = new float[3];
        int best = 0xFF444444;
        float bestScore = -1f;
        long r = 0, g = 0, b = 0;
        for (int y = 0; y < n; y++) {
            for (int x = 0; x < n; x++) {
                int p = bmp.getPixel(x, y);
                r += Color.red(p);
                g += Color.green(p);
                b += Color.blue(p);
                Color.colorToHSV(p, hsv);
                float score = hsv[1] * Math.min(1f, hsv[2] * 1.4f);   // saturated and not too dark
                if (score > bestScore) {
                    bestScore = score;
                    best = p;
                }
            }
        }
        bmp.recycle();
        if (bestScore < 0.25f) {   // nearly monochrome banner (e.g. white): use its average, lifted
            int avg = Color.rgb((int) (r / (n * n)), (int) (g / (n * n)), (int) (b / (n * n)));
            Color.colorToHSV(avg, hsv);
            hsv[2] = Math.max(hsv[2], 0.55f);
            return Color.HSVToColor(hsv);
        }
        Color.colorToHSV(best, hsv);
        hsv[1] = Math.min(1f, hsv[1] * 1.1f);
        hsv[2] = Math.max(0.5f, hsv[2]);
        return Color.HSVToColor(hsv);
    }

    /** Corner radius for a tile of this width: 16dp at the design width, proportionally less when smaller. */
    static float cornerRadius(int tileWidthPx, float density) {
        return 16f * density * Math.min(1f, tileWidthPx / (DESIGN_W_DP * density));
    }

    static final class Holder extends RecyclerView.ViewHolder {
        /** The sheen crosses the tile once (0.45 s, movement only); on losing focus it stops and hides. */
        void sweep(boolean focused, float density) {
            sheen.animate().cancel();
            if (!focused) {
                sheen.setVisibility(View.INVISIBLE);
                return;
            }
            float w = card.getWidth();
            if (w <= 0) return;
            sheen.setTranslationX(-56 * density);
            sheen.setVisibility(View.VISIBLE);
            sheen.animate().translationX(w).setDuration(450)
                    .setInterpolator(new android.view.animation.PathInterpolator(0.4f, 0f, 0.2f, 1f))
                    .withEndAction(() -> sheen.setVisibility(View.INVISIBLE)).start();
        }

        FocusHalo halo;
        final View card;
        final ImageView banner;
        final ImageView icon;
        final TextView label;
        final TextView name;
        boolean reducedMotion;
        /** A soft diagonal highlight that crosses the banner once when focus lands (hidden otherwise). */
        private final View sheen;

        Holder(View v, TileListener listener, boolean reducedMotion) {
            super(v);
            card = v.findViewById(R.id.card);
            banner = v.findViewById(R.id.banner);
            icon = v.findViewById(R.id.icon);
            label = v.findViewById(R.id.label);
            name = v.findViewById(R.id.name);
            this.reducedMotion = reducedMotion;

            final float density = v.getResources().getDisplayMetrics().density;
            card.setOutlineProvider(new ViewOutlineProvider() {
                @Override
                public void getOutline(View view, Outline outline) {
                    // 16dp at the design width, scaled down with the tile so small tiles keep the same shape.
                    outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(), cornerRadius(view.getWidth(), density));
                }
            });
            card.setClipToOutline(true);

            sheen = new View(v.getContext());
            sheen.setBackground(new android.graphics.drawable.GradientDrawable(
                    android.graphics.drawable.GradientDrawable.Orientation.LEFT_RIGHT,
                    new int[]{0x00FFFFFF, 0x38FFFFFF, 0x00FFFFFF}));
            sheen.setRotation(14f);
            sheen.setVisibility(View.INVISIBLE);
            if (card instanceof FrameLayout) {
                ((FrameLayout) card).addView(sheen, new FrameLayout.LayoutParams(
                        Math.round(56 * density), Math.round(240 * density), android.view.Gravity.CENTER_VERTICAL));
            }

            card.setOnKeyListener((view, keyCode, event) -> {
                if (event.getAction() != KeyEvent.ACTION_DOWN) return false;
                if (keyCode != KeyEvent.KEYCODE_DPAD_UP && keyCode != KeyEvent.KEYCODE_DPAD_DOWN
                        && keyCode != KeyEvent.KEYCODE_DPAD_LEFT && keyCode != KeyEvent.KEYCODE_DPAD_RIGHT) return false;
                int pos = getBindingAdapterPosition();
                return listener != null && pos != RecyclerView.NO_POSITION && listener.onTileVerticalKey(pos, keyCode);
            });

            card.setOnFocusChangeListener((view, focused) -> {
                view.setForeground(focused?halo:null);
                float s = focused ? FOCUS_SCALE : 1.0f;
                view.animate().cancel();
                name.animate().cancel();
                if (reducedMotion) {
                    // No overshoot: the extra frames redraw the banner and the dock band on a weak GPU.
                    view.animate().scaleX(s).scaleY(s)
                            .setDuration(focused ? 100 : 70)
                            .setInterpolator(ZOOM_REDUCED)
                            .withLayer()
                            .start();
                    name.animate().alpha(focused ? 1f : 0f).setDuration(90).withLayer().start();
                } else {
                    view.animate().scaleX(s).scaleY(s)
                            .setDuration(focused ? 320 : 240)
                            .setInterpolator(focused ? ZOOM_IN : ZOOM_OUT)
                            .withLayer()
                            .start();
                    name.animate().alpha(focused ? 1f : 0f)
                            .translationY(focused ? density * 3f : -density * 5f)
                            .setDuration(160).withLayer().start();
                    sweep(focused, density);
                }
                int pos = getBindingAdapterPosition();
                if (focused && listener != null && pos != RecyclerView.NO_POSITION) {
                    listener.onTileFocused(pos, view);
                }
            });
        }
    }
}
