package com.gathin.tvhome;

import android.content.Context;
import android.content.res.TypedArray;

/**
 * The active Tenang palette for code that draws in Java. Values come from the activity's theme
 * (the ?attr/tn… tokens in themes_tenang.xml), so Java and XML never disagree. Tenang.apply()
 * loads them in each activity's onCreate; until then they hold Malam.
 *
 * The old Sinar names (CANVAS, SURFACE, HAIRLINE, ...) are kept as fields so existing code works
 * unchanged while the screens are migrated.
 */
final class Design {

    static int BG1 = 0xFF0C1A26, BG2 = 0xFF16303A, BLOB_A = 0x5758AAAA, BLOB_B = 0x427C74C8;
    static int SURFACE = 0xFF182531, SURFACE_RAISED = 0xFF1F2C37, SURFACE_FOCUS = 0xFF27333E, HAIRLINE = 0xFF222F3A;
    static int CARD = 0x0DFFFFFF, CHIP = 0x12FFFFFF, LINE = 0x17FFFFFF;
    static int TEXT = 0xFFE9F0F1, TEXT_MUTED = 0xFF8FA6AB;
    static int ACCENT = 0xFF9FD8C9, ACCENT_SOFT = 0x1F9FD8C9, ACCENT_DIM = 0xFF7FC4B3, ACCENT_GLOW = 0x739FD8C9;
    static int ON_ACCENT = 0xFF0C1A26, WARM = 0xFFF1D3A1;
    static int AMBER = 0xFFF2C27B, AMBER_BG = 0x1FF2C27B, GOOD = 0xFF8FD6A5, CORAL = 0xFFF08A8A;
    static int CYAN = 0xFF8CCFE6, VIOLET = 0xFFA79BE8, WAVE = 0x12FFFFFF;
    /** White on the dark palettes, dark ink on Embun: for translucent washes and lines over the background. */
    static int INK = 0xFFFFFFFF;
    static float STARS = 1f;
    static boolean IS_LIGHT = false;
    /** Look tokens: focus shape (0 ring, 1 slash, 2 white ring), backdrop (0 Tenang, 1 Lautan, 2 Sorot), text slant. */
    static int FOCUS_SHAPE = 0, BACKDROP = 0;
    static float TEXT_SKEW = 0f;
    /** Sinar name for the screen background. */
    static int CANVAS = BG1;

    /** Reads every token from the context's theme; a missing token keeps its current value. */
    static void load(Context ctx) {
        TypedArray a = ctx.obtainStyledAttributes(R.styleable.GlassTokens);
        try {
            BG1 = a.getColor(R.styleable.GlassTokens_tnBg1, BG1); BG2 = a.getColor(R.styleable.GlassTokens_tnBg2, BG2);
            BLOB_A = a.getColor(R.styleable.GlassTokens_tnBlobA, BLOB_A); BLOB_B = a.getColor(R.styleable.GlassTokens_tnBlobB, BLOB_B);
            SURFACE = a.getColor(R.styleable.GlassTokens_tnSurface, SURFACE); SURFACE_RAISED = a.getColor(R.styleable.GlassTokens_tnSurfaceRaised, SURFACE_RAISED);
            SURFACE_FOCUS = a.getColor(R.styleable.GlassTokens_tnSurfaceFocus, SURFACE_FOCUS); HAIRLINE = a.getColor(R.styleable.GlassTokens_tnHairline, HAIRLINE);
            CARD = a.getColor(R.styleable.GlassTokens_tnCard, CARD); CHIP = a.getColor(R.styleable.GlassTokens_tnChip, CHIP); LINE = a.getColor(R.styleable.GlassTokens_tnLine, LINE);
            TEXT = a.getColor(R.styleable.GlassTokens_tnText, TEXT); TEXT_MUTED = a.getColor(R.styleable.GlassTokens_tnMuted, TEXT_MUTED);
            ACCENT = a.getColor(R.styleable.GlassTokens_tnAccent, ACCENT); ACCENT_SOFT = a.getColor(R.styleable.GlassTokens_tnAccentSoft, ACCENT_SOFT);
            ACCENT_DIM = a.getColor(R.styleable.GlassTokens_tnAccentDim, ACCENT_DIM); ACCENT_GLOW = a.getColor(R.styleable.GlassTokens_tnAccentGlow, ACCENT_GLOW);
            ON_ACCENT = a.getColor(R.styleable.GlassTokens_tnOnAccent, ON_ACCENT); WARM = a.getColor(R.styleable.GlassTokens_tnWarm, WARM);
            AMBER = a.getColor(R.styleable.GlassTokens_tnAmber, AMBER); AMBER_BG = a.getColor(R.styleable.GlassTokens_tnAmberBg, AMBER_BG); GOOD = a.getColor(R.styleable.GlassTokens_tnGood, GOOD);
            CORAL = a.getColor(R.styleable.GlassTokens_tnCoral, CORAL); CYAN = a.getColor(R.styleable.GlassTokens_tnCyan, CYAN); VIOLET = a.getColor(R.styleable.GlassTokens_tnViolet, VIOLET);
            WAVE = a.getColor(R.styleable.GlassTokens_tnWave, WAVE);
            INK = a.getColor(R.styleable.GlassTokens_tnInk, INK);
            STARS = a.getFloat(R.styleable.GlassTokens_tnStars, STARS);
            IS_LIGHT = a.getBoolean(R.styleable.GlassTokens_tnIsLight, IS_LIGHT);
            FOCUS_SHAPE = a.getInt(R.styleable.GlassTokens_tnFocusShape, 0);
            BACKDROP = a.getInt(R.styleable.GlassTokens_tnBackdrop, 0);
            TEXT_SKEW = a.getFloat(R.styleable.GlassTokens_tnTextSkew, 0f);
            CANVAS = BG1;
        } finally {
            a.recycle();
        }
    }

    /** The colour with its alpha replaced, 0..255. */
    static int alpha(int color, int alpha) {
        return (alpha << 24) | (color & 0x00FFFFFF);
    }

    /** INK at an alpha: the Tenang way to write the old 0xXXFFFFFF washes. */
    static int ink(int alpha) {
        return alpha(INK, alpha);
    }

    private Design() {}
}
