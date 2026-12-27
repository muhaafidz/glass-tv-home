package com.gathin.tvhome;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.graphics.drawable.ColorDrawable;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.Window;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.function.IntConsumer;

/** A single column keeps every shortcut one Up or Down press away from its neighbour. */
final class DeckMenu extends LinearLayout {
    private final float unit;

    static Dialog show(Activity owner, String title, String[] options, int active, IntConsumer select) {
        return show(owner,title,options,active,select,Math.max(0,active));
    }
    static Dialog show(Activity owner,String title,String[] options,int active,IntConsumer select,int focus) {
        Dialog dialog=new Dialog(owner,android.R.style.Theme_Material_Dialog_NoActionBar);
        DeckMenu menu=new DeckMenu(owner,title,options,active,i->{
            dialog.dismiss();
            select.accept(i);
        });
        dialog.setContentView(menu);
        if(focus>=0 && focus<options.length)menu.getChildAt(focus+1).requestFocus();
        Window window=dialog.getWindow();
        window.setBackgroundDrawable(new ColorDrawable(0));
        window.setGravity(Gravity.END|Gravity.CENTER_VERTICAL);
        window.setDimAmount(.58f);
        dialog.show();
        window.setLayout(menu.px(390),WindowManager.LayoutParams.WRAP_CONTENT);
        window.getDecorView().setPadding(0,0,0,0);
        return dialog;
    }

    private int px(int n) { return Math.round(unit*n); }

    DeckMenu(Context context,String title,String[] options,int active,IntConsumer select) {
        super(context);
        unit=DeckStyle.unit(context);
        setOrientation(VERTICAL);
        setPadding(px(24),px(16),px(24),px(24));
        setBackground(DeckStyle.box(0xff0b1422,px(20),px(1),0xff304157));
        TextView header=line(title,24,62);
        header.setTextColor(0xffa9eedb);
        for(int i=0;i<options.length;i++) {
            int position=i;
            TextView row=line((i==active?"✓   ":"")+options[i],18,options.length>6?40:48);
            row.setFocusable(true);
            row.setOnFocusChangeListener((view,focused)->highlight(row,focused));
            row.setOnClickListener(v->select.accept(position));
            highlight(row,i==Math.max(0,active));
            if (i==Math.max(0,active)) row.requestFocus();
        }
    }

    private void highlight(TextView row,boolean focused) {
        row.setBackground(DeckStyle.box(focused?0xffa9eedb:0xff1b2b40,px(12),0,0));
        row.setTextColor(focused?0xff092538:0xffecf3ff);
    }

    private TextView line(String label,int size,int height) {
        TextView text=new TextView(getContext());
        text.setTypeface(getResources().getFont(R.font.outfit_bold));
        text.setTextSize(TypedValue.COMPLEX_UNIT_PX,px(size));
        text.setText(label);
        text.setSingleLine();
        text.setEllipsize(TextUtils.TruncateAt.END);
        text.setPadding(px(16),0,px(16),0);
        text.setGravity(Gravity.CENTER_VERTICAL);
        LayoutParams params=new LayoutParams(-1,px(height));
        params.topMargin=px(7);
        addView(text,params);
        return text;
    }
}
