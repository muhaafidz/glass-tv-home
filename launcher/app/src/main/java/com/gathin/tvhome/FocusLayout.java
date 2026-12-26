package com.gathin.tvhome;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.text.TextUtils;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Opt-in, applied once before measurement. Keep the original views and their accessibility actions. */
final class FocusLayout {
    private static final String KEY = "focus_layout";

    static boolean enabled(Context context) {
        return context.getSharedPreferences("theme_prefs", Context.MODE_PRIVATE).getBoolean(KEY, false);
    }

    static void set(Context context, boolean value) {
        context.getSharedPreferences("theme_prefs", Context.MODE_PRIVATE).edit().putBoolean(KEY, value).apply();
    }

    static void apply(View home, Arrangement look) {
        float d = home.getResources().getDisplayMetrics().density;
        TextView clock = home.findViewById(R.id.clock);
        clock.setTextSize(look.appSpotlight() ? 42 : look.sideList() ? 56 : 68);
        TextView date = home.findViewById(R.id.date);
        date.setTextSize(17);
        for (int id : new int[]{R.id.ayahLabel, R.id.prayerHeader, R.id.prayerPrev, R.id.cardSubtitle}) {
            TextView label = home.findViewById(id);
            label.setTextSize(14);
            label.setLetterSpacing(0.02f);
            label.setTextColor(Design.TEXT);
        }
        TextView countdown = home.findViewById(R.id.prayerNextIn);
        countdown.setTextSize(16);
        countdown.setTextColor(Design.ACCENT);
        countdown.setTypeface(home.getResources().getFont(R.font.outfit_medium));

        // Lead with the next prayer. The complete timetable remains one press away.
        LinearLayout prayer = home.findViewById(R.id.prayerBlock);
        View strip = home.findViewById(R.id.prayerCountdown);
        prayer.removeView(strip);
        prayer.addView(strip, 1);
        if (!look.appSpotlight()) LookType.gone(home, R.id.prayerTable);
        LookType.maxLines(home, R.id.ayahText, look.sideList() ? 3 : 2);
        for (int id : new int[]{R.id.ayahBlock, R.id.prayerBlock}) {
            View card = home.findViewById(id);
            StateListDrawable states = new StateListDrawable();
            states.addState(new int[]{android.R.attr.state_focused}, surface(d, true));
            states.addState(new int[0], surface(d, false));
            card.setBackground(states);
            card.setPadding(Math.round(18*d), Math.round(12*d), Math.round(18*d), Math.round(12*d));
        }
        if (look.sideList()) {
            LookType.rightColumn(home, 0.44f);
        } else if (look.appSpotlight()) {
            TextView title = home.findViewById(R.id.sorotTitle);
            title.setTextSize(40);
            title.setEllipsize(TextUtils.TruncateAt.END);
            LinearLayout hero = home.findViewById(R.id.sorotHero);
            hero.setBackground(surface(d, false));
            hero.setPadding(Math.round(16*d), Math.round(10*d), Math.round(16*d), Math.round(10*d));
            int width = Math.round(home.getResources().getDisplayMetrics().widthPixels * 0.38f);
            hero.getLayoutParams().width = width;
            TextView hint = home.findViewById(R.id.sorotHint);
            hint.setTextColor(Design.TEXT);
            hint.setText("en".equals(AppLanguage.getLanguage(home.getContext()))
                    ? "OK to open  ·  Hold for options" : "OK untuk buka  ·  Tahan untuk pilihan");
        } else {
            // Give the verse more space now that the timetable is in the details dialog.
            LinearLayout.LayoutParams params = (LinearLayout.LayoutParams) prayer.getLayoutParams();
            params.weight = 0.85f;
        }
    }

    private static GradientDrawable surface(float density, boolean focused) {
        GradientDrawable shape = new GradientDrawable();
        shape.setCornerRadius(20 * density);
        shape.setColor(Design.alpha(Design.BG1, focused ? 245 : 204));
        shape.setStroke(Math.max(1, Math.round((focused ? 3 : 1) * density)),
                focused ? Design.ACCENT : Design.ink(45));
        return shape;
    }
}
