package com.alvyron.tools;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
public class MusicActionReceiver extends BroadcastReceiver {
 @Override public void onReceive(Context context, Intent intent) {
   String action = intent == null ? null : intent.getAction();
   if (action == null) return;
   Intent service = new Intent(context, MusicForegroundService.class).setAction(action);
   try {
     if (Build.VERSION.SDK_INT >= 26) context.startForegroundService(service); else context.startService(service);
   } catch (Exception ignored) {}
 }
}
