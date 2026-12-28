package com.alvyron.tools;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.widget.LinearLayout;

public class HomeActivity extends Activity {
    @Override public void onBackPressed() {
        moveTaskToBack(true);
    }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout box = Ui.page(this, "ALVYRON TOOLS");
        Ui.button(box, "Build APK", () -> startActivity(new Intent(this, BuildActivity.class)));
    }
}
