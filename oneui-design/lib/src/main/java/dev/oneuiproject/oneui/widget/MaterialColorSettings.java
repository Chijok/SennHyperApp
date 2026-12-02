package dev.oneuiproject.oneui.widget;

import android.app.Activity;
import android.content.Context;
import android.graphics.drawable.ColorDrawable;

import androidx.annotation.NonNull;
import androidx.preference.PreferenceManager;

import dev.oneuiproject.oneui.design.R;

/** App-wide switch between native device theming and the custom One UI colors. */
public final class MaterialColorSettings {
    public static final String KEY = "global_use_color_palette";

    private MaterialColorSettings() { }

    public static boolean isEnabled(@NonNull Context context) {
        // The old off state already followed Samsung's OS theme. Preserve it on upgrade.
        return PreferenceManager.getDefaultSharedPreferences(context).getBoolean(KEY, true);
    }

    public static void setEnabled(@NonNull Context context, boolean enabled) {
        PreferenceManager.getDefaultSharedPreferences(context).edit()
                .putBoolean(KEY, enabled).apply();
    }

    /** Call before inflating an activity's views. A recreated activity picks up changes. */
    public static void applyTheme(@NonNull Activity activity) {
        OneUIPalette.migrateDefaults(activity);
        // Keep the device's native SESL theme when enabled; do not replace it with Monet.
        if (!isEnabled(activity))
            activity.getTheme().applyStyle(R.style.OneUICustomPaletteOverlay, true);
        updateWindowColors(activity);
        android.view.View decor = activity.getWindow().getDecorView();
        if (!Boolean.TRUE.equals(decor.getTag(R.id.oui_window_palette_attached))) {
            decor.setTag(R.id.oui_window_palette_attached, true);
            OneUIPalette.observeChanges(decor, () -> updateWindowColors(activity));
        }
    }

    private static void updateWindowColors(Activity activity) {
        int background = OneUIPalette.get(activity, OneUIPalette.BACKGROUND);
        activity.getWindow().setBackgroundDrawable(new ColorDrawable(background));
        activity.getWindow().setStatusBarColor(background);
        activity.getWindow().setNavigationBarColor(background);
        androidx.core.view.WindowInsetsControllerCompat bars =
                androidx.core.view.WindowCompat.getInsetsController(activity.getWindow(),
                        activity.getWindow().getDecorView());
        boolean lightBackground = androidx.core.graphics.ColorUtils.calculateLuminance(background) > .179;
        bars.setAppearanceLightStatusBars(lightBackground);
        bars.setAppearanceLightNavigationBars(lightBackground);
    }

    /** Resolves the active primary color for components that draw their own selection surface. */
    public static int accentColor(@NonNull Context context, int fallback) {
        return OneUIPalette.get(context, OneUIPalette.PRIMARY);
    }
}
