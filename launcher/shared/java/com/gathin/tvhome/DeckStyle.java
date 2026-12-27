package com.gathin.tvhome;

import android.content.Context;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;

final class DeckStyle {
    static final String[] PAPER = {"paper", "ink", "sage", "sand", "plum"};
    static final String[] SEA = {"biru", "karang", "bulan", "zamrud", "senjakala"};

    static final String[] LOOKS={"lautan","petak","ufuk","rimba","kaca","senyap","angkasa","warisan"};
    static final String[] SUNSET={"aprikot","nila","mawar","madu","lagun"};
    static final String[] FOREST={"lumut","lagun","nila","madu","mawar"};

    static final String[] GLASS={"ais","mutiara","pudina","ungu","pic"};
    static final String[] QUIET={"kapur","perak","krim","embun","nila"};
    static final String[] SPACE={"orbit","nebula","aurora","marikh","bulan"};
    static final String[] HERITAGE={"zamrud","delima","nilam","kayu","arang"};

    static boolean signature(String look){
        return "kaca".equals(look)||"senyap".equals(look)||"angkasa".equals(look)||"warisan".equals(look);
    }

    static String arrangement(Context context,String look){
        return signature(look)?context.getSharedPreferences("theme_prefs",0).getString(look+"_arrangement","auto"):"auto";
    }

    static String[] colors(String look) {
        switch(look) {
            case "kaca": return GLASS;
            case "senyap": return QUIET;
            case "angkasa": return SPACE;
            case "warisan": return HERITAGE;
            case "lautan": return SEA;
            case "ufuk": return SUNSET;
            case "rimba": return FOREST;
            default: return PAPER;
        }
    }

    final boolean sea, dock, forest, signature, quiet;
    final String look;
    final int haze;
    final int background, tile, text, accent, selected;
    final String palette;

    DeckStyle(boolean sea, String palette) {
        this(sea?"lautan":"petak",palette);
    }

    DeckStyle(String look, String palette) {
        this(look,palette,"auto");
    }

    DeckStyle(String look,String palette,String arrangement) {
        this.look=look;
        signature=signature(look);
        quiet="senyap".equals(look);
        sea="lautan".equals(look);
        boolean custom=signature && ("dock".equals(arrangement)||"columns".equals(arrangement)||"grid".equals(arrangement));
        dock=custom?"dock".equals(arrangement):"ufuk".equals(look)||quiet||"angkasa".equals(look);
        forest=custom?"columns".equals(arrangement):"rimba".equals(look)||"warisan".equals(look);
        this.palette = palette;
        if(signature){
            int i=Math.max(0,java.util.Arrays.asList(colors(look)).indexOf(palette));
            if("kaca".equals(look)){
                background=0xffecf8ff;
                haze=new int[]{0xff88b6fa,0xffb7bccb,0xff65d4be,0xffb79afa,0xffffb586}[i];
                text=0xff122248;
                accent=0xff182f60;
                tile=0x99ffffff;
                selected=0xffffffff;
            } else if(quiet){
                background=0xff000000;
                haze=0;
                text=accent=new int[]{0xfffafafa,0xffbdd0dd,0xffffddb0,0xffaffadd,0xffc7bdff}[i];
                tile=0;
                selected=background;
            } else if("warisan".equals(look)){
                background=new int[]{0xff011d1c,0xff2b0916,0xff071633,0xff231407,0xff120e12}[i];
                haze=new int[]{0xff07574c,0xff77243d,0xff224979,0xff744027,0xff453942}[i];
                text=0xfffff5df;
                accent=0xffffd48a;
                selected=background;
                tile=(background&0xffffff)|0xc9000000;
            } else {
                background=0xff030817;
                haze=new int[]{0xff29539a,0xff663d91,0xff187873,0xff9c4035,0xff59627c}[i];
                accent=new int[]{0xffade8ff,0xffeed2ff,0xffa0ffdd,0xffffcaab,0xffeef3ff}[i];
                text=0xfff5fbff;
                tile=0xdf101b33;
                selected=background;
            }
            return;
        }
        if (dock || forest) {
            switch(palette) {
                case "lumut": background=0xff092b26; haze=0xff568772; accent=0xffdef5b5; break;
                case "lagun": background=0xff082339; haze=0xff35768e; accent=0xff9ff3e7; break;
                case "madu": background=0xff302219; haze=0xffaa6835; accent=0xffffdf93; break;
                case "nila": background=0xff191638; haze=0xff695da0; accent=0xffd5caff; break;
                case "mawar": background=0xff34182d; haze=0xffa44866; accent=0xffffc4d3; break;
                default: background=0xff22162f; haze=0xffb55558; accent=0xffffca87;
            }
            tile=android.graphics.Color.rgb((android.graphics.Color.red(background)+24),
                    android.graphics.Color.green(background)+24,android.graphics.Color.blue(background)+24);
            text=0xfffffaf2;
            selected=background;
            return;
        }
        haze=0;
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

    Drawable artwork(Context ctx) {
        if (quiet) return new android.graphics.drawable.ColorDrawable(background);
        if (signature) return new SignatureArt(this);
        if (sea) return ocean(ctx);
        if (dock || forest) return new Landscape(this);
        return new android.graphics.drawable.ColorDrawable(background);
    }

    Drawable ocean(Context ctx) {
        Drawable art = ctx.getDrawable(R.drawable.lautan_ray).mutate();
        float[] matrix=matrix();
        if(matrix!=null)art.setColorFilter(new ColorMatrixColorFilter(new ColorMatrix(matrix)));
        return art;
    }

    int tint(int color){
        float[] matrix=matrix();
        if(matrix==null)return color;
        int out=0xff000000;
        for(int i=0;i<3;i++){
            float v=matrix[i*5]*android.graphics.Color.red(color)+matrix[i*5+1]*android.graphics.Color.green(color)
                    +matrix[i*5+2]*android.graphics.Color.blue(color);
            out|=Math.max(0,Math.min(255,Math.round(v)))<<(16-i*8);
        }
        return out;
    }

    private float[] matrix() {
        // Keep the surface highlight and deep shadow while shifting the middle tones.
        float[] rgb;
        switch (palette) {
            case "karang": rgb = new float[]{1.04f,.34f,.52f}; break;
            case "bulan": rgb = new float[]{.68f,.85f,1f}; break;
            case "zamrud": rgb = new float[]{.08f,1f,.76f}; break;
            case "senjakala": rgb = new float[]{.66f,.4f,1f}; break;
            default: return null;
        }
        float[] matrix = new float[20];
        for (int i=0; i<3; i++) {
            matrix[i*5] = 1-rgb[i];
            matrix[i*5+1] = rgb[i]*.50f;
            matrix[i*5+2] = rgb[i]*.50f;
        }
        matrix[18]=1;
        return matrix;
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
