package com.gathin.tvhome;

import android.app.AlertDialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.GridLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.util.HashSet;
import java.util.Set;

/**
 * Manages Child Mode, PIN security, App Lock, and Hidden Apps for Glass TV Home.
 */
public final class ChildModeManager {
    private static final String PREFS_NAME = "child_mode_prefs";
    private static final String KEY_ENABLED = "child_mode_enabled";
    private static final String KEY_PIN = "security_pin";
    private static final String KEY_LOCKED_APPS = "locked_apps";
    private static final String KEY_HIDDEN_APPS = "hidden_apps";

    public interface PinCallback {
        void onSuccess();
        void onCancelled();
    }

    private ChildModeManager() {}

    public static boolean isChildModeEnabled(Context ctx) {
        if (ctx == null) return false;
        return ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getBoolean(KEY_ENABLED, false);
    }

    public static void setChildModeEnabled(Context ctx, boolean enabled) {
        if (ctx == null) return;
        ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putBoolean(KEY_ENABLED, enabled)
                .apply();
    }

    private static final String VERIFIER = "pin_mac_v1";

    static boolean enrolled(Context ctx) {
        SharedPreferences prefs = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        return prefs.contains(VERIFIER) || prefs.contains(KEY_PIN) || isChildModeEnabled(ctx);
    }

    private static byte[] mac(String pin, boolean create) throws Exception {
        java.security.KeyStore store = java.security.KeyStore.getInstance("AndroidKeyStore");
        store.load(null);
        java.security.Key key = store.getKey(VERIFIER, null);
        if (key == null && create) {
            javax.crypto.KeyGenerator generator = javax.crypto.KeyGenerator.getInstance("HmacSHA256", "AndroidKeyStore");
            generator.init(new android.security.keystore.KeyGenParameterSpec.Builder(VERIFIER,
                    android.security.keystore.KeyProperties.PURPOSE_SIGN)
                    .setDigests(android.security.keystore.KeyProperties.DIGEST_SHA256).build());
            key = generator.generateKey();
        }
        javax.crypto.Mac mac = javax.crypto.Mac.getInstance("HmacSHA256");
        mac.init(key);
        return mac.doFinal(pin.getBytes(java.nio.charset.StandardCharsets.US_ASCII));
    }

    private static void save(Context ctx, String pin) throws Exception {
        String value = android.util.Base64.encodeToString(mac(pin, true), android.util.Base64.NO_WRAP);
        ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().putString(VERIFIER, value)
                .remove(KEY_PIN).remove("failures").remove("retry_at").apply();
    }

    private static boolean verifyPin(Context ctx, String pin) throws Exception {
        SharedPreferences prefs = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        String expected = prefs.getString(VERIFIER, null);
        // Only already-enabled legacy installations may still have the old implicit PIN.
        boolean valid = expected == null
                ? pin.equals(prefs.getString(KEY_PIN, isChildModeEnabled(ctx) ? "0000" : null))
                : java.security.MessageDigest.isEqual(android.util.Base64.decode(expected, android.util.Base64.NO_WRAP),
                        mac(pin, false));
        if (valid) {
            if (expected == null) save(ctx, pin);
            else prefs.edit().remove("failures").remove("retry_at").apply();
        } else {
            int failures = prefs.getInt("failures", 0) + 1;
            prefs.edit().putInt("failures", failures % 5)
                    .putLong("retry_at", failures >= 5 ? System.currentTimeMillis() + 30000 : 0).apply();
        }
        return valid;
    }

    public static boolean isAppLocked(Context ctx, String pkg) {
        if (ctx == null || pkg == null) return false;
        if (!isChildModeEnabled(ctx)) return false;
        Set<String> set = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getStringSet(KEY_LOCKED_APPS, null);
        return set != null && set.contains(pkg);
    }

    public static void setAppLocked(Context ctx, String pkg, boolean locked) {
        if (ctx == null || pkg == null) return;
        SharedPreferences sp = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        Set<String> set = new HashSet<>(sp.getStringSet(KEY_LOCKED_APPS, new HashSet<>()));
        if (locked) set.add(pkg);
        else set.remove(pkg);
        sp.edit().putStringSet(KEY_LOCKED_APPS, set).apply();
    }

    public static Set<String> getLockedApps(Context ctx) {
        if (ctx == null) return new HashSet<>();
        return ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getStringSet(KEY_LOCKED_APPS, new HashSet<>());
    }

    public static boolean isAppHidden(Context ctx, String pkg) {
        if (ctx == null || pkg == null) return false;
        if (!isChildModeEnabled(ctx)) return false;
        Set<String> set = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getStringSet(KEY_HIDDEN_APPS, null);
        return set != null && set.contains(pkg);
    }

    public static void setAppHidden(Context ctx, String pkg, boolean hidden) {
        if (ctx == null || pkg == null) return;
        SharedPreferences sp = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        Set<String> set = new HashSet<>(sp.getStringSet(KEY_HIDDEN_APPS, new HashSet<>()));
        if (hidden) set.add(pkg);
        else set.remove(pkg);
        sp.edit().putStringSet(KEY_HIDDEN_APPS, set).apply();
    }

    public static Set<String> getHiddenApps(Context ctx) {
        if (ctx == null) return new HashSet<>();
        return ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getStringSet(KEY_HIDDEN_APPS, new HashSet<>());
    }

    /**
     * Shows a TV-friendly 4-digit PIN dialog with a numeric keypad operable by remote control.
     */
    static String local(Context ctx,String en,String ms,String id){
        return DeckStyle.tr(AppLanguage.getLanguage(ctx),en,ms,id);
    }
    public static void promptPin(Context ctx, String title, String subtitle, PinCallback callback) {
        keypad(ctx, title, subtitle, callback, false);
    }

    static void configure(Context ctx, PinCallback callback) {
        if (enrolled(ctx)) {
            promptPin(ctx, local(ctx,"Confirm current PIN","Sahkan PIN Semasa","Konfirmasi PIN saat ini"), null, new PinCallback() {
                public void onSuccess() { enroll(ctx, callback); }
                public void onCancelled() { callback.onCancelled(); }
            });
        } else enroll(ctx, callback);
    }

    private static void enroll(Context ctx, PinCallback callback) {
        keypad(ctx, local(ctx,"Set a new PIN","Tetapkan PIN Baharu","Atur PIN baru"), local(ctx,"Choose four digits other than 0000","Pilih 4 digit selain 0000","Pilih 4 angka selain 0000"), callback, true);
    }

    private static void keypad(Context ctx, String title, String subtitle, PinCallback callback, boolean setup) {
        float density = ctx.getResources().getDisplayMetrics().density;
        Typeface outfit = ctx.getResources().getFont(R.font.outfit);

        AlertDialog[] dialogHolder = new AlertDialog[1];
        StringBuilder pinBuilder = new StringBuilder();

        LinearLayout root = new LinearLayout(ctx);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER_HORIZONTAL);
        root.setPadding((int) (28 * density), (int) (24 * density), (int) (28 * density), (int) (24 * density));

        // Background
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Design.alpha(Design.SURFACE, 0xF0));
        bg.setCornerRadius(24 * density);
        bg.setStroke((int) (1.5f * density), Design.ink(0x44));
        root.setBackground(bg);

        // Icon
        ImageView iconView = new ImageView(ctx);
        iconView.setImageResource(R.drawable.ic_lock);
        iconView.setColorFilter(Design.AMBER);
        LinearLayout.LayoutParams icLp = new LinearLayout.LayoutParams((int) (38 * density), (int) (38 * density));
        icLp.bottomMargin = (int) (10 * density);
        root.addView(iconView, icLp);

        // Title
        TextView tvTitle = new TextView(ctx);
        tvTitle.setText(title != null ? title : local(ctx,"Security PIN","Keselamatan PIN","PIN keamanan"));
        tvTitle.setTextSize(19);
        tvTitle.setTextColor(Design.TEXT);
        tvTitle.setTypeface(outfit, Typeface.BOLD);
        tvTitle.setGravity(Gravity.CENTER);
        root.addView(tvTitle);

        // Subtitle
        TextView tvSub = new TextView(ctx);
        tvSub.setText(subtitle != null ? subtitle : local(ctx,"Enter your four-digit PIN","Masukkan PIN 4-digit untuk meneruskan","Masukkan PIN 4 angka"));
        tvSub.setTextSize(13);
        tvSub.setTextColor(Design.ink(0xB3));
        tvSub.setTypeface(outfit, Typeface.NORMAL);
        tvSub.setGravity(Gravity.CENTER);
        tvSub.setPadding(0, (int) (4 * density), 0, (int) (16 * density));
        root.addView(tvSub);

        // PIN Dots Display
        LinearLayout dotsRow = new LinearLayout(ctx);
        dotsRow.setOrientation(LinearLayout.HORIZONTAL);
        dotsRow.setGravity(Gravity.CENTER);
        dotsRow.setPadding(0, 0, 0, (int) (20 * density));

        TextView[] dots = new TextView[4];
        for (int i = 0; i < 4; i++) {
            TextView dot = new TextView(ctx);
            dot.setText("○");
            dot.setTextSize(26);
            dot.setTextColor(Design.ink(0x88));
            dot.setPadding((int) (10 * density), 0, (int) (10 * density), 0);
            dots[i] = dot;
            dotsRow.addView(dot);
        }
        root.addView(dotsRow);

        Runnable updateDots = () -> {
            for (int i = 0; i < 4; i++) {
                if (i < pinBuilder.length()) {
                    dots[i].setText("●");
                    dots[i].setTextColor(Design.AMBER);
                } else {
                    dots[i].setText("○");
                    dots[i].setTextColor(Design.ink(0x88));
                }
            }
        };

        String[] first = {null};
        Runnable submit = () -> {
            String pin = pinBuilder.toString();
            pinBuilder.setLength(0);
            updateDots.run();
            try {
                if (setup) {
                    if ("0000".equals(pin)) {
                        tvSub.setText(local(ctx,"Choose a PIN other than 0000","Pilih PIN selain 0000","Pilih PIN selain 0000"));
                        return;
                    }
                    if (first[0] == null) {
                        first[0] = pin;
                        tvSub.setText(local(ctx,"Repeat your new PIN","Masukkan PIN baharu sekali lagi","Ulangi PIN baru"));
                        return;
                    }
                    if (!pin.equals(first[0])) {
                        first[0] = null;
                        tvSub.setText(local(ctx,"PINs differ. Try again","PIN berbeza. Pilih PIN baharu","PIN berbeda. Coba lagi"));
                        return;
                    }
                    save(ctx, pin);
                } else {
                    long wait = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                            .getLong("retry_at", 0) - System.currentTimeMillis();
                    if (wait > 0 && wait <= 30000) {
                        tvSub.setText(local(ctx,"Try again in ","Cuba lagi dalam ","Coba lagi dalam ") + ((wait + 999) / 1000) + "s");
                        return;
                    }
                    if (!verifyPin(ctx, pin)) {
                        tvSub.setText(local(ctx,"Incorrect PIN. Try again.","PIN salah. Sila cuba lagi.","PIN salah. Coba lagi."));
                        return;
                    }
                }
            } catch (Exception e) {
                tvSub.setText(local(ctx,"Secure storage unavailable","Storan keselamatan tidak tersedia.","Penyimpanan aman tidak tersedia"));
                return;
            }
            dialogHolder[0].dismiss();
            callback.onSuccess();
        };

        // Keypad Grid (3 columns: 1-9, then Del, 0, OK)
        GridLayout grid = new GridLayout(ctx);
        grid.setColumnCount(3);
        grid.setAlignmentMode(GridLayout.ALIGN_BOUNDS);

        String[] keys = {"1", "2", "3", "4", "5", "6", "7", "8", "9", "⌫", "0", "OK"};
        View firstKey = null;

        for (String k : keys) {
            Button btn = new Button(ctx);
            btn.setText(k);
            btn.setTextSize(18);
            btn.setTypeface(outfit, Typeface.BOLD);
            btn.setTextColor(Design.TEXT);
            btn.setFocusable(true);
            btn.setClickable(true);

            StateListDrawable sld = new StateListDrawable();
            GradientDrawable f = new GradientDrawable();
            f.setColor(k.equals("OK") ? Design.ACCENT : Design.ACCENT);
            f.setCornerRadius(14 * density);
            GradientDrawable u = new GradientDrawable();
            u.setColor(Design.ink(0x22));
            u.setCornerRadius(14 * density);
            u.setStroke((int) (1 * density), Design.ink(0x33));
            sld.addState(new int[]{android.R.attr.state_focused}, f);
            sld.addState(new int[]{}, u);
            btn.setBackground(sld);

            btn.setOnFocusChangeListener((v, hasFocus) -> {
                btn.setTextColor(hasFocus ? Design.ON_ACCENT : Design.TEXT);
                v.animate().scaleX(hasFocus ? 1.08f : 1.0f).scaleY(hasFocus ? 1.08f : 1.0f).setDuration(120).start();
            });

            btn.setOnClickListener(v -> {
                SoundEffects.playSelect();
                if (k.equals("⌫")) {
                    if (pinBuilder.length() > 0) {
                        pinBuilder.deleteCharAt(pinBuilder.length() - 1);
                        updateDots.run();
                    }
                } else if (k.equals("OK")) {
                    if (pinBuilder.length() == 4) submit.run();
                    else tvSub.setText(local(ctx,"Enter four digits","Sila masukkan 4 digit PIN","Masukkan empat angka"));
                } else if (pinBuilder.length() < 4) {
                    pinBuilder.append(k);
                    updateDots.run();
                    if (pinBuilder.length() == 4) submit.run();
                }
            });

            GridLayout.LayoutParams glp = new GridLayout.LayoutParams();
            glp.width = (int) (68 * density);
            glp.height = (int) (52 * density);
            glp.setMargins((int) (6 * density), (int) (6 * density), (int) (6 * density), (int) (6 * density));
            grid.addView(btn, glp);

            if (firstKey == null) firstKey = btn;
        }

        root.addView(grid);

        // Cancel Button
        Button btnCancel = new Button(ctx);
        btnCancel.setText(local(ctx,"Cancel","Batal","Batal"));
        btnCancel.setTextSize(13);
        btnCancel.setTypeface(outfit, Typeface.NORMAL);
        btnCancel.setTextColor(Design.ink(0xAA));
        btnCancel.setBackgroundColor(Color.TRANSPARENT);
        btnCancel.setFocusable(true);
        btnCancel.setPadding(0, (int) (8 * density), 0, 0);
        btnCancel.setOnFocusChangeListener((v, hasFocus) -> {
            btnCancel.setTextColor(hasFocus ? Design.TEXT : Design.ink(0xAA));
        });
        btnCancel.setOnClickListener(v -> {
            if (dialogHolder[0] != null) dialogHolder[0].dismiss();
            if (callback != null) callback.onCancelled();
        });
        root.addView(btnCancel);

        AlertDialog.Builder builder = new AlertDialog.Builder(ctx, R.style.Theme_TvHome_GlassDialog);
        builder.setView(root);
        AlertDialog dialog = builder.create();
        dialogHolder[0] = dialog;
        dialog.setOnCancelListener(d -> {
            if (callback != null) callback.onCancelled();
        });
        dialog.show();

        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            int w = (int) (340 * density);
            dialog.getWindow().setLayout(w, LinearLayout.LayoutParams.WRAP_CONTENT);
        }

        if (firstKey != null) firstKey.requestFocus();
    }
}
