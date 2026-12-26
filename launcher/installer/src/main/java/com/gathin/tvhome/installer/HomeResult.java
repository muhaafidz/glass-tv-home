package com.gathin.tvhome.installer;

final class HomeResult {
    static boolean verified(String output) {
        String trimmed = output.trim();
        String component = trimmed.substring(trimmed.lastIndexOf('\n') + 1).trim();
        return component.equals("com.gathin.tvhome/.MainActivity")
                || component.equals("com.gathin.tvhome/com.gathin.tvhome.MainActivity");
    }
}
