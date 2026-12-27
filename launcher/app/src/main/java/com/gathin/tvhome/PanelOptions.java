package com.gathin.tvhome;

/** Derive the visible choices without overwriting preferences for other looks. */
final class PanelOptions {
    private PanelOptions() {}

    static boolean grid(String look) {
        return !Tenang.LOOK_LAUTAN.equals(look) && !Tenang.LOOK_PETAK.equals(look);
    }

    static boolean morning(String look, String palette) {
        return Tenang.LOOK_TENANG.equals(look) && Tenang.AUTO.equals(palette);
    }

    static String background(String choice, boolean motion) {
        return !motion && Backdrop.MOVING.equals(choice) ? Backdrop.STILL : choice;
    }

    static String[] backgrounds(boolean motion) {
        return motion ? Backdrop.CHOICES.clone() : new String[]{Backdrop.STILL, Backdrop.PHOTOS};
    }
}
