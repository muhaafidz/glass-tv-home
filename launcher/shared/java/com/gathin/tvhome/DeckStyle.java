package com.gathin.tvhome;

import android.content.Context;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;

final class DeckStyle {
    static final String[] PAPER = {"paper", "ink", "sage", "sand", "plum"};
    static final String[] SEA = {"biru", "karang", "bulan", "zamrud", "senjakala"};

    final boolean sea;
    final int background, tile, text, accent, selected;
    final String palette;

    DeckStyle(boolean sea, String palette) {
        this.sea = sea;
        this.palette = palette;
        if (sea) {
            background = 0xff041544;
            tile = 0xff113060;
            text = 0xffffffff;
            accent = 0xff91edff;
            selected = 0xff03183c;
            return;
        }
        switch (palette) {
            case "ink":
                background=0xff101c2d; tile=0xff22334a; text=0xfff5faff; accent=0xffb5daff; selected=0xff102039; break;
            case "sage":
                background=0xffdce7db; tile=0xfff2f8ee; text=0xff1e342d; accent=0xff265443; selected=0xffffffff; break;
            case "sand":
                background=0xfff0dfcf; tile=0xfffff9ef; text=0xff422a20; accent=0xff85432b; selected=0xffffffff; break;
            case "plum":
                background=0xff241928; tile=0xff38283f; text=0xfffff3ff; accent=0xffedbbe5; selected=0xff28162b; break;
            default:
                background=0xfff1eee6; tile=0xfffffdf9; text=0xff242923; accent=0xff19483c; selected=0xffffffff;
        }
    }

    Drawable ocean(Context ctx) {
        Drawable art = ctx.getDrawable(R.drawable.lautan_ray).mutate();
        // Keep the surface highlight and deep shadow while shifting the middle tones.
        float[] rgb;
        switch (palette) {
            case "karang": rgb = new float[]{1.04f,.34f,.52f}; break;
            case "bulan": rgb = new float[]{.68f,.85f,1f}; break;
            case "zamrud": rgb = new float[]{.08f,1f,.76f}; break;
            case "senjakala": rgb = new float[]{.66f,.4f,1f}; break;
            default: return art;
        }
        float[] matrix = new float[20];
        for (int i=0; i<3; i++) {
            matrix[i*5] = 1-rgb[i];
            matrix[i*5+1] = rgb[i]*.50f;
            matrix[i*5+2] = rgb[i]*.50f;
        }
        matrix[18]=1;
        art.setColorFilter(new ColorMatrixColorFilter(new ColorMatrix(matrix)));
        return art;
    }

    static GradientDrawable box(int fill, float radius, int line, int stroke) {
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(fill);
        bg.setCornerRadius(radius);
        if (line > 0) bg.setStroke(line, stroke);
        return bg;
    }

    static float unit(Context context) {
        android.util.DisplayMetrics dm=context.getResources().getDisplayMetrics();
        return Math.min(Math.max(dm.widthPixels,dm.heightPixels)/960f,Math.min(dm.widthPixels,dm.heightPixels)/540f);
    }

    static String tr(String language, String en, String ms, String id) {
        return "en".equals(language) ? en : "id".equals(language) ? id : ms;
    }
}
