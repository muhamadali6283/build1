package com.alvyron.tools;

import android.app.Activity;
import android.widget.*;

final class Ui {
    static LinearLayout page(Activity a, String title) {
        int p = Math.round(20 * a.getResources().getDisplayMetrics().density);
        ScrollView scroll = new ScrollView(a);
        scroll.setFitsSystemWindows(true);
        LinearLayout box = new LinearLayout(a);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(p, p, p, p);
        TextView t = new TextView(a);
        t.setText(title);
        t.setTextSize(26);
        box.addView(t);
        scroll.addView(box);
        a.setContentView(scroll);
        return box;
    }

    static Button button(LinearLayout box, String text, Runnable run) {
        Button b = new Button(box.getContext());
        b.setText(text);
        b.setOnClickListener(v -> run.run());
        box.addView(b);
        return b;
    }
}
