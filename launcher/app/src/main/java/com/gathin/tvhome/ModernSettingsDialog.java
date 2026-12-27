package com.gathin.tvhome;

import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.util.DisplayMetrics;
import android.view.Display;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.OvershootInterpolator;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;

/**
 * Modern floating Glass TV Settings modal matching the Apple TV / modern TV OS 2-column UI.
 * Features:
 * - Left column: Search, Profile & User card, and categorized navigation tabs.
 * - Right column: Dynamic content pane (Multi-user profiles, 7 Animal Avatars, Home, etc.).
 * - TV & Sistem: Displays native 4K Ultra HD panel resolution (3840x2160) & UI scale.
 * - Anti-clipping: Zero crop on focus borders and selection items across all TV screens.
 * - All Candy Box customizations consolidated here.
 */
public final class ModernSettingsDialog {

    private static final int TAB_FEATURES = 9;
    private static final int TAB_APPS = 4;
    private static final int TAB_PROFILE = 0;
    private static final int TAB_HOME_SCREEN = 1;
    private static final int TAB_APPEARANCE = 2;
    private static final int TAB_PRAYER = 3;
    private static final int TAB_REMOTE = 5;
    private static final int TAB_CHILD_MODE = 6;
    private static final int TAB_GENERAL = 7;
    private static final int TAB_TV = 8;

    private static Runnable sDpadLeftTarget;
    private static java.lang.ref.WeakReference<AlertDialog> sActiveDialog;

    public static void dismissCurrent() {
        if (sActiveDialog != null) {
            AlertDialog d = sActiveDialog.get();
            if (d != null && d.isShowing()) {
                try {
                    d.dismiss();
                } catch (Exception ignored) {}
            }
            sActiveDialog = null;
        }
    }

    private static boolean focusRightPane(ViewGroup container) {
        if (container == null) return false;
        for (int i = 0; i < container.getChildCount(); i++) {
            View child = container.getChildAt(i);
            if (child.isFocusable() && child.getVisibility() == View.VISIBLE) {
                child.requestFocus();
                return true;
            }
            if (child instanceof ViewGroup) {
                if (focusRightPane((ViewGroup) child)) return true;
            }
        }
        return false;
    }

    public static void show(MainActivity activity) {
        if (activity == null || activity.isFinishing() || activity.isDestroyed()) return;
        SoundEffects.playSelect();

        float density = activity.getResources().getDisplayMetrics().density;
        DisplayMetrics dm = activity.getResources().getDisplayMetrics();
        Typeface outfit = activity.getResources().getFont(R.font.outfit);
        final boolean animateFocus = focusAnimations(activity);

        AlertDialog[] dialogHolder = new AlertDialog[1];
        int[] activeTab = new int[]{TAB_APPEARANCE};

        final Handler renderHandler = new Handler(Looper.getMainLooper());
        final int[] renderedTab = new int[]{Integer.MIN_VALUE};
        final Runnable[] pendingRender = new Runnable[1];
        final Runnable[] flushTab = new Runnable[1];
        final Runnable scheduleRenderIfNeeded = () -> {
            if (pendingRender[0] != null) renderHandler.removeCallbacks(pendingRender[0]);
            if (activeTab[0] == renderedTab[0] || pendingRender[0] == null) return;
            renderHandler.postDelayed(pendingRender[0], 90);
        };

        // Main Horizontal Container (2 Columns)
        LinearLayout root = new LinearLayout(activity);
        root.setOrientation(LinearLayout.HORIZONTAL);
        root.setGravity(Gravity.CENTER);
        root.setClipChildren(false);
        root.setClipToPadding(false);

        GradientDrawable dialogBg = new GradientDrawable();
        dialogBg.setColor(Design.SURFACE);
        dialogBg.setCornerRadius(24 * density);
        dialogBg.setStroke((int) (1f * density), Design.HAIRLINE);
        root.setBackground(dialogBg);
        root.setClipToOutline(true);

        // --- LEFT COLUMN: Sidebar ---
        LinearLayout leftCol = new LinearLayout(activity);
        leftCol.setOrientation(LinearLayout.VERTICAL);
        int leftWidth = (int) (250 * density);
        LinearLayout.LayoutParams leftLp = new LinearLayout.LayoutParams(leftWidth, ViewGroup.LayoutParams.MATCH_PARENT);
        leftCol.setLayoutParams(leftLp);
        leftCol.setPadding((int) (14 * density), (int) (12 * density), (int) (14 * density), (int) (12 * density));
        leftCol.setClipChildren(false);
        leftCol.setClipToPadding(false);

        // Subtle dark translucent background for left pane
        GradientDrawable leftBg = new GradientDrawable();
        leftBg.setColor(Design.BG1);
        leftCol.setBackground(leftBg);

        final LinearLayout profileCard = new LinearLayout(activity);
        final LinearLayout rightContent = new LinearLayout(activity);

        TextView heading = new TextView(activity);
        heading.setText(copy(activity, "Settings", "Tetapan", "Pengaturan"));
        heading.setTextSize(22);
        heading.setTypeface(outfit, Typeface.BOLD);
        heading.setTextColor(Design.TEXT);
        heading.setPadding((int) (10*density), 0, 0, (int) (10*density));
        leftCol.addView(heading);

        profileCard.setOrientation(LinearLayout.HORIZONTAL);
        profileCard.setGravity(Gravity.CENTER_VERTICAL);
        profileCard.setPadding((int) (10 * density), (int) (6 * density), (int) (10 * density), (int) (6 * density));
        profileCard.setFocusable(true);
        profileCard.setClickable(true);

        FrameLayout profileAvatarView = new FrameLayout(activity);
        ProfileAvatarHelper.bindAvatar(profileAvatarView, ProfileManager.getActiveProfile(activity), activity);
        LinearLayout.LayoutParams pavLp = new LinearLayout.LayoutParams((int) (38 * density), (int) (38 * density));
        pavLp.setMarginEnd((int) (10 * density));
        profileCard.addView(profileAvatarView, pavLp);

        LinearLayout profileTextCol = new LinearLayout(activity);
        profileTextCol.setOrientation(LinearLayout.VERTICAL);

        TextView tvProfileName = new TextView(activity);
        tvProfileName.setText(ProfileManager.getProfileName(activity));
        tvProfileName.setTextSize(14f);
        tvProfileName.setTextColor(Design.TEXT);
        tvProfileName.setTypeface(outfit, Typeface.BOLD);
        tvProfileName.setSingleLine(true);
        profileTextCol.addView(tvProfileName);

        TextView tvProfileSub = new TextView(activity);
        tvProfileSub.setText(AppLanguage.strProfileSubtitle(activity));
        tvProfileSub.setTextSize(11f);
        tvProfileSub.setTextColor(Design.TEXT_MUTED);
        tvProfileSub.setTypeface(outfit, Typeface.NORMAL);
        profileTextCol.addView(tvProfileSub);

        profileCard.addView(profileTextCol, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        LinearLayout.LayoutParams pcLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, (int) (52 * density));
        pcLp.bottomMargin = (int) (8 * density);
        leftCol.addView(profileCard, pcLp);

        // Vertical divider between Left and Right
        View verticalDivider = new View(activity);
        verticalDivider.setBackgroundColor(Design.HAIRLINE);
        LinearLayout.LayoutParams divLp = new LinearLayout.LayoutParams((int) (1 * density), ViewGroup.LayoutParams.MATCH_PARENT);

        // --- RIGHT COLUMN: Content Area ---
        FrameLayout rightCol = new FrameLayout(activity);
        LinearLayout.LayoutParams rightLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f);
        rightCol.setLayoutParams(rightLp);
        rightCol.setPadding((int) (22 * density), (int) (16 * density), (int) (22 * density), (int) (16 * density));
        rightCol.setClipChildren(false);
        rightCol.setClipToPadding(false);

        ScrollView rightScroll = new ScrollView(activity);
        rightScroll.setFillViewport(true);
        rightScroll.setVerticalScrollBarEnabled(false);
        rightScroll.setClipChildren(false);
        rightScroll.setClipToPadding(false);
        rightScroll.setLayoutParams(new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        rightContent.setOrientation(LinearLayout.VERTICAL);
        rightContent.setClipChildren(false);
        rightContent.setClipToPadding(false);
        rightContent.setPadding((int) (8 * density), (int) (8 * density), (int) (8 * density), (int) (24 * density));
        rightScroll.addView(rightContent, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        rightCol.addView(rightScroll);

        // Sidebar Navigation Items
        ScrollView leftScroll = new ScrollView(activity);
        leftScroll.setVerticalScrollBarEnabled(false);
        leftScroll.setClipChildren(false);
        leftScroll.setClipToPadding(false);
        LinearLayout menuList = new LinearLayout(activity);
        menuList.setOrientation(LinearLayout.VERTICAL);
        menuList.setClipChildren(false);
        menuList.setClipToPadding(false);
        leftScroll.addView(menuList);
        leftCol.addView(leftScroll, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        class NavItem {
            final int tabId;
            final String label;
            final int iconRes;
            final int squircleBg;
            View rowView;
            GradientDrawable bgNormal;
            GradientDrawable bgSelected;

            NavItem(int tabId, String label, int iconRes, int squircleBg) {
                this.tabId = tabId;
                this.label = label;
                this.iconRes = iconRes;
                this.squircleBg = squircleBg;
            }
        }

        List<NavItem> navItems = new ArrayList<>();
        navItems.add(new NavItem(TAB_APPEARANCE, copy(activity, "Appearance", "Penampilan", "Tampilan"), R.drawable.ic_appearance, Design.SURFACE_RAISED));
        navItems.add(new NavItem(TAB_FEATURES, copy(activity,"Features","Ciri pilihan","Fitur"), R.drawable.glass_controls, Design.SURFACE_RAISED));
        navItems.add(new NavItem(TAB_APPS, copy(activity, "My apps", "Aplikasi saya", "Aplikasi saya"), R.drawable.glass_library, Design.SURFACE_RAISED));
        navItems.add(new NavItem(TAB_HOME_SCREEN, copy(activity, "Preferences", "Pilihan", "Preferensi"), R.drawable.ic_home_screen, Design.SURFACE_RAISED));
        navItems.add(new NavItem(TAB_PRAYER, copy(activity, "Local services", "Servis tempatan", "Layanan lokal"), R.drawable.ic_screen_weather, Design.SURFACE_RAISED));
        navItems.add(new NavItem(TAB_CHILD_MODE, AppLanguage.strChildMode(activity), R.drawable.ic_shield_child, Design.SURFACE_RAISED));
        navItems.add(new NavItem(TAB_REMOTE, copy(activity, "Remote & Home", "Butang Home", "Tombol Home"), R.drawable.ic_remote, Design.SURFACE_RAISED));
        navItems.add(new NavItem(TAB_GENERAL, copy(activity, "System", "Sistem", "Sistem"), R.drawable.ic_globe, Design.SURFACE_RAISED));
        navItems.add(new NavItem(TAB_TV, copy(activity, "About & updates", "Info & kemas kini", "Info & pembaruan")
                + (AppUpdateManager.isUpdateAvailable(activity) ? "  •" : ""), R.drawable.ic_tv_display, Design.SURFACE_RAISED));

        Runnable[] renderRightPane = new Runnable[1];

        GradientDrawable profileSelectedBg = new GradientDrawable();
        profileSelectedBg.setColor(Design.alpha(Design.ACCENT, 0x1F));
        profileSelectedBg.setCornerRadius(14 * density);
        profileSelectedBg.setStroke((int) (1.5f * density), Design.ACCENT);
        GradientDrawable profileNormalBg = new GradientDrawable();
        profileNormalBg.setColor(Design.SURFACE);
        profileNormalBg.setCornerRadius(14 * density);
        profileNormalBg.setStroke((int) (1f * density), Design.HAIRLINE);

        Runnable updateSidebarSelection = () -> {
            boolean isProfile = (activeTab[0] == TAB_PROFILE);
            profileCard.setBackground(isProfile ? profileSelectedBg : profileNormalBg);

            ProfileAvatarHelper.bindAvatar(profileAvatarView, ProfileManager.getActiveProfile(activity), activity);
            String profileName = ProfileManager.getProfileName(activity);
            if (!profileName.contentEquals(tvProfileName.getText())) tvProfileName.setText(profileName);

            for (NavItem item : navItems) {
                if (item.rowView == null) continue;
                boolean isSelected = (activeTab[0] == item.tabId);
                item.rowView.setBackground(isSelected ? item.bgSelected : item.bgNormal);
            }
        };

        View[] activeSidebarView = new View[]{profileCard};
        sDpadLeftTarget = () -> {
            if (activeSidebarView[0] != null) {
                activeSidebarView[0].requestFocus();
            }
        };

        profileCard.setOnFocusChangeListener((v, hasFocus) -> {
            if (hasFocus) {
                activeSidebarView[0] = profileCard;
                activeTab[0] = TAB_PROFILE;
                updateSidebarSelection.run();
                scheduleRenderIfNeeded.run();
            }
            if (animateFocus) {
                v.animate()
                        .scaleX(hasFocus ? 1.02f : 1.0f)
                        .scaleY(hasFocus ? 1.02f : 1.0f)
                        .setInterpolator(hasFocus ? new OvershootInterpolator(1.4f) : new DecelerateInterpolator())
                        .setDuration(hasFocus ? 160 : 100)
                        .start();
            }
        });

        profileCard.setOnKeyListener((v, keyCode, event) -> {
            if (event.getAction() == KeyEvent.ACTION_DOWN) {
                if (keyCode == KeyEvent.KEYCODE_DPAD_UP) {
                    return true;
                } else if (keyCode == KeyEvent.KEYCODE_DPAD_DOWN) {
                    if (!navItems.isEmpty() && navItems.get(0).rowView != null) {
                        navItems.get(0).rowView.requestFocus();
                        return true;
                    }
                } else if (keyCode == KeyEvent.KEYCODE_DPAD_RIGHT) {
                    if (flushTab[0] != null) flushTab[0].run();
                    return focusRightPane(rightContent);
                }
            }
            return false;
        });

        profileCard.setOnClickListener(v -> {
            SoundEffects.playSelect();
            activeSidebarView[0] = profileCard;
            activeTab[0] = TAB_PROFILE;
            updateSidebarSelection.run();
            flushTab[0].run();
            focusRightPane(rightContent);
        });

        for (int i = 0; i < navItems.size(); i++) {
            NavItem item = navItems.get(i);
            final int itemIndex = i;
            LinearLayout row = new LinearLayout(activity);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding((int) (10 * density), (int) (4 * density), (int) (10 * density), (int) (4 * density));
            row.setFocusable(true);
            row.setClickable(true);

            // Squircle Icon
            FrameLayout iconSquircle = new FrameLayout(activity);
            GradientDrawable sqBg = new GradientDrawable();
            sqBg.setColor(item.squircleBg);
            sqBg.setCornerRadius(8 * density);
            iconSquircle.setBackground(sqBg);

            ImageView iv = new ImageView(activity);
            iv.setImageResource(item.iconRes);
            iv.setColorFilter(Design.TEXT);
            FrameLayout.LayoutParams ivLp = new FrameLayout.LayoutParams((int) (15 * density), (int) (15 * density), Gravity.CENTER);
            iconSquircle.addView(iv, ivLp);

            LinearLayout.LayoutParams sqLp = new LinearLayout.LayoutParams((int) (26 * density), (int) (26 * density));
            sqLp.setMarginEnd((int) (10 * density));
            row.addView(iconSquircle, sqLp);

            item.bgNormal = new GradientDrawable();
            item.bgNormal.setColor(Color.TRANSPARENT);
            item.bgNormal.setCornerRadius(12 * density);
            item.bgSelected = new GradientDrawable();
            item.bgSelected.setColor(Design.alpha(Design.ACCENT, 0x1F));
            item.bgSelected.setCornerRadius(12 * density);
            item.bgSelected.setStroke((int) (1.5f * density), Design.ACCENT);
            row.setBackground(item.bgNormal);

            // Label
            TextView lbl = new TextView(activity);
            lbl.setText(item.label);
            lbl.setTextSize(15f);
            lbl.setTextColor(Design.TEXT);
            lbl.setTypeface(outfit, Typeface.NORMAL);
            row.addView(lbl);

            row.setOnFocusChangeListener((v, hasFocus) -> {
                if (hasFocus) {
                    activeSidebarView[0] = row;
                    activeTab[0] = item.tabId;
                    updateSidebarSelection.run();
                    scheduleRenderIfNeeded.run();
                }
                if (animateFocus) {
                    v.animate().scaleX(hasFocus ? 1.015f : 1.0f).scaleY(hasFocus ? 1.015f : 1.0f).setDuration(120).start();
                }
            });

            row.setOnKeyListener((v, keyCode, event) -> {
                if (event.getAction() == KeyEvent.ACTION_DOWN) {
                    if (keyCode == KeyEvent.KEYCODE_DPAD_UP && itemIndex == 0) {
                        profileCard.requestFocus();
                        return true;
                    } else if (keyCode == KeyEvent.KEYCODE_DPAD_RIGHT) {
                        if (flushTab[0] != null) flushTab[0].run();
                        return focusRightPane(rightContent);
                    }
                }
                return false;
            });

            row.setOnClickListener(v -> {
                SoundEffects.playSelect();
                activeSidebarView[0] = row;
                activeTab[0] = item.tabId;
                if(item.tabId==TAB_FEATURES){activity.showFeatures(()->renderRightPane[0].run());return;}
                updateSidebarSelection.run();
                flushTab[0].run();
                focusRightPane(rightContent);
            });

            LinearLayout.LayoutParams rLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, (int) (36 * density));
            rLp.bottomMargin = (int) (2 * density);
            menuList.addView(row, rLp);
            item.rowView = row;
        }

        // --- RENDER RIGHT CONTENT PANE ---
        renderRightPane[0] = () -> {
            if (pendingRender[0] != null) renderHandler.removeCallbacks(pendingRender[0]);
            int tab = activeTab[0];
            int restore = rightContent.indexOfChild(rightContent.getFocusedChild());
            rightContent.removeAllViews();
            if (tab != TAB_PROFILE) {
                for (NavItem item : navItems) {
                    if (item.tabId == tab) addHeader(rightContent, outfit, item.label);
                }
            }
            String look = Tenang.look(activity);
            boolean sorot = Tenang.LOOK_SOROT.equals(look);
            Runnable refresh = () -> renderRightPane[0].run();

            if (tab == TAB_PROFILE) {
                // === TAB 0: PROFILES & MULTI-USER MANAGEMENT ===
                TextView tvTitle = new TextView(activity);
                tvTitle.setText(AppLanguage.strProfileTitle(activity));
                tvTitle.setTextSize(24);
                tvTitle.setTextColor(Design.TEXT);
                tvTitle.setTypeface(outfit, Typeface.BOLD);
                rightContent.addView(tvTitle);

                ProfileManager.UserProfile activeP = ProfileManager.getActiveProfile(activity);

                // Section 1: Active Profile Avatars
                TextView tvAvatars = new TextView(activity);
                tvAvatars.setText(AppLanguage.strActiveProfileAvatarHeader(activity, activeP.name));
                tvAvatars.setTextSize(11.5f);
                tvAvatars.setTextColor(Design.TEXT_MUTED);
                tvAvatars.setTypeface(outfit, Typeface.BOLD);
                tvAvatars.setPadding(0, (int) (14 * density), 0, (int) (8 * density));
                rightContent.addView(tvAvatars);

                // Modern 3 Avatar Options Card
                LinearLayout avatarSettingsCard = buildCardRow(
                        activity,
                        density,
                        outfit,
                        AppLanguage.strAvatarCustomizeTitle(activity),
                        AppLanguage.strAvatarCustomizeSub(activity),
                        () -> {
                            SoundEffects.playSelect();
                            ProfileSettingsDialog.show(activity, activeP, () -> {
                                updateSidebarSelection.run();
                                if (renderRightPane[0] != null) renderRightPane[0].run();
                                activity.updateTopBarUserIcon();
                            });
                        }
                );
                rightContent.addView(avatarSettingsCard);

                // Edit Active Profile Name Card
                LinearLayout editNameCard = new LinearLayout(activity);
                editNameCard.setOrientation(LinearLayout.HORIZONTAL);
                editNameCard.setGravity(Gravity.CENTER_VERTICAL);
                editNameCard.setPadding((int) (14 * density), (int) (10 * density), (int) (16 * density), (int) (10 * density));
                editNameCard.setFocusable(true);
                editNameCard.setClickable(true);

                GradientDrawable enBg = new GradientDrawable();
                enBg.setColor(Design.SURFACE);
                enBg.setCornerRadius(12 * density);
                editNameCard.setBackground(enBg);

                // Pencil icon squircle
                FrameLayout pencilSquircle = new FrameLayout(activity);
                GradientDrawable psq = new GradientDrawable();
                psq.setColor(Design.SURFACE);
                psq.setCornerRadius(8 * density);
                pencilSquircle.setBackground(psq);

                ImageView ivPencil = new ImageView(activity);
                ivPencil.setImageResource(R.drawable.ic_pencil);
                FrameLayout.LayoutParams ivpLp = new FrameLayout.LayoutParams((int) (18 * density), (int) (18 * density), Gravity.CENTER);
                pencilSquircle.addView(ivPencil, ivpLp);

                LinearLayout.LayoutParams psqLp = new LinearLayout.LayoutParams((int) (32 * density), (int) (32 * density));
                psqLp.setMarginEnd((int) (12 * density));
                editNameCard.addView(pencilSquircle, psqLp);

                TextView tvEditLabel = new TextView(activity);
                tvEditLabel.setText(AppLanguage.strEditName(activity));
                tvEditLabel.setTextSize(14f);
                tvEditLabel.setTextColor(Design.TEXT);
                tvEditLabel.setTypeface(outfit, Typeface.BOLD);
                editNameCard.addView(tvEditLabel, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

                TextView tvCurName = new TextView(activity);
                tvCurName.setText(activeP.name);
                tvCurName.setTextSize(13.5f);
                tvCurName.setTextColor(Design.TEXT_MUTED);
                tvCurName.setTypeface(outfit, Typeface.NORMAL);
                editNameCard.addView(tvCurName);

                editNameCard.setOnFocusChangeListener((v, hasFocus) -> {
                    GradientDrawable g = new GradientDrawable();
                    g.setColor(hasFocus ? Design.SURFACE_FOCUS : Design.SURFACE_RAISED);
                    g.setCornerRadius(12 * density);
                    if (hasFocus) g.setStroke((int) (2f * density), Design.ACCENT);
                    v.setBackground(g);
                    if (animateFocus) {
                        v.animate().scaleX(hasFocus ? 1.015f : 1.0f).scaleY(hasFocus ? 1.015f : 1.0f).setDuration(120).start();
                    }
                });

                editNameCard.setOnKeyListener((v, keyCode, event) -> {
                    if (event.getAction() == KeyEvent.ACTION_DOWN && keyCode == KeyEvent.KEYCODE_DPAD_LEFT) {
                        if (sDpadLeftTarget != null) {
                            sDpadLeftTarget.run();
                            return true;
                        }
                    }
                    return false;
                });

                editNameCard.setOnClickListener(v -> {
                    SoundEffects.playSelect();
                    ProfileManager.authorize(activity,()->showEditNameDialog(activity, density, outfit, newName -> {
                        ProfileManager.setProfileName(activity, newName);
                        tvCurName.setText(newName);
                        tvProfileName.setText(newName);
                        if (renderRightPane[0] != null) renderRightPane[0].run();
                    }));
                });

                LinearLayout.LayoutParams encLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                encLp.bottomMargin = (int) (14 * density);
                rightContent.addView(editNameCard, encLp);

                // Section 2: Manage All Users (Add & Delete User)
                List<ProfileManager.UserProfile> allProfiles = ProfileManager.getAllProfiles(activity);
                TextView tvUserList = new TextView(activity);
                tvUserList.setText(AppLanguage.strUserListHeader(activity, allProfiles.size()));
                tvUserList.setTextSize(11.5f);
                tvUserList.setTextColor(Design.TEXT_MUTED);
                tvUserList.setTypeface(outfit, Typeface.BOLD);
                tvUserList.setPadding(0, 0, 0, (int) (8 * density));
                rightContent.addView(tvUserList);

                for (ProfileManager.UserProfile p : allProfiles) {
                    boolean isCur = p.id.equals(activeP.id);

                    LinearLayout pRow = new LinearLayout(activity);
                    pRow.setOrientation(LinearLayout.HORIZONTAL);
                    pRow.setGravity(Gravity.CENTER_VERTICAL);
                    pRow.setPadding((int) (14 * density), (int) (8 * density), (int) (14 * density), (int) (8 * density));
                    pRow.setFocusable(true);
                    pRow.setClickable(true);

                    GradientDrawable pBg = new GradientDrawable();
                    pBg.setColor(isCur ? Design.SURFACE_RAISED : Design.SURFACE);
                    pBg.setCornerRadius(12 * density);
                    if (isCur) pBg.setStroke((int) (1.5f * density), Design.alpha(Design.ACCENT, 0x55));
                    pRow.setBackground(pBg);

                    FrameLayout ivP = new FrameLayout(activity);
                    ProfileAvatarHelper.bindAvatar(ivP, p, activity);
                    LinearLayout.LayoutParams ivpLp2 = new LinearLayout.LayoutParams((int) (32 * density), (int) (32 * density));
                    ivpLp2.setMarginEnd((int) (10 * density));
                    pRow.addView(ivP, ivpLp2);

                    TextView tvPName = new TextView(activity);
                    String childSuffix = p.isChild ? " (" + AppLanguage.strProfileRoleChild(activity) + ")" : "";
                    tvPName.setText(p.name + childSuffix);
                    tvPName.setTextSize(13.5f);
                    tvPName.setTextColor(Design.TEXT);
                    tvPName.setTypeface(outfit, isCur ? Typeface.BOLD : Typeface.NORMAL);
                    pRow.addView(tvPName, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

                    if (isCur) {
                        TextView tvTag = new TextView(activity);
                        tvTag.setText(AppLanguage.strActiveStatus(activity));
                        tvTag.setTextSize(11f);
                        tvTag.setTextColor(Design.ACCENT);
                        tvTag.setTypeface(outfit, Typeface.BOLD);
                        pRow.addView(tvTag);
                    } else if (allProfiles.size() > 1) {
                        TextView tvDel = new TextView(activity);
                        tvDel.setText(AppLanguage.strDeleteUser(activity));
                        tvDel.setTextSize(11.5f);
                        tvDel.setTextColor(Design.CORAL);
                        tvDel.setTypeface(outfit, Typeface.NORMAL);
                        pRow.addView(tvDel);
                    }

                    pRow.setOnFocusChangeListener((v, hasFocus) -> {
                        GradientDrawable g = new GradientDrawable();
                        g.setColor(hasFocus ? Design.SURFACE_FOCUS : (isCur ? Design.SURFACE_RAISED : Design.SURFACE));
                        g.setCornerRadius(12 * density);
                        if (hasFocus) g.setStroke((int) (2f * density), Design.ACCENT);
                        else if (isCur) g.setStroke((int) (1.5f * density), Design.alpha(Design.ACCENT, 0x55));
                        v.setBackground(g);
                        if (animateFocus) {
                            v.animate().scaleX(hasFocus ? 1.015f : 1.0f).scaleY(hasFocus ? 1.015f : 1.0f).setDuration(120).start();
                        }
                    });

                    pRow.setOnKeyListener((v, keyCode, event) -> {
                        if (event.getAction() == KeyEvent.ACTION_DOWN && keyCode == KeyEvent.KEYCODE_DPAD_LEFT) {
                            if (sDpadLeftTarget != null) {
                                sDpadLeftTarget.run();
                                return true;
                            }
                        }
                        return false;
                    });

                    pRow.setOnClickListener(v -> {
                        SoundEffects.playSelect();
                        if (isCur) {
                            ProfileSettingsDialog.show(activity, p, () -> {
                                updateSidebarSelection.run();
                                if (renderRightPane[0] != null) renderRightPane[0].run();
                                activity.updateTopBarUserIcon();
                            });
                        } else {
                            // Show options: Switch, Manage/Avatar, or Delete
                            AlertDialog.Builder ob = new AlertDialog.Builder(activity, R.style.Theme_TvHome_GlassDialog);
                            ob.setTitle("Pengguna: " + p.name);
                            String[] opts = allProfiles.size() > 1 
                                    ? new String[]{copy(activity,"Switch to this profile","✨ Tukar ke Profil Ini","Beralih ke profil ini"), copy(activity,"Edit profile and avatar","⚙️ Urus Profil & Avatar","Ubah profil dan avatar"), copy(activity,"Delete profile","🗑️ Padam Pengguna","Hapus profil")}
                                    : new String[]{copy(activity,"Switch to this profile","✨ Tukar ke Profil Ini","Beralih ke profil ini"), copy(activity,"Edit profile and avatar","⚙️ Urus Profil & Avatar","Ubah profil dan avatar")};
                            ob.setItems(opts, (d, which) -> {
                                if (which == 0) {
                                    ProfileManager.switchTo(activity,p,()->{
                                        updateSidebarSelection.run();
                                        refresh.run();
                                    });
                                } else if (which == 1) {
                                    ProfileSettingsDialog.show(activity, p, () -> {
                                        updateSidebarSelection.run();
                                        if (renderRightPane[0] != null) renderRightPane[0].run();
                                        activity.updateTopBarUserIcon();
                                    });
                                } else if (which == 2) {
                                    ProfileManager.authorize(activity,()->new android.app.AlertDialog.Builder(activity)
                                            .setTitle(opts[2]).setMessage(p.name)
                                            .setNegativeButton(android.R.string.cancel,null)
                                            .setPositiveButton(android.R.string.ok,(confirm,index)->{
                                        if(ProfileManager.deleteProfile(activity,p.id)){
                                            activity.reloadTiles();
                                            updateSidebarSelection.run();
                                            refresh.run();
                                        }
                                    }).show());
                                }
                            });
                            ob.show();
                        }
                    });

                    LinearLayout.LayoutParams prLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                    prLp.bottomMargin = (int) (6 * density);
                    rightContent.addView(pRow, prLp);
                }

                // Add User Button
                LinearLayout addUserBtn = buildCardRow(activity, density, outfit, AppLanguage.strAddNewUser(activity), AppLanguage.strAddNewUserDesc(activity), () -> {
                    SoundEffects.playSelect();
                    UserSwitchDialog.showAddProfileDialog(activity, density, outfit, () -> {
                        updateSidebarSelection.run();
                        if (renderRightPane[0] != null) renderRightPane[0].run();
                    });
                });
                rightContent.addView(addUserBtn);

            } else if (tab == TAB_APPEARANCE) {
                String palette = Tenang.paletteOf(activity, look);
                rightContent.addView(buildCardRowWithBadge(activity, density, outfit,
                        copy(activity, "Layout", "Susun atur", "Tata letak"),
                        copy(activity, "Changes apply when you close settings", "Tutup tetapan untuk melihat perubahan", "Tutup pengaturan untuk melihat perubahan"),
                        Tenang.label(activity, look), () -> previewChoice(activity,look,true,value -> {
                            Tenang.setLook(activity, value);
                            refresh.run();
                        })));
                LinearLayout colours = buildCardRow(activity, density, outfit,
                        copy(activity, "Palette", "Warna", "Warna") + "  ·  " + Tenang.label(activity, palette),
                        DeckStyle.signature(look) ? copy(activity,"Preview colours","Pratonton warna","Pratinjau warna") : Tenang.describe(activity, palette), () -> previewChoice(activity,look,false,value -> {
                            Tenang.setPalette(activity, look, value);
                            refresh.run();
                        }));
                colours.addView(Swatches.row(activity, look, palette, density));
                rightContent.addView(colours);
                if (DeckStyle.signature(look)) {
                    String language=AppLanguage.getLanguage(activity);
                    rightContent.addView(buildCardRow(activity,density,outfit,ControlPanel.arrangementTitle(language),
                            copy(activity,"Grid, dock or two columns","Grid, dok atau dua lajur","Kisi, dok atau dua kolom"),
                            ()->ControlPanel.arrange(activity,language,look,palette,()->{
                                Tenang.saveForProfile(activity);
                                refresh.run();
                            })));
                }
                if (PanelOptions.morning(look, palette)) {
                    rightContent.addView(buildSwitchRow(activity, density, outfit,
                            copy(activity, "Skip light mornings", "Langkau tema cerah", "Lewati tema terang"),
                            "Senja  /  Malam",
                            activity.getSharedPreferences("theme_prefs", Context.MODE_PRIVATE).getBoolean("never_light", false),
                            checked -> activity.getSharedPreferences("theme_prefs", Context.MODE_PRIVATE).edit()
                                    .putBoolean("never_light", checked).apply()));
                }
                if (PanelOptions.grid(look)) rightContent.addView(buildSwitchRow(activity, density, outfit,
                        copy(activity, "Focus layout", "Susun atur Fokus", "Tata letak Fokus"),
                        copy(activity, "Compact clock and cards", "Jam dan kad ringkas", "Jam dan kartu ringkas"),
                        FocusLayout.enabled(activity), checked -> FocusLayout.set(activity, checked)));
                String background = PanelOptions.background(Backdrop.get(activity), activity.isAnimationsEnabled());
                if (Tenang.LOOK_TENANG.equals(look)) {
                    rightContent.addView(buildCardRowWithBadge(activity, density, outfit,
                            copy(activity, "Background", "Latar", "Latar"),
                            Backdrop.describe(activity, background), Backdrop.label(activity, background),
                            () -> choose(activity, PanelOptions.backgrounds(activity.isAnimationsEnabled()), background, next -> {
                                if (Backdrop.PHOTOS.equals(next) && Backdrop.photos(activity).isEmpty()) {
                                    dismissCurrent();
                                    activity.showWallpaperDialog();
                                } else {
                                    activity.applyBackdropNow(next);
                                    refresh.run();
                                }
                            })));
                    if (Backdrop.PHOTOS.equals(background)) {
                        rightContent.addView(buildCardRow(activity, density, outfit, AppLanguage.strManagePhotosTitle(activity),
                                AppLanguage.strManagePhotosSub(activity), activity::showCustomWallpaperManagerDialog));
                        if (Backdrop.photos(activity).size() > 1) {
                            rightContent.addView(buildCardRow(activity, density, outfit,
                                    copy(activity, "Slideshow interval", "Selang foto", "Interval foto"), null, activity::showWallpaperIntervalDialog));
                        }
                    }
                } else if (sorot) {
                    rightContent.addView(buildInfoCard(activity, density, outfit, "Sorot",
                            copy(activity, "Background follows the selected app", "Latar mengikut aplikasi dipilih", "Latar mengikuti aplikasi terpilih")));
                }
                rightContent.addView(buildSwitchRow(activity, density, outfit,
                        copy(activity, "Reduce motion", "Kurangkan gerakan", "Kurangi gerakan"),
                        copy(activity, "Calmer transitions and a still backdrop", "Peralihan lembut dan latar pegun", "Transisi lembut dan latar diam"),
                        !activity.isAnimationsEnabled(), checked -> {
                            DevicePerformance.setOptimizationOverride(activity, checked);
                            activity.setAnimationsEnabled(!checked);
                            refresh.run();
                        }));
                rightContent.addView(buildCardRow(activity, density, outfit,
                        copy(activity, "Run setup again", "Ulang persediaan", "Ulang pengaturan"),
                        null, () -> { dismissCurrent(); activity.showWelcome(); }));
            } else if (tab == TAB_FEATURES) {
                rightContent.addView(buildCardRow(activity,density,outfit,
                        copy(activity,"Features","Ciri pilihan","Fitur"),
                        copy(activity,"Home shortcuts, folders, icons and startup app","Pintasan utama, folder, ikon dan aplikasi mula","Pintasan beranda, folder, ikon dan aplikasi awal"),
                        ()->activity.showFeatures(refresh)));
                rightContent.addView(buildInfoCard(activity,density,outfit,
                        copy(activity,"Shared across profiles","Dikongsi antara profil","Dibagikan antarprofil"),
                        copy(activity,"These choices apply to every layout on this TV.","Pilihan ini untuk semua susun atur TV.","Pilihan ini berlaku untuk semua tata letak TV.")));
            } else if (tab == TAB_APPS) {
                if(activity.hasFolders())rightContent.addView(buildCardRow(activity,density,outfit,
                        copy(activity,"Folders","Folder","Folder"),null,activity::openFolders));
                rightContent.addView(buildCardRow(activity, density, outfit,
                        copy(activity,"Manage apps","Urus aplikasi","Kelola aplikasi"),
                        copy(activity,"Hold OK on any app to pin, move or hide it","Tahan OK untuk semat, pindah atau sembunyi","Tahan OK untuk pin, pindah atau sembunyikan"),
                        ()->activity.manageApps(false)));
                rightContent.addView(buildCardRow(activity,density,outfit,
                        copy(activity,"Restore hidden apps","Pulihkan aplikasi","Pulihkan aplikasi"),
                        copy(activity,"Child mode restrictions stay in effect","Sekatan mod kanak-kanak kekal","Pembatasan mode anak tetap berlaku"),
                        ()->activity.manageApps(true)));
                rightContent.addView(buildInfoCard(activity,density,outfit,
                        copy(activity,"Favourites","Kegemaran","Favorit"),
                        copy(activity,"Up to four stars. Other spaces fill automatically.","Sehingga empat bintang. Ruang lain diisi automatik.","Hingga empat bintang. Ruang lain terisi otomatis.")));
            } else if (tab == TAB_HOME_SCREEN) {
                if (PanelOptions.grid(look)) {
                    rightContent.addView(buildCardRowWithBadge(activity, density, outfit,
                            copy(activity, "Apps per row", "Aplikasi sebaris", "Aplikasi per baris"), null,
                            String.valueOf(activity.getDockColumns()), () -> activity.showDockColumnsDialog(refresh)));
                }
                rightContent.addView(buildSwitchRow(activity, density, outfit,
                        copy(activity, "Navigation sounds", "Bunyi navigasi", "Suara navigasi"),
                        copy(activity,"Uses TV sound effects","Guna bunyi sistem TV","Gunakan suara sistem TV"),
                        SoundEffects.enabled(),value->SoundEffects.setEnabled(activity,value)));
                rightContent.addView(buildCardRow(activity, density, outfit,
                        copy(activity, "Preview screensaver", "Pratonton jam skrin", "Pratinjau jam layar"), null, () -> {
                            dismissCurrent();
                            activity.showNightstandScreensaver();
                        }));
                rightContent.addView(buildCardRowWithBadge(activity, density, outfit, AppLanguage.strLanguage(activity), null,
                        AppLanguage.getLanguageDisplayName(activity), () -> {
                            dismissCurrent();
                            activity.showLanguageDialog();
                        }));
            } else if (tab == TAB_PRAYER) {
                rightContent.addView(buildSwitchRow(activity,density,outfit,
                        copy(activity,"Online services","Servis dalam talian","Layanan daring"),
                        copy(activity,"Weather, prayer times, readings, downloads and updates. Uses your region.",
                            "Cuaca, solat, bacaan, muat turun dan kemas kini mengikut lokasi.",
                            "Cuaca, salat, bacaan, unduhan dan pembaruan memakai lokasi."),
                        GlassApplication.online(),enabled->{activity.setOnline(enabled); refresh.run();}));
                rightContent.addView(buildSwitchRow(activity, density, outfit,
                        copy(activity, "Weather and air quality", "Cuaca dan kualiti udara", "Cuaca dan kualitas udara"),
                        copy(activity, "Show both on Home", "Papar kedua-duanya di skrin utama", "Tampilkan keduanya di beranda"),
                        activity.isWeatherWidgetEnabled(), activity::setWeatherWidgetEnabled));
                rightContent.addView(buildSwitchRow(activity, density, outfit,
                        copy(activity, "Weather alerts", "Amaran cuaca", "Peringatan cuaca"),
                        copy(activity, "Independent of the weather display", "Berasingan daripada paparan cuaca", "Terpisah dari tampilan cuaca"),
                        activity.isWeatherWarningEnabled(), activity::setWeatherWarningEnabled));

                rightContent.addView(buildCardRow(activity, density, outfit,
                        copy(activity, "Location and prayer zone", "Lokasi dan zon solat", "Lokasi dan zona salat"),
                        PrayerTimes.getShortZoneName(activity), () -> {
                            dismissCurrent();
                            activity.startActivity(new Intent(activity, LocationActivity.class));
                        }));
                boolean shelf = activity.isIslamicShelfEnabled();
                rightContent.addView(buildSwitchRow(activity, density, outfit,
                        copy(activity, "Prayer times on Home", "Waktu solat di skrin utama", "Waktu salat di beranda"),
                        copy(activity, "Also controls the daily reading area", "Termasuk ruang bacaan harian", "Termasuk area bacaan harian"),
                        shelf, checked -> {
                            activity.setIslamicShelfEnabled(checked);
                            refresh.run();
                        }));
                if (shelf) {
                    boolean shown = WeeklyAyah.shown(activity);
                    rightContent.addView(buildSwitchRow(activity, density, outfit,
                            copy(activity, "Daily reading", "Bacaan harian", "Bacaan harian"), null, shown, checked -> {
                                WeeklyAyah.setShown(activity, checked);
                                activity.updateIslamicShelf();
                                refresh.run();
                            }));
                    if (shown) rightContent.addView(buildCardRowWithBadge(activity, density, outfit,
                            copy(activity, "Reading source", "Sumber bacaan", "Sumber bacaan"), null,
                            MinbarManager.getDisplayMode(activity) == MinbarManager.MODE_MINBAR ? "Minbar" : "Al-Quran",
                            () -> activity.showDisplayModeChoiceDialog(refresh)));
                }
                rightContent.addView(buildCardRow(activity, density, outfit, AppLanguage.strAzanSettings(activity),
                        copy(activity, "Audio and prayer reminders", "Audio dan peringatan solat", "Audio dan pengingat salat"),
                        activity::showAzanSettingsDialog));
            } else if (tab == TAB_REMOTE) {
                Intent homeIntent = new Intent(Intent.ACTION_MAIN);
                homeIntent.addCategory(Intent.CATEGORY_HOME);
                ResolveInfo resolveInfo = activity.getPackageManager().resolveActivity(homeIntent, PackageManager.MATCH_DEFAULT_ONLY);
                boolean isDefault = resolveInfo != null && activity.getPackageName().equals(resolveInfo.activityInfo.packageName);
                String activePkg = resolveInfo != null ? resolveInfo.activityInfo.packageName : "Tiada";

                String homeSub = isDefault ? copy(activity, "Glass TV is active", "Glass TV aktif", "Glass TV aktif")
                        : copy(activity, "Current Home", "Pelancar semasa", "Peluncur saat ini") + "  ·  " + activePkg;
                rightContent.addView(buildCardRow(activity, density, outfit,
                        copy(activity, "Default launcher", "Pelancar utama", "Peluncur utama"), homeSub,
                        () -> showDefaultLauncherDialog(activity, density, outfit, isDefault, activePkg)));

                rightContent.addView(buildCardRow(activity, density, outfit,
                        copy(activity, "Accessibility settings", "Tetapan kebolehcapaian", "Pengaturan aksesibilitas"),
                        copy(activity, "Optional Home button service", "Perkhidmatan butang Home pilihan", "Layanan tombol Home opsional"),
                        () -> {
                            SoundEffects.playSelect();
                            try {
                                Intent intent = new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS);
                                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                                activity.startActivity(intent);
                            } catch (Exception e) {
                                Toast.makeText(activity, "Buka Tetapan TV > System > Accessibility", Toast.LENGTH_SHORT).show();
                            }
                        }));

                rightContent.addView(buildCardRow(activity,density,outfit,
                        copy(activity,"Screensaver","Penjimat skrin","Pelindung layar"),
                        copy(activity,"Choose in TV settings","Pilih dalam tetapan TV","Pilih di pengaturan TV"),
                        ()->activity.deviceOption(Settings.ACTION_DREAM_SETTINGS)));
                rightContent.addView(buildCardRow(activity,density,outfit,
                        copy(activity,"Notification access","Akses pemberitahuan","Akses notifikasi"),
                        copy(activity,"Optional for Now Playing. Allows reading notifications.","Pilihan untuk media. Boleh membaca pemberitahuan.","Opsional untuk media. Dapat membaca notifikasi."),
                        ()->activity.deviceOption(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)));
            } else if (tab == TAB_CHILD_MODE) {

                boolean isChildOn = ChildModeManager.isChildModeEnabled(activity);
                Set<String> lockedSet = ChildModeManager.getLockedApps(activity);
                Set<String> hiddenSet = ChildModeManager.getHiddenApps(activity);

                rightContent.addView(buildSwitchRow(activity, density, outfit,
                        copy(activity, "Child mode", "Mod kanak-kanak", "Mode anak"),
                        copy(activity, "Limits launches inside Glass TV only", "Had dalam Glass TV sahaja", "Batas hanya berlaku di Glass TV"),
                        isChildOn, isChecked -> {
                            if (!ChildModeManager.enrolled(activity)) {
                                if (renderRightPane[0] != null) renderRightPane[0].run();
                                showChangePinDialog(activity, density, outfit);
                                return;
                            }
                            ChildModeManager.promptPin(activity, null, null, new ChildModeManager.PinCallback() {
                                @Override
                                public void onSuccess() {
                                    ChildModeManager.setChildModeEnabled(activity, isChecked);
                                    activity.reloadTiles();
                                    Toast.makeText(activity, isChecked ? "✅ Mode Kanak-kanak diaktifkan!" : "Mode Kanak-kanak dimatikan", Toast.LENGTH_SHORT).show();
                                    if (renderRightPane[0] != null) renderRightPane[0].run();
                                }

                                @Override
                                public void onCancelled() {
                                    if (renderRightPane[0] != null) renderRightPane[0].run();
                                }
                            });
                        }));

                rightContent.addView(buildCardRow(activity, density, outfit,
                        copy(activity, "Locked apps", "Aplikasi dikunci", "Aplikasi terkunci") + "  ·  " + lockedSet.size(),
                        copy(activity, "Ask for a PIN in child mode", "Minta PIN dalam mod kanak-kanak", "Minta PIN dalam mode anak"),
                        () -> showAppLockPicker(activity, density, outfit, false, refresh)));

                rightContent.addView(buildCardRow(activity, density, outfit,
                        copy(activity, "Hidden apps", "Aplikasi tersembunyi", "Aplikasi tersembunyi") + "  ·  " + hiddenSet.size(),
                        copy(activity, "Hide from Home in child mode", "Sembunyi semasa mod kanak-kanak", "Sembunyikan dalam mode anak"),
                        () -> showAppLockPicker(activity, density, outfit, true, refresh)));

                rightContent.addView(buildCardRow(activity, density, outfit,
                        copy(activity, "Set or change PIN", "Tetapkan atau tukar PIN", "Atur atau ubah PIN"), null,
                        () -> showChangePinDialog(activity, density, outfit)));

            } else if (tab == TAB_GENERAL) {
                // === TAB 7: GENERAL ===
                rightContent.addView(buildCardRow(activity, density, outfit,
                        copy(activity, "Clear TV cache", "Kosongkan cache TV", "Bersihkan cache TV"),
                        copy(activity, "Review before clearing temporary files", "Semak sebelum memadam fail sementara", "Tinjau sebelum menghapus berkas sementara"),
                        activity::showCleanTvCacheDialog));

                rightContent.addView(buildCardRow(activity, density, outfit,
                        copy(activity, "Restart TV", "Mulakan semula TV", "Mulai ulang TV"),
                        copy(activity, "Requires device support", "Bergantung pada peranti", "Bergantung pada perangkat"),
                        activity::showRestartDialog));

                rightContent.addView(buildCardRow(activity, density, outfit,
                        copy(activity, "Sleep TV", "Mod tidur TV", "Mode tidur TV"), null,
                        activity::showTurnOffDialog));

                long freeBytes = CacheCleaner.getFreeStorageBytes();
                long totalBytes = CacheCleaner.getTotalStorageBytes();
                String freeStr = android.text.format.Formatter.formatFileSize(activity, freeBytes);
                String totalStr = android.text.format.Formatter.formatFileSize(activity, totalBytes);

                rightContent.addView(buildInfoCard(activity, density, outfit,
                        copy(activity, "Free storage", "Storan kosong", "Penyimpanan kosong"), freeStr + " / " + totalStr));

            } else if (tab == TAB_TV) {

                rightContent.addView(buildCardRowWithBadge(activity, density, outfit,
                        copy(activity, "Glass TV updates & support", "Kemas kini Glass TV & sokongan", "Pembaruan Glass TV & dukungan"),
                        AppUpdateManager.isUpdateAvailable(activity) ? "v" + AppUpdateManager.getNewVersionName(activity) : null,
                        "v" + activity.getAppVersionName(), activity::showAutoUpdateDialog));
                Display display = activity.getWindowManager().getDefaultDisplay();
                Display.Mode mode = (display != null) ? display.getMode() : null;
                int physW = (mode != null) ? mode.getPhysicalWidth() : dm.widthPixels;
                int physH = (mode != null) ? mode.getPhysicalHeight() : dm.heightPixels;
                float fps = (mode != null) ? mode.getRefreshRate() : 60f;

                String resTitle;
                if (physW >= 3840 || physH >= 2160) {
                    resTitle = "4K Ultra HD (" + physW + " × " + physH + " @" + Math.round(fps) + "Hz)";
                } else if (physW >= 2560) {
                    resTitle = "2K QHD (" + physW + " × " + physH + " @" + Math.round(fps) + "Hz)";
                } else if (physW >= 1920 || dm.widthPixels >= 1920) {
                    resTitle = "Full HD (" + physW + " × " + physH + " @" + Math.round(fps) + "Hz)";
                } else {
                    resTitle = physW + " × " + physH + " @" + Math.round(fps) + "Hz";
                }

                rightContent.addView(buildInfoCard(activity, density, outfit,
                        copy(activity, "TV model", "Model TV", "Model TV"), Build.MODEL + " (" + Build.MANUFACTURER + ")"));

                rightContent.addView(buildInfoCard(activity, density, outfit,
                        copy(activity, "Android version", "Versi Android", "Versi Android"), "Android " + Build.VERSION.RELEASE + " (SDK " + Build.VERSION.SDK_INT + ")"));

                rightContent.addView(buildInfoCard(activity, density, outfit,
                        copy(activity, "Display", "Paparan", "Layar"), resTitle));

                rightContent.addView(buildInfoCard(activity, density, outfit,
                        copy(activity, "Interface resolution", "Resolusi antara muka", "Resolusi antarmuka"), dm.widthPixels + " × " + dm.heightPixels + " (" + Math.round(density * 160) + " dpi)"));

                rightContent.addView(buildCardRow(activity, density, outfit,
                        copy(activity, "Android TV settings", "Tetapan Android TV", "Pengaturan Android TV"),
                        null, () -> {
                            try { activity.startActivity(new Intent(Settings.ACTION_SETTINGS)); }
                            catch (android.content.ActivityNotFoundException e) {
                                Toast.makeText(activity, "Android TV settings unavailable", Toast.LENGTH_SHORT).show();
                            }
                        }));
            }

            if (restore >= 0 && renderedTab[0] == tab) {
                View target = rightContent.getChildAt(Math.min(restore, rightContent.getChildCount() - 1));
                if (target == null || !target.requestFocus()) focusRightPane(rightContent);
            } else {
                rightScroll.scrollTo(0, 0);
            }
            renderedTab[0] = tab;
        };

        pendingRender[0] = () -> {
            if (activeTab[0] != renderedTab[0]) renderRightPane[0].run();
        };
        flushTab[0] = () -> {
            if (pendingRender[0] != null) renderHandler.removeCallbacks(pendingRender[0]);
            if (activeTab[0] != renderedTab[0]) renderRightPane[0].run();
        };

        activeSidebarView[0] = navItems.get(0).rowView;
        updateSidebarSelection.run();
        renderRightPane[0].run();

        root.addView(leftCol, leftLp);
        root.addView(verticalDivider, divLp);
        root.addView(rightCol, rightLp);

        AlertDialog.Builder builder = new AlertDialog.Builder(activity, R.style.Theme_TvHome_GlassDialog);
        builder.setView(root);
        AlertDialog dialog = builder.create();
        dialogHolder[0] = dialog;
        sActiveDialog = new java.lang.ref.WeakReference<>(dialog);
        dialog.setOnKeyListener((d, key, event) -> {
            if (key != KeyEvent.KEYCODE_BACK || !rightContent.hasFocus()) return false;
            if (event.getAction() == KeyEvent.ACTION_UP) activeSidebarView[0].requestFocus();
            return true;
        });
        dialog.setOnDismissListener(d -> {
            if (pendingRender[0] != null) renderHandler.removeCallbacks(pendingRender[0]);
            sDpadLeftTarget = null;
            if (sActiveDialog != null && sActiveDialog.get() == d) {
                sActiveDialog = null;
            }
        });
        dialog.show();

        Window win = dialog.getWindow();
        if (win != null) {
            win.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            win.addFlags(android.view.WindowManager.LayoutParams.FLAG_DIM_BEHIND);
            win.setDimAmount(0.65f);
            int w = Math.min((int) (1000 * density), (int) (dm.widthPixels * 0.92f));
            int h = Math.min((int) (580 * density), (int) (dm.heightPixels * 0.92f));
            win.setLayout(w, h);
            win.setGravity(Gravity.CENTER);
        }

        activeSidebarView[0].requestFocus();
    }

    private static String copy(Context ctx, String en, String ms, String id) {
        String lang = AppLanguage.getLanguage(ctx);
        return AppLanguage.LANG_EN.equals(lang) ? en : AppLanguage.LANG_ID.equals(lang) ? id : ms;
    }

    private static void previewChoice(MainActivity activity,String look,boolean layouts,java.util.function.Consumer<String> save){
        String[] values=layouts?Tenang.LOOKS:Tenang.palettesOf(look);
        String current=layouts?look:Tenang.paletteOf(activity,look);
        String heading=layouts?copy(activity,"Layout","Susun atur","Tata letak"):copy(activity,"Colour","Warna","Warna");
        ControlPanel.show(activity,heading,ControlPanel.names(values,current),java.util.Arrays.asList(values).indexOf(current),
                (panel,i)->{
                    String layout=layouts?values[i]:look;
                    String palette=layouts?Tenang.paletteOf(activity,layout):values[i];
                    panel.preview(layout,palette,PanelOptions.grid(layout)?Swatches.colours(activity,layout,palette):null,
                            Tenang.label(activity,layout)+"   /   "+Tenang.label(activity,palette),
                            copy(activity,"OK saves. Back cancels. Close Settings to apply.","OK simpan. Kembali batal. Tutup Tetapan untuk guna.","OK simpan. Kembali batal. Tutup Pengaturan untuk menerapkan."));
                },i->save.accept(values[i]));
    }

    private static void choose(MainActivity activity, String[] values, String selected,
                               java.util.function.Consumer<String> onChosen) {
        String[] labels = new String[values.length];
        int initial = 0;
        for (int i = 0; i < values.length; i++) {
            String value = values[i];
            labels[i] = java.util.Arrays.asList(Backdrop.CHOICES).contains(value)
                    ? Backdrop.label(activity, value) : Tenang.label(activity, value);
            if (values[i].equals(selected)) initial = i;
        }
        new AlertDialog.Builder(activity, R.style.Theme_TvHome_GlassDialog)
                .setSingleChoiceItems(labels, initial, (dialog, index) -> {
                    dialog.dismiss();
                    onChosen.accept(values[index]);
                }).show();
    }

    private static void addHeader(LinearLayout root, Typeface font, String title) {
        TextView tv = new TextView(root.getContext());
        tv.setText(title);
        tv.setTextSize(24);
        tv.setTextColor(Design.TEXT);
        tv.setTypeface(font, Typeface.BOLD);
        tv.setPadding(0, 0, 0, (int) (14 * root.getContext().getResources().getDisplayMetrics().density));
        root.addView(tv);
    }

    private static boolean focusAnimations(Context ctx) {
        if (DevicePerformance.isLowSpec(ctx)) return false;
        return !ctx.getSharedPreferences("theme_prefs", Context.MODE_PRIVATE)
                .getBoolean("reduced_motion", false);
    }

    private static GradientDrawable settingBackground(float density, boolean hasFocus) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(hasFocus ? Design.SURFACE_FOCUS : Design.SURFACE_RAISED);
        g.setCornerRadius(12 * density);
        g.setStroke((int) ((hasFocus ? 2f : 0f) * density), hasFocus ? Design.ACCENT : Design.HAIRLINE);
        return g;
    }

    private static LinearLayout buildCardRow(Context ctx, float density, Typeface font, String title, String subtitle, Runnable action) {
        LinearLayout card = new LinearLayout(ctx);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding((int) (18 * density), (int) (12 * density), (int) (18 * density), (int) (12 * density));
        card.setFocusable(true);
        card.setClickable(true);

        GradientDrawable normalBg = settingBackground(density, false);
        GradientDrawable focusBg = settingBackground(density, true);
        card.setBackground(normalBg);
        final boolean animate = focusAnimations(ctx);

        TextView tvTitle = new TextView(ctx);
        tvTitle.setText(title);
        tvTitle.setTextSize(17f);
        tvTitle.setTextColor(Design.TEXT);
        tvTitle.setTypeface(font, Typeface.BOLD);
        card.addView(tvTitle);

        if (subtitle != null && !subtitle.isEmpty()) {
            TextView tvSub = new TextView(ctx);
            tvSub.setText(subtitle);
            tvSub.setTextSize(14);
            tvSub.setTextColor(Design.TEXT_MUTED);
            tvSub.setTypeface(font, Typeface.NORMAL);
            tvSub.setPadding(0, (int) (2 * density), 0, 0);
            card.addView(tvSub);
        }

        card.setOnFocusChangeListener((v, hasFocus) -> {
            v.setBackground(hasFocus ? focusBg : normalBg);
            if (animate) {
                v.animate()
                        .scaleX(hasFocus ? 1.01f : 1.0f)
                        .scaleY(hasFocus ? 1.01f : 1.0f)
                        .setInterpolator(hasFocus ? new OvershootInterpolator(1.4f) : new DecelerateInterpolator())
                        .setDuration(hasFocus ? 160 : 100)
                        .start();
            }
        });

        card.setOnKeyListener((v, keyCode, event) -> {
            if (event.getAction() == KeyEvent.ACTION_DOWN && keyCode == KeyEvent.KEYCODE_DPAD_LEFT) {
                if (sDpadLeftTarget != null) {
                    sDpadLeftTarget.run();
                    return true;
                }
            }
            return false;
        });

        card.setOnClickListener(v -> {
            if (action != null) action.run();
        });

        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = (int) (8 * density);
        card.setLayoutParams(lp);
        return card;
    }

    private static LinearLayout buildCardRowWithBadge(Context ctx, float density, Typeface font, String title, String subtitle, String badgeText, Runnable action) {
        LinearLayout card = new LinearLayout(ctx);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setPadding((int) (18 * density), (int) (12 * density), (int) (18 * density), (int) (12 * density));
        card.setFocusable(true);
        card.setClickable(true);

        GradientDrawable normalBg = settingBackground(density, false);
        GradientDrawable focusBg = settingBackground(density, true);
        card.setBackground(normalBg);
        final boolean animate = focusAnimations(ctx);

        LinearLayout textCol = new LinearLayout(ctx);
        textCol.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams textLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.0f);
        textCol.setLayoutParams(textLp);

        TextView tvTitle = new TextView(ctx);
        tvTitle.setText(title);
        tvTitle.setTextSize(17f);
        tvTitle.setTextColor(Design.TEXT);
        tvTitle.setTypeface(font, Typeface.BOLD);
        textCol.addView(tvTitle);

        if (subtitle != null && !subtitle.isEmpty()) {
            TextView tvSub = new TextView(ctx);
            tvSub.setText(subtitle);
            tvSub.setTextSize(14);
            tvSub.setTextColor(Design.TEXT_MUTED);
            tvSub.setTypeface(font, Typeface.NORMAL);
            tvSub.setPadding(0, (int) (2 * density), 0, 0);
            textCol.addView(tvSub);
        }
        card.addView(textCol);

        if (badgeText != null && !badgeText.isEmpty()) {
            TextView badge = new TextView(ctx);
            badge.setText(badgeText);
            badge.setTextSize(14f);
            badge.setTextColor(Design.ACCENT);
            badge.setTypeface(font, Typeface.BOLD);
            badge.setGravity(Gravity.CENTER);
            badge.setPadding((int) (12 * density), (int) (4 * density), (int) (12 * density), (int) (4 * density));

            GradientDrawable badgeBg = new GradientDrawable();
            badgeBg.setShape(GradientDrawable.RECTANGLE);
            badgeBg.setCornerRadius(14 * density);
            badgeBg.setColor(Design.alpha(Design.ACCENT, 0x1F));
            badgeBg.setStroke((int) (1 * density), Design.ACCENT);
            badge.setBackground(badgeBg);

            LinearLayout.LayoutParams badgeLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            badgeLp.setMarginStart((int) (12 * density));
            card.addView(badge, badgeLp);
        }

        card.setOnFocusChangeListener((v, hasFocus) -> {
            v.setBackground(hasFocus ? focusBg : normalBg);
            if (animate) {
                v.animate()
                        .scaleX(hasFocus ? 1.01f : 1.0f)
                        .scaleY(hasFocus ? 1.01f : 1.0f)
                        .setInterpolator(hasFocus ? new OvershootInterpolator(1.4f) : new DecelerateInterpolator())
                        .setDuration(hasFocus ? 160 : 100)
                        .start();
            }
        });

        card.setOnKeyListener((v, keyCode, event) -> {
            if (event.getAction() == KeyEvent.ACTION_DOWN && keyCode == KeyEvent.KEYCODE_DPAD_LEFT) {
                if (sDpadLeftTarget != null) {
                    sDpadLeftTarget.run();
                    return true;
                }
            }
            return false;
        });

        card.setOnClickListener(v -> {
            if (action != null) action.run();
        });

        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = (int) (8 * density);
        card.setLayoutParams(lp);
        return card;
    }

    private static LinearLayout buildSwitchRow(Context ctx, float density, Typeface font, String title, String subtitle, boolean isChecked, SwitchCallback callback) {
        LinearLayout card = new LinearLayout(ctx);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setPadding((int) (18 * density), (int) (12 * density), (int) (18 * density), (int) (12 * density));
        card.setFocusable(true);
        card.setClickable(true);

        GradientDrawable normalBg = settingBackground(density, false);
        GradientDrawable focusBg = settingBackground(density, true);
        card.setBackground(normalBg);
        final boolean animate = focusAnimations(ctx);

        LinearLayout textCol = new LinearLayout(ctx);
        textCol.setOrientation(LinearLayout.VERTICAL);

        TextView tvTitle = new TextView(ctx);
        tvTitle.setText(title);
        tvTitle.setTextSize(17f);
        tvTitle.setTextColor(Design.TEXT);
        tvTitle.setTypeface(font, Typeface.BOLD);
        textCol.addView(tvTitle);

        if (subtitle != null && !subtitle.isEmpty()) {
            TextView tvSub = new TextView(ctx);
            tvSub.setText(subtitle);
            tvSub.setTextSize(14);
            tvSub.setTextColor(Design.TEXT_MUTED);
            tvSub.setTypeface(font, Typeface.NORMAL);
            tvSub.setPadding(0, (int) (2 * density), 0, 0);
            textCol.addView(tvSub);
        }

        card.addView(textCol, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        Switch sw = new Switch(ctx);
        sw.setChecked(isChecked);
        sw.setFocusable(false);
        sw.setClickable(false);
        sw.setThumbTintList(android.content.res.ColorStateList.valueOf(Design.ACCENT));
        sw.setTrackTintList(android.content.res.ColorStateList.valueOf(Design.alpha(Design.ACCENT, 0x33)));
        card.addView(sw);

        card.setOnFocusChangeListener((v, hasFocus) -> {
            v.setBackground(hasFocus ? focusBg : normalBg);
            if (animate) {
                v.animate()
                        .scaleX(hasFocus ? 1.01f : 1.0f)
                        .scaleY(hasFocus ? 1.01f : 1.0f)
                        .setInterpolator(hasFocus ? new OvershootInterpolator(1.4f) : new DecelerateInterpolator())
                        .setDuration(hasFocus ? 160 : 100)
                        .start();
            }
        });

        card.setOnKeyListener((v, keyCode, event) -> {
            if (event.getAction() == KeyEvent.ACTION_DOWN && keyCode == KeyEvent.KEYCODE_DPAD_LEFT) {
                if (sDpadLeftTarget != null) {
                    sDpadLeftTarget.run();
                    return true;
                }
            }
            return false;
        });

        card.setOnClickListener(v -> {
            SoundEffects.playSelect();
            boolean newVal = !sw.isChecked();
            sw.setChecked(newVal);
            if (callback != null) callback.onChanged(newVal);
        });

        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = (int) (8 * density);
        card.setLayoutParams(lp);
        return card;
    }

    private static LinearLayout buildInfoCard(Context ctx, float density, Typeface font, String title, String value) {
        LinearLayout card = new LinearLayout(ctx);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setPadding((int) (16 * density), (int) (10 * density), (int) (16 * density), (int) (10 * density));

        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Design.SURFACE);
        bg.setCornerRadius(12 * density);
        card.setBackground(bg);

        TextView tvTitle = new TextView(ctx);
        tvTitle.setText(title);
        tvTitle.setTextSize(13.5f);
        tvTitle.setTextColor(Design.TEXT);
        tvTitle.setTypeface(font, Typeface.BOLD);
        card.addView(tvTitle, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView tvVal = new TextView(ctx);
        tvVal.setText(value);
        tvVal.setTextSize(13f);
        tvVal.setTextColor(Design.ACCENT);
        tvVal.setTypeface(font, Typeface.NORMAL);
        card.addView(tvVal);

        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = (int) (8 * density);
        card.setLayoutParams(lp);
        return card;
    }

    private static void showEditNameDialog(MainActivity activity, float density, Typeface font, EditNameCallback callback) {
        EditText et = new EditText(activity);
        et.setText(ProfileManager.getProfileName(activity));
        et.setSelection(et.getText().length());
        et.setTextColor(Design.TEXT);
        et.setTextSize(16);
        et.setTypeface(font, Typeface.NORMAL);
        et.setPadding((int) (16 * density), (int) (12 * density), (int) (16 * density), (int) (12 * density));

        GradientDrawable etBg = new GradientDrawable();
        etBg.setColor(Design.SURFACE_RAISED);
        etBg.setCornerRadius(10 * density);
        etBg.setStroke((int) (1 * density), Design.HAIRLINE);
        et.setBackground(etBg);

        FrameLayout container = new FrameLayout(activity);
        container.setPadding((int) (24 * density), (int) (12 * density), (int) (24 * density), (int) (8 * density));
        container.addView(et);

        AlertDialog dialog = new AlertDialog.Builder(activity, R.style.Theme_TvHome_GlassDialog)
                .setTitle(AppLanguage.strEditName(activity))
                .setView(container)
                .setPositiveButton("Simpan", (d, which) -> {
                    String newName = et.getText().toString().trim();
                    if (!newName.isEmpty()) {
                        if (callback != null) callback.onSave(newName);
                    }
                })
                .setNegativeButton(AppLanguage.strCancel(activity), (d, which) -> d.dismiss())
                .create();
        dialog.show();
    }

    private static void showChangePinDialog(MainActivity activity, float density, Typeface font) {
        ChildModeManager.configure(activity, new ChildModeManager.PinCallback() {
            public void onSuccess() {
                Toast.makeText(activity, "PIN disimpan. Pilih mod atau profil untuk meneruskan.", Toast.LENGTH_LONG).show();
            }
            public void onCancelled() {}
        });
    }

    private static void showAppLockPicker(MainActivity activity, float density, Typeface font, boolean isHideMode, Runnable afterEdit) {
        if (!ChildModeManager.enrolled(activity)) {
            showChangePinDialog(activity, density, font);
            return;
        }
        ChildModeManager.promptPin(activity, null, null, new ChildModeManager.PinCallback() {
            public void onSuccess() { openAppLockPicker(activity, density, font, isHideMode, afterEdit); }
            public void onCancelled() {}
        });
    }

    private static void openAppLockPicker(MainActivity activity, float density, Typeface font, boolean isHideMode, Runnable afterEdit) {
        PackageManager pm = activity.getPackageManager();
        Intent mainIntent = new Intent(Intent.ACTION_MAIN, null);
        mainIntent.addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER);
        List<ResolveInfo> apps = pm.queryIntentActivities(mainIntent, 0);
        if (apps == null || apps.isEmpty()) {
            mainIntent = new Intent(Intent.ACTION_MAIN, null);
            mainIntent.addCategory(Intent.CATEGORY_LAUNCHER);
            apps = pm.queryIntentActivities(mainIntent, 0);
        }

        String selfPkg = activity.getPackageName();
        class AppEntry {
            final String pkg;
            final String label;
            final android.graphics.drawable.Drawable icon;
            AppEntry(String pkg, String label, android.graphics.drawable.Drawable icon) {
                this.pkg = pkg;
                this.label = label;
                this.icon = icon;
            }
        }

        List<AppEntry> entryList = new ArrayList<>();
        if (apps != null) {
            for (ResolveInfo ri : apps) {
                String p = ri.activityInfo.packageName;
                if (p.equals(selfPkg)) continue;
                String lbl = ri.loadLabel(pm).toString();
                entryList.add(new AppEntry(p, lbl, ri.loadIcon(pm)));
            }
        }
        Collections.sort(entryList, (a, b) -> a.label.compareToIgnoreCase(b.label));

        final Set<String> targetSet = isHideMode ? ChildModeManager.getHiddenApps(activity) : ChildModeManager.getLockedApps(activity);

        LinearLayout pickerLayout = new LinearLayout(activity);
        pickerLayout.setOrientation(LinearLayout.VERTICAL);
        pickerLayout.setPadding((int) (22 * density), (int) (18 * density), (int) (22 * density), (int) (16 * density));

        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Design.SURFACE);
        bg.setCornerRadius(20 * density);
        bg.setStroke((int) (1.5f * density), Design.HAIRLINE);
        pickerLayout.setBackground(bg);

        TextView tvTitle = new TextView(activity);
        tvTitle.setText(isHideMode ? "👁️ Sembunyikan Aplikasi dari Skrin Utama" : "🔒 Kunci Aplikasi dengan PIN 4-Digit");
        tvTitle.setTextSize(17);
        tvTitle.setTextColor(Design.TEXT);
        tvTitle.setTypeface(font, Typeface.BOLD);
        pickerLayout.addView(tvTitle);

        TextView tvSub = new TextView(activity);
        tvSub.setText(isHideMode ? "Aplikasi yang ditandakan tidak akan dipaparkan pada skrin utama." : "Aplikasi yang dipilih memerlukan kod PIN untuk dibuka.");
        tvSub.setTextSize(14);
        tvSub.setTextColor(Design.TEXT_MUTED);
        tvSub.setTypeface(font, Typeface.NORMAL);
        tvSub.setPadding(0, (int) (2 * density), 0, (int) (10 * density));
        pickerLayout.addView(tvSub);

        ScrollView sv = new ScrollView(activity);
        sv.setVerticalScrollBarEnabled(true);
        LinearLayout list = new LinearLayout(activity);
        list.setOrientation(LinearLayout.VERTICAL);

        for (AppEntry app : entryList) {
            LinearLayout row = new LinearLayout(activity);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding((int) (12 * density), (int) (8 * density), (int) (12 * density), (int) (8 * density));
            row.setFocusable(true);
            row.setClickable(true);

            GradientDrawable rbg = new GradientDrawable();
            rbg.setColor(Design.SURFACE);
            rbg.setCornerRadius(10 * density);
            row.setBackground(rbg);

            ImageView iv = new ImageView(activity);
            iv.setImageDrawable(app.icon);
            LinearLayout.LayoutParams ivlp = new LinearLayout.LayoutParams((int) (28 * density), (int) (28 * density));
            ivlp.setMarginEnd((int) (10 * density));
            row.addView(iv, ivlp);

            TextView tv = new TextView(activity);
            tv.setText(app.label);
            tv.setTextSize(13.5f);
            tv.setTextColor(Design.TEXT);
            tv.setTypeface(font, Typeface.BOLD);
            row.addView(tv, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

            CheckBox cb = new CheckBox(activity);
            cb.setChecked(targetSet.contains(app.pkg));
            cb.setFocusable(false);
            cb.setClickable(false);
            row.addView(cb);

            row.setOnFocusChangeListener((v, hasFocus) -> {
                GradientDrawable g = new GradientDrawable();
                g.setColor(hasFocus ? Design.SURFACE_FOCUS : Design.SURFACE_RAISED);
                g.setCornerRadius(10 * density);
                if (hasFocus) g.setStroke((int) (2f * density), Design.ACCENT);
                v.setBackground(g);
                if (focusAnimations(activity)) {
                    v.animate().scaleX(hasFocus ? 1.015f : 1.0f).scaleY(hasFocus ? 1.015f : 1.0f).setDuration(120).start();
                }
            });

            row.setOnClickListener(v -> {
                SoundEffects.playSelect();
                boolean nowChecked = !cb.isChecked();
                cb.setChecked(nowChecked);
                if (isHideMode) {
                    ChildModeManager.setAppHidden(activity, app.pkg, nowChecked);
                } else {
                    ChildModeManager.setAppLocked(activity, app.pkg, nowChecked);
                }
            });

            LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            rlp.bottomMargin = (int) (6 * density);
            list.addView(row, rlp);
        }

        sv.addView(list);
        LinearLayout.LayoutParams svLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, (int) (260 * density));
        svLp.bottomMargin = (int) (12 * density);
        pickerLayout.addView(sv, svLp);

        AlertDialog[] pickerHolder = new AlertDialog[1];
        TextView btnDone = new TextView(activity);
        btnDone.setText("SELESAI (DONE)");
        btnDone.setTextSize(13.5f);
        btnDone.setTextColor(Design.TEXT);
        btnDone.setTypeface(font, Typeface.BOLD);
        btnDone.setGravity(Gravity.CENTER);
        btnDone.setIncludeFontPadding(false);
        btnDone.setFocusable(true);
        btnDone.setClickable(true);

        int doneRadius = Math.round(12 * density);
        GradientDrawable btnBg = new GradientDrawable();
        btnBg.setColor(Design.ACCENT_DIM);
        btnBg.setCornerRadius(doneRadius);
        btnDone.setBackground(btnBg);

        btnDone.setOnFocusChangeListener((v, hasFocus) -> {
            GradientDrawable g = new GradientDrawable();
            g.setColor(hasFocus ? Design.ACCENT_DIM : Design.ACCENT_DIM);
            g.setCornerRadius(doneRadius);
            if (hasFocus) g.setStroke((int) (2 * density), Design.ACCENT);
            v.setBackground(g);
        });

        btnDone.setOnClickListener(v -> {
            SoundEffects.playSelect();
            if (pickerHolder[0] != null) pickerHolder[0].dismiss();
        });

        pickerLayout.addView(btnDone, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, (int) (40 * density)));

        AlertDialog.Builder pb = new AlertDialog.Builder(activity, R.style.Theme_TvHome_GlassDialog);
        pb.setView(pickerLayout);
        AlertDialog d = pb.create();
        pickerHolder[0] = d;
        d.setOnDismissListener(ignored -> {
            if (activity.isFinishing() || activity.isDestroyed()) return;
            activity.reloadTiles();
            afterEdit.run();
        });
        d.show();

        Window win = d.getWindow();
        if (win != null) {
            win.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            int dw = Math.min((int) (520 * density), (int) (activity.getResources().getDisplayMetrics().widthPixels * 0.85f));
            win.setLayout(dw, ViewGroup.LayoutParams.WRAP_CONTENT);
            win.setGravity(Gravity.CENTER);
        }
    }

    private static void showDefaultLauncherDialog(MainActivity activity, float density, Typeface font, boolean isDefault, String activePkg) {
        if (activity == null || activity.isFinishing()) return;
        SoundEffects.playSelect();

        AlertDialog[] dialogHolder = new AlertDialog[1];

        // Root container with clipChildren disabled
        FrameLayout dialogWrap = new FrameLayout(activity);
        dialogWrap.setClipChildren(false);
        dialogWrap.setClipToPadding(false);

        // Elegant Dark Slate Glass Container
        LinearLayout dialogBox = new LinearLayout(activity);
        dialogBox.setOrientation(LinearLayout.VERTICAL);
        dialogBox.setClipChildren(false);
        dialogBox.setClipToPadding(false);

        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Design.alpha(Design.SURFACE, 0xF2)); // Deep translucent glass
        bg.setCornerRadius(20 * density);
        bg.setStroke(Math.round(1.5f * density), Design.alpha(Design.HAIRLINE, 0x33)); // Subtle cyan rim
        dialogBox.setBackground(bg);
        dialogBox.setPadding(Math.round(24 * density), Math.round(20 * density), Math.round(24 * density), Math.round(20 * density));

        // Dialog Title
        TextView tvTitle = new TextView(activity);
        tvTitle.setText("🏠 Tetapkan Glass TV Sebagai Default Home");
        tvTitle.setTextSize(18f);
        tvTitle.setTextColor(Design.TEXT);
        tvTitle.setTypeface(font, Typeface.BOLD);
        tvTitle.setIncludeFontPadding(false);
        tvTitle.setPadding(0, 0, 0, Math.round(8 * density));
        dialogBox.addView(tvTitle);

        // Subtitle / Status description
        TextView tvDesc = new TextView(activity);
        String desc = isDefault
                ? "✅ Tahniah! Glass TV Home kini merupakan pelancar lalai utama peranti anda. Setiap kali butang Home ditekan pada alat kawalan jauh, anda akan terus kembali ke Glass TV."
                : "⚠️ Pelancar aktif semasa: " + activePkg + "\nSila pilih salah satu kaedah di bawah untuk mengunci Glass TV sebagai pelancar utama:";
        tvDesc.setText(desc);
        tvDesc.setTextSize(12.5f);
        tvDesc.setTextColor(isDefault ? Design.ACCENT : Design.TEXT_MUTED);
        tvDesc.setTypeface(font, Typeface.NORMAL);
        tvDesc.setIncludeFontPadding(false);
        tvDesc.setPadding(0, 0, 0, Math.round(14 * density));
        dialogBox.addView(tvDesc);

        // Scrollable container with plenty of breathing room
        ScrollView scroll = new ScrollView(activity);
        scroll.setFillViewport(true);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setClipChildren(false);
        scroll.setClipToPadding(false);

        LinearLayout optionsCol = new LinearLayout(activity);
        optionsCol.setOrientation(LinearLayout.VERTICAL);
        optionsCol.setClipChildren(false);
        optionsCol.setClipToPadding(false);
        optionsCol.setPadding(Math.round(2 * density), Math.round(4 * density), Math.round(2 * density), Math.round(4 * density));

        // Selection Option 1: Open TV Settings
        View optSettings = buildSelectionOption(
                activity, density, font,
                "⚙️ Buka Tetapan Pemilih Pelancar TV",
                "Cuba buka menu Android untuk memilih Glass TV sebagai Default Home (jika disokong oleh TV)",
                "Buka Tetapan ⚙️",
                Design.ACCENT,
                () -> {
                    SoundEffects.playSelect();
                    try {
                        Intent intent = new Intent(Settings.ACTION_HOME_SETTINGS);
                        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                        activity.startActivity(intent);
                        if (dialogHolder[0] != null) dialogHolder[0].dismiss();
                    } catch (Exception e1) {
                        try {
                            Intent intent = new Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS);
                            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                            activity.startActivity(intent);
                            if (dialogHolder[0] != null) dialogHolder[0].dismiss();
                        } catch (Exception e2) {
                            Toast.makeText(activity, "Menu tetapan pelancar tidak disokong pada firmware ini.", Toast.LENGTH_SHORT).show();
                        }
                    }
                }
        );
        optionsCol.addView(optSettings);

        // Selection Option 2: ADB Command
        View optAdb = buildSelectionOption(
                activity, density, font,
                "💻 Kunci Kekal Melalui Arahan ADB (Sangat Disyorkan)",
                "Jalankan arahan melalui PC:\nadb shell cmd package set-home-activity com.gathin.tvhome/.MainActivity" +
                (isDefault ? "" : "\nNyahdayakan pelancar lama: adb shell pm disable-user --user 0 " + activePkg),
                "Salin ADB 📋",
                Design.ACCENT,
                () -> {
                    SoundEffects.playSelect();
                    try {
                        android.content.ClipboardManager cm = (android.content.ClipboardManager) activity.getSystemService(Context.CLIPBOARD_SERVICE);
                        if (cm != null) {
                            cm.setPrimaryClip(android.content.ClipData.newPlainText("ADB Command", "adb shell cmd package set-home-activity com.gathin.tvhome/.MainActivity"));
                        }
                        Toast.makeText(activity, "📋 Arahan ADB disalin ke papan keratan", Toast.LENGTH_LONG).show();
                    } catch (Exception ignored) {
                        Toast.makeText(activity, "Arahan: adb shell cmd package set-home-activity com.gathin.tvhome/.MainActivity", Toast.LENGTH_LONG).show();
                    }
                }
        );
        optionsCol.addView(optAdb);

        // Selection Option 3: Phone App / Installer
        View optPhone = buildSelectionOption(
                activity, density, font,
                "📱 Tanpa PC: Gunakan Aplikasi Telefon (Glass TV Installer)",
                "Pasang release/glass-tv-installer.apk pada telefon di Wi-Fi yang sama untuk aktifkan Home dalam 1-klik.",
                "Buka Panduan 📱",
                Design.SURFACE_RAISED,
                () -> {
                    SoundEffects.playSelect();
                    Toast.makeText(activity, "Buka glass-tv-installer.apk di telefon anda pada Wi-Fi sama.", Toast.LENGTH_SHORT).show();
                }
        );
        optionsCol.addView(optPhone);

        scroll.addView(optionsCol, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        LinearLayout.LayoutParams scrollLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f);
        scrollLp.bottomMargin = Math.round(14 * density);
        dialogBox.addView(scroll, scrollLp);

        // Bottom Action: Tutup Button (styled as uncropped focusable pill TextView)
        TextView btnClose = new TextView(activity);
        btnClose.setText("Tutup");
        btnClose.setTextColor(Design.TEXT);
        btnClose.setTypeface(font, Typeface.BOLD);
        btnClose.setTextSize(14f);
        btnClose.setGravity(Gravity.CENTER);
        btnClose.setIncludeFontPadding(false);
        btnClose.setFocusable(true);
        btnClose.setClickable(true);

        int closeHeight = Math.round(38 * density);
        int closeRadius = Math.round(19 * density);

        GradientDrawable closeIdle = new GradientDrawable();
        closeIdle.setShape(GradientDrawable.RECTANGLE);
        closeIdle.setColor(Design.HAIRLINE);
        closeIdle.setCornerRadius(closeRadius);
        closeIdle.setStroke(Math.round(1f * density), Design.ink(0x33));
        btnClose.setBackground(closeIdle);
        btnClose.setPadding(Math.round(24 * density), 0, Math.round(24 * density), 0);

        btnClose.setOnFocusChangeListener((v, hasFocus) -> {
            GradientDrawable g = new GradientDrawable();
            g.setShape(GradientDrawable.RECTANGLE);
            g.setCornerRadius(closeRadius);
            if (hasFocus) {
                g.setColor(Design.HAIRLINE);
                g.setStroke(Math.round(2f * density), Design.ACCENT); // Glowing cyan rim
            } else {
                g.setColor(Design.HAIRLINE);
                g.setStroke(Math.round(1f * density), Design.ink(0x33));
            }
            v.setBackground(g);
        });

        btnClose.setOnClickListener(v -> {
            SoundEffects.playSelect();
            if (dialogHolder[0] != null) dialogHolder[0].dismiss();
        });

        LinearLayout.LayoutParams closeLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, closeHeight);
        dialogBox.addView(btnClose, closeLp);

        dialogWrap.addView(dialogBox, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        AlertDialog.Builder pb = new AlertDialog.Builder(activity, R.style.Theme_TvHome_GlassDialog);
        pb.setView(dialogWrap);
        AlertDialog d = pb.create();
        dialogHolder[0] = d;
        sActiveDialog = new java.lang.ref.WeakReference<>(d);
        d.setOnDismissListener(dlg -> {
            if (sActiveDialog != null && sActiveDialog.get() == dlg) {
                sActiveDialog = null;
            }
        });
        d.show();

        Window win = d.getWindow();
        if (win != null) {
            win.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            int dw = Math.min(Math.round(650 * density), Math.round(activity.getResources().getDisplayMetrics().widthPixels * 0.92f));
            int dh = Math.min(Math.round(520 * density), Math.round(activity.getResources().getDisplayMetrics().heightPixels * 0.88f));
            win.setLayout(dw, dh);
            win.setGravity(Gravity.CENTER);
        }

        optSettings.requestFocus();
    }

    private static View buildSelectionOption(
            Context ctx,
            float density,
            Typeface font,
            String title,
            String subtitle,
            String actionLabel,
            int actionColor,
            Runnable action
    ) {
        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setFocusable(true);
        row.setClickable(true);
        row.setClipChildren(false);
        row.setClipToPadding(false);
        row.setPadding(
                Math.round(16 * density),
                Math.round(12 * density),
                Math.round(16 * density),
                Math.round(12 * density)
        );

        int radius = Math.round(14 * density);

        // Idle background
        GradientDrawable idleBg = new GradientDrawable();
        idleBg.setColor(Design.SURFACE);
        idleBg.setCornerRadius(radius);
        idleBg.setStroke(Math.round(1f * density), Design.alpha(Design.HAIRLINE, 0x33));
        row.setBackground(idleBg);

        // Text Column (Left)
        LinearLayout textCol = new LinearLayout(ctx);
        textCol.setOrientation(LinearLayout.VERTICAL);
        textCol.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView tvTitle = new TextView(ctx);
        tvTitle.setText(title);
        tvTitle.setTextSize(17f);
        tvTitle.setTextColor(Design.TEXT);
        tvTitle.setTypeface(font, Typeface.BOLD);
        tvTitle.setIncludeFontPadding(false);
        textCol.addView(tvTitle);

        if (subtitle != null && !subtitle.isEmpty()) {
            TextView tvSub = new TextView(ctx);
            tvSub.setText(subtitle);
            tvSub.setTextSize(11.5f);
            tvSub.setTextColor(Design.TEXT_MUTED);
            tvSub.setTypeface(font, Typeface.NORMAL);
            tvSub.setIncludeFontPadding(false);
            tvSub.setPadding(0, Math.round(4 * density), Math.round(10 * density), 0);
            textCol.addView(tvSub);
        }
        row.addView(textCol);

        // Action Pill Button (Right) - Uncropped focusable indicator pill!
        TextView btnAction = new TextView(ctx);
        btnAction.setText(actionLabel);
        btnAction.setTextSize(12f);
        btnAction.setTextColor(Design.TEXT);
        btnAction.setTypeface(font, Typeface.BOLD);
        btnAction.setIncludeFontPadding(false);
        btnAction.setGravity(Gravity.CENTER);

        int pillHeight = Math.round(32 * density);
        int pillRadius = Math.round(16 * density);

        GradientDrawable pillBg = new GradientDrawable();
        pillBg.setShape(GradientDrawable.RECTANGLE);
        pillBg.setCornerRadius(pillRadius);
        pillBg.setColor((actionColor & 0x00FFFFFF) | 0x33000000);
        pillBg.setStroke(Math.round(1f * density), actionColor);
        btnAction.setBackground(pillBg);
        btnAction.setPadding(Math.round(14 * density), 0, Math.round(14 * density), 0);

        LinearLayout.LayoutParams pillLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, pillHeight);
        pillLp.gravity = Gravity.CENTER_VERTICAL;
        row.addView(btnAction, pillLp);

        // Focus listener on row
        row.setOnFocusChangeListener((v, hasFocus) -> {
            GradientDrawable g = new GradientDrawable();
            g.setCornerRadius(radius);
            if (hasFocus) {
                g.setColor(Design.SURFACE_FOCUS);
                g.setStroke(Math.round(2f * density), Design.ACCENT); // Luminous cyan glint
                btnAction.setTextColor(Design.TEXT);
                GradientDrawable pGlow = new GradientDrawable();
                pGlow.setShape(GradientDrawable.RECTANGLE);
                pGlow.setCornerRadius(pillRadius);
                pGlow.setColor(actionColor);
                pGlow.setStroke(Math.round(1.5f * density), Design.ACCENT);
                btnAction.setBackground(pGlow);
            } else {
                g.setColor(Design.SURFACE);
                g.setStroke(Math.round(1f * density), Design.alpha(Design.HAIRLINE, 0x33));
                btnAction.setTextColor(Design.TEXT);
                btnAction.setBackground(pillBg);
            }
            v.setBackground(g);
        });

        row.setOnClickListener(v -> {
            if (action != null) action.run();
        });

        LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
        rowLp.bottomMargin = Math.round(8 * density);
        row.setLayoutParams(rowLp);

        return row;
    }

    interface EditNameCallback {
        void onSave(String name);
    }

    interface SwitchCallback {
        void onChanged(boolean isChecked);
    }
}
