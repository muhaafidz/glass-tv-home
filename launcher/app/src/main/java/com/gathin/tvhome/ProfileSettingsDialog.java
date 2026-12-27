package com.gathin.tvhome;

import android.app.AlertDialog;
import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.List;

/**
 * TV Dialog for managing a specific User Profile's settings.
 * Includes profile renaming, child mode switch, deletion, and avatar selection
 * between the 3 modern options: Watak Tunggal, Cari GIF, and Muat Naik Mudah Alih.
 */
public class ProfileSettingsDialog {

    public interface OnProfileSavedListener {
        void onProfileSaved();
    }

    public static void show(Context context, ProfileManager.UserProfile profile, OnProfileSavedListener listener) {
        ProfileManager.authorize(context,()->showAuthorized(context,profile,listener));
    }
    private static void showAuthorized(Context context, ProfileManager.UserProfile profile, OnProfileSavedListener listener) {
        if (context == null || profile == null) return;
        float density = context.getResources().getDisplayMetrics().density;
        AlertDialog.Builder builder = new AlertDialog.Builder(context, android.R.style.Theme_DeviceDefault_Dialog_NoActionBar);

        ScrollView scroll = new ScrollView(context);
        scroll.setBackgroundResource(R.drawable.bg_glass_dialog);
        scroll.setClipChildren(false);
        scroll.setClipToPadding(false);
        scroll.setPadding((int) (24 * density), (int) (18 * density), (int) (24 * density), (int) (18 * density));

        LinearLayout root = new LinearLayout(context);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setClipChildren(false);
        root.setClipToPadding(false);
        scroll.addView(root);

        // Header
        TextView tvTitle = new TextView(context);
        tvTitle.setText(ChildModeManager.local(context,"Profile • ","⚙️ Tetapan Profil: ","Profil • ") + profile.name);
        tvTitle.setTextSize(20);
        tvTitle.setTextColor(Design.TEXT);
        tvTitle.setTypeface(context.getResources().getFont(R.font.outfit), android.graphics.Typeface.BOLD);
        root.addView(tvTitle);

        TextView tvSub = new TextView(context);
        tvSub.setText(ChildModeManager.local(context,"Name, child mode and avatar","Urus nama profil, kawalan kanak-kanak, dan pilihan avatar","Nama, mode anak dan avatar"));
        tvSub.setTextSize(12.5f);
        tvSub.setTextColor(Design.TEXT_MUTED);
        tvSub.setPadding(0, (int) (2 * density), 0, (int) (10 * density));
        root.addView(tvSub);

        // Top Row: Avatar Live Preview + Profile Name & Child Mode
        LinearLayout infoRow = new LinearLayout(context);
        infoRow.setOrientation(LinearLayout.HORIZONTAL);
        infoRow.setGravity(Gravity.CENTER_VERTICAL);
        infoRow.setPadding(0, 0, 0, (int) (12 * density));

        FrameLayout avatarPreview = new FrameLayout(context);
        int prevSize = Math.round(76 * density);
        LinearLayout.LayoutParams prevLp = new LinearLayout.LayoutParams(prevSize, prevSize);
        prevLp.setMarginEnd((int) (14 * density));
        avatarPreview.setLayoutParams(prevLp);
        infoRow.addView(avatarPreview);

        // Bind avatar preview
        ProfileAvatarHelper.bindAvatar(avatarPreview, profile, context);

        LinearLayout inputCol = new LinearLayout(context);
        inputCol.setOrientation(LinearLayout.VERTICAL);

        TextView tvNameLabel = new TextView(context);
        tvNameLabel.setText(ChildModeManager.local(context,"Profile name","NAMA PROFIL","Nama profil"));
        tvNameLabel.setTextSize(11);
        tvNameLabel.setTextColor(Design.TEXT_MUTED);
        tvNameLabel.setTypeface(context.getResources().getFont(R.font.outfit), android.graphics.Typeface.BOLD);
        inputCol.addView(tvNameLabel);

        EditText etName = new EditText(context);
        etName.setText(profile.name);
        etName.setTextColor(Design.TEXT);
        etName.setTextSize(14.5f);
        etName.setSingleLine(true);
        etName.setPadding((int) (12 * density), (int) (7 * density), (int) (12 * density), (int) (7 * density));

        GradientDrawable etBg = new GradientDrawable();
        etBg.setColor(Design.SURFACE_RAISED);
        etBg.setCornerRadius(10 * density);
        etBg.setStroke((int) (1f * density), Design.HAIRLINE);
        etName.setBackground(etBg);
        inputCol.addView(etName);

        CheckBox cbChild = new CheckBox(context);
        cbChild.setText(ChildModeManager.local(context,"Child profile • applies your app restrictions","Aktifkan Mod Kanak-kanak (Sekat aplikasi dewasa)","Profil anak • gunakan pembatasan aplikasi"));
        cbChild.setTextColor(Design.TEXT);
        cbChild.setTextSize(12.5f);
        cbChild.setChecked(profile.isChild);
        cbChild.setPadding((int) (6 * density), (int) (4 * density), 0, 0);
        inputCol.addView(cbChild);

        infoRow.addView(inputCol, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        root.addView(infoRow);

        // Section Title: 3 Avatar Options
        TextView tvAvatarSection = new TextView(context);
        tvAvatarSection.setText(ChildModeManager.local(context,"Choose an avatar","PILIH JENIS AVATAR (3 PILIHAN)","Pilih avatar"));
        tvAvatarSection.setTextSize(11.5f);
        tvAvatarSection.setTextColor(Design.ACCENT); // Cyan
        tvAvatarSection.setTypeface(context.getResources().getFont(R.font.outfit), android.graphics.Typeface.BOLD);
        tvAvatarSection.setPadding(0, (int) (4 * density), 0, (int) (8 * density));
        root.addView(tvAvatarSection);

        // Option 1: Watak Tunggal (Lottie Animation)
        View opt1 = createOptionCard(
                context,
                ChildModeManager.local(context,"Animated avatar","🎭 1. Watak Tunggal (Animasi Bergerak)","Avatar animasi"),
                ChildModeManager.local(context,"Choose an expression and colour","Animasi karakter comel yang terapung dengan pelbagai mimik muka & warna tersendiri","Pilih ekspresi dan warna"),
                ChildModeManager.local(context,"Customize","Kustomisasi Watak","Sesuaikan"),
                density,
                v -> AvatarCustomizerDialog.show(context, () -> {
                    profile.avatarType = ProfileManager.AVATAR_TYPE_LOTTIE;
                    profile.lottieBgColor = AvatarThemeManager.getBgColor(context);
                    profile.lottieCharColor = AvatarThemeManager.getCharColor(context);
                    profile.lottieFaceIndex = AvatarThemeManager.getFaceIndex(context);
                    ProfileAvatarHelper.bindAvatar(avatarPreview, profile, context);
                })
        );
        root.addView(opt1);

        // Option 2: Cari GIF (Giphy Search)
        View opt2 = createOptionCard(
                context,
                ChildModeManager.local(context,"Search GIFs","🔍 2. Cari Animasi GIF (Giphy)",ChildModeManager.local(context,"Find GIF","Cari GIF","Cari GIF")),
                ChildModeManager.local(context,"Search Giphy online","Cari ribuan animasi GIF menarik daripada pangkalan data Giphy secara terus","Cari di Giphy"),
                ChildModeManager.local(context,"Find GIF","Cari GIF","Cari GIF"),
                density,
                v -> GifSearchDialog.show(context, profile.id, path -> {
                    profile.avatarType = ProfileManager.AVATAR_TYPE_GIF;
                    profile.avatarPath = path;
                    ProfileAvatarHelper.bindAvatar(avatarPreview, profile, context);
                })
        );
        root.addView(opt2);

        // Option 3: Muat Naik Mudah Alih (Mobile Upload)
        View opt3 = createOptionCard(
                context,
                ChildModeManager.local(context,"Phone upload","📲 3. Muat Naik Mudah Alih (Telefon / Storan)","Unggah dari ponsel"),
                ChildModeManager.local(context,"Send an image or GIF over Wi-Fi","Muat naik gambar profil atau GIF terus dari telefon pintar anda melalui Wi-Fi","Kirim gambar atau GIF melalui Wi-Fi"),
                ChildModeManager.local(context,"Upload","Muat Naik Dari Telefon","Unggah"),
                density,
                v -> MobileUploadDialog.show(context, profile.id, path -> {
                    profile.avatarType = ProfileManager.AVATAR_TYPE_CUSTOM;
                    profile.avatarPath = path;
                    ProfileAvatarHelper.bindAvatar(avatarPreview, profile, context);
                })
        );
        root.addView(opt3);

        // Action Buttons Row (Padam, Batal, Simpan)
        LinearLayout actionsRow = new LinearLayout(context);
        actionsRow.setOrientation(LinearLayout.HORIZONTAL);
        actionsRow.setGravity(Gravity.CENTER_VERTICAL);
        actionsRow.setPadding(0, (int) (14 * density), 0, 0);

        List<ProfileManager.UserProfile> allProfs = ProfileManager.getAllProfiles(context);
        TextView btnDelete = new TextView(context);
        if (allProfs.size() > 1) {

            btnDelete.setText(ChildModeManager.local(context,"Delete profile","🗑️ Padam Profil","Hapus profil"));
            btnDelete.setTextColor(Design.CORAL); // Red
            btnDelete.setTextSize(13);
            btnDelete.setTypeface(context.getResources().getFont(R.font.outfit), android.graphics.Typeface.BOLD);
            btnDelete.setGravity(Gravity.CENTER);
            btnDelete.setPadding((int) (12 * density), (int) (8 * density), (int) (12 * density), (int) (8 * density));
            btnDelete.setFocusable(true);
            btnDelete.setClickable(true);
            btnDelete.setOnFocusChangeListener((v, hasFocus) -> {
                btnDelete.setTextColor(hasFocus ? 0xFFFF9B9B : Design.CORAL);
            });
            actionsRow.addView(btnDelete);

        }

        View spacer = new View(context);
        actionsRow.addView(spacer, new LinearLayout.LayoutParams(0, 1, 1f));

        TextView btnCancel = new TextView(context);
        btnCancel.setText(ChildModeManager.local(context,"Cancel","Batal","Batal"));
        btnCancel.setTextColor(Design.TEXT_MUTED);
        btnCancel.setTextSize(13.5f);
        btnCancel.setTypeface(context.getResources().getFont(R.font.outfit), android.graphics.Typeface.NORMAL);
        btnCancel.setGravity(Gravity.CENTER);
        btnCancel.setPadding((int) (16 * density), (int) (8 * density), (int) (16 * density), (int) (8 * density));
        btnCancel.setFocusable(true);
        btnCancel.setClickable(true);
        btnCancel.setOnFocusChangeListener((v, hasFocus) -> {
            btnCancel.setTextColor(hasFocus ? Design.TEXT : Design.TEXT_MUTED);
        });
        actionsRow.addView(btnCancel);

        TextView btnSave = new TextView(context);
        btnSave.setText(ChildModeManager.local(context,"Save","Simpan Perubahan","Simpan"));
        btnSave.setTextColor(Design.TEXT);
        btnSave.setTextSize(13.5f);
        btnSave.setTypeface(context.getResources().getFont(R.font.outfit), android.graphics.Typeface.BOLD);
        btnSave.setGravity(Gravity.CENTER);
        btnSave.setIncludeFontPadding(false);
        btnSave.setBackgroundResource(R.drawable.bg_dialog_btn);
        btnSave.setPadding((int) (22 * density), (int) (9 * density), (int) (22 * density), (int) (9 * density));
        btnSave.setFocusable(true);
        btnSave.setClickable(true);
        actionsRow.addView(btnSave, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        root.addView(actionsRow);

        builder.setView(scroll);
        AlertDialog dialog = builder.create();
        btnDelete.setOnClickListener(v->new AlertDialog.Builder(context)
                .setTitle(btnDelete.getText()).setMessage(profile.name)
                .setNegativeButton(android.R.string.cancel,null)
                .setPositiveButton(android.R.string.ok,(d,n)->{
                    if(!ProfileManager.deleteProfile(context,profile.id))return;
                    if(context instanceof MainActivity)((MainActivity)context).reloadTiles();
                    dialog.dismiss();
                    if(listener!=null)listener.onProfileSaved();
                }).show());

        btnCancel.setOnClickListener(v -> dialog.dismiss());

        btnSave.setOnClickListener(v -> {
            String newName = etName.getText().toString().trim();
            if (!newName.isEmpty()) {
                profile.name = newName;
            }
            if(cbChild.isChecked() && !ChildModeManager.enrolled(context)){
                ChildModeManager.configure(context,new ChildModeManager.PinCallback(){
                    public void onSuccess(){btnSave.performClick();}
                    public void onCancelled(){}
                });
                return;
            }
            profile.isChild = cbChild.isChecked();
            if(profile.isChild && profile.id.equals(ProfileManager.getActiveProfile(context).id)){
                ChildModeManager.setChildModeEnabled(context,true);
                if(context instanceof MainActivity)((MainActivity)context).reloadTiles();
            }
            ProfileManager.updateProfile(context, profile);
            Toast.makeText(context, ChildModeManager.local(context,"Profile saved","✨ Profil berjaya dikemaskini!","Profil disimpan"), Toast.LENGTH_SHORT).show();
            dialog.dismiss();
            if (listener != null) listener.onProfileSaved();
        });

        dialog.show();
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
            dialog.getWindow().setLayout(Math.round(680 * density), ViewGroup.LayoutParams.WRAP_CONTENT);
        }
    }

    private static View createOptionCard(
            Context context,
            String title,
            String subtitle,
            String btnText,
            float density,
            View.OnClickListener onClick
    ) {
        LinearLayout card = new LinearLayout(context);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setFocusable(true);
        card.setClickable(true);
        card.setClipChildren(false);
        card.setClipToPadding(false);
        card.setPadding((int) (16 * density), (int) (11 * density), (int) (16 * density), (int) (11 * density));

        GradientDrawable gd = new GradientDrawable();
        gd.setColor(Design.ink(0x18));
        gd.setCornerRadius(14 * density);
        gd.setStroke((int) (1.2f * density), Design.ink(0x22));
        card.setBackground(gd);

        LinearLayout textCol = new LinearLayout(context);
        textCol.setOrientation(LinearLayout.VERTICAL);

        TextView tvT = new TextView(context);
        tvT.setText(title);
        tvT.setTextSize(14f);
        tvT.setTextColor(Design.TEXT);
        tvT.setTypeface(context.getResources().getFont(R.font.outfit), android.graphics.Typeface.BOLD);
        textCol.addView(tvT);

        TextView tvS = new TextView(context);
        tvS.setText(subtitle);
        tvS.setTextSize(11.5f);
        tvS.setTextColor(Design.TEXT_MUTED);
        tvS.setPadding(0, (int) (2 * density), 0, 0);
        textCol.addView(tvS);

        card.addView(textCol, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView btn = new TextView(context);
        btn.setText(btnText);
        btn.setTextSize(12.5f);
        btn.setTextColor(Design.TEXT);
        btn.setTypeface(context.getResources().getFont(R.font.outfit), android.graphics.Typeface.BOLD);
        btn.setGravity(Gravity.CENTER);
        btn.setIncludeFontPadding(false);
        btn.setBackgroundResource(R.drawable.bg_dialog_btn);
        btn.setPadding((int) (16 * density), (int) (8 * density), (int) (16 * density), (int) (8 * density));

        LinearLayout.LayoutParams btnLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        btnLp.setMarginStart((int) (12 * density));
        card.addView(btn, btnLp);

        card.setOnFocusChangeListener((v, hasFocus) -> {
            gd.setColor(hasFocus ? Design.alpha(Design.ACCENT, 0x33) : Design.ink(0x18));
            gd.setStroke((int) (2.0f * density), hasFocus ? Design.ACCENT : Design.ink(0x22));
            btn.setTextColor(hasFocus ? Design.TEXT : Design.TEXT_MUTED);
        });

        card.setOnClickListener(onClick);

        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = (int) (6 * density);
        card.setLayoutParams(lp);
        return card;
    }
}
