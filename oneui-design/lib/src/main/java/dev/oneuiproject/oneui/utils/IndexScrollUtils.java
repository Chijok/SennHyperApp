package dev.oneuiproject.oneui.utils;

import android.util.Log;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.indexscroll.widget.SeslIndexScrollView;

public class IndexScrollUtils {
    private static final String TAG = "IndexScrollUtils";

    public static void animateVisibility(@NonNull SeslIndexScrollView indexScroll,
                                          boolean visible) {
        if (indexScroll != null) {
            indexScroll.clearAnimation();
            indexScroll.animate().cancel();
            if (visible) {
                if (indexScroll.getVisibility() != View.VISIBLE) indexScroll.setAlpha(0f);
                // A GONE view cannot draw the legacy animation that used to reveal it.
                indexScroll.setVisibility(View.VISIBLE);
                indexScroll.animate().alpha(1f).setDuration(200).start();
            } else if (indexScroll.getVisibility() == View.VISIBLE) {
                indexScroll.animate().alpha(0f).setDuration(150)
                        .withEndAction(() -> indexScroll.setVisibility(View.INVISIBLE)).start();
            }
        } else {
            Log.e(TAG, "animateVisibility: indexScroll is null");
        }
    }
}
