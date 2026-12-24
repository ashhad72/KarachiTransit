package cmd.scdproject.app;

import android.app.Application;
import android.content.Context;
import androidx.appcompat.app.AppCompatDelegate;

public final class TransitApplication extends Application {
    private static final int[] MODES = {AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM,
            AppCompatDelegate.MODE_NIGHT_NO, AppCompatDelegate.MODE_NIGHT_YES};

    @Override public void onCreate() {
        super.onCreate();
        AppCompatDelegate.setDefaultNightMode(MODES[appearance(this)]);
    }

    public static int appearance(Context context) {
        int mode = context.getSharedPreferences("appearance", MODE_PRIVATE).getInt("choice", 0);
        return mode >= 0 && mode < MODES.length ? mode : 0;
    }

    public static void choose(Context context, int mode) {
        context.getSharedPreferences("appearance", MODE_PRIVATE).edit().putInt("choice",mode).apply();
        AppCompatDelegate.setDefaultNightMode(MODES[mode]);
    }
}
