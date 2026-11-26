package com.gathin.tvhome;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Handler;
import android.os.Looper;

/**
 * Brings the home screen to the front after boot. Some MediaTek TVs (OnePlus Y Series) open their Live TV
 * app a couple of seconds after boot completes, covering home; as the default home app we may start it then.
 * Turn off with home_after_boot in res/values/config.xml.
 */
public class BootReceiver extends BroadcastReceiver {

    /** Live TV is opened about 2 s after boot completes; start home after it. */
    private static final long DELAY_MS = 5_000L;

    @Override
    public void onReceive(Context context, Intent intent) {
        if (!Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())) return;
        if (!context.getResources().getBoolean(R.bool.home_after_boot)) return;
        Context app = context.getApplicationContext();
        PendingResult result = goAsync();
        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            try {
                app.startActivity(new Intent(Intent.ACTION_MAIN)
                        .addCategory(Intent.CATEGORY_HOME)
                        .setPackage(app.getPackageName())
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            } catch (RuntimeException ignored) {
                // Background start refused or home missing: the Home button still works.
            } finally {
                result.finish();
            }
        }, DELAY_MS);
    }
}
