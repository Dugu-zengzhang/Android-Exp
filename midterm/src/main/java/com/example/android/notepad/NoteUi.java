package com.example.android.notepad;

import android.app.Activity;
import android.graphics.Insets;
import android.os.Build;
import android.view.View;
import android.view.WindowInsets;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

final class NoteUi {
    private NoteUi() { }
    static String time(long millis) {
        return new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(new Date(millis));
    }
    static void insets(Activity activity) {
        View root = activity.findViewById(R.id.root);
        int l = root.getPaddingLeft(), t = root.getPaddingTop();
        int r = root.getPaddingRight(), b = root.getPaddingBottom();
        // Android 15 enforces edge-to-edge for target 35. Include IME for the editor.
        if (Build.VERSION.SDK_INT >= 35) {
            root.setOnApplyWindowInsetsListener((v, windowInsets) -> {
                Insets insets = windowInsets.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.ime());
                v.setPadding(l + insets.left, t + insets.top, r + insets.right, b + insets.bottom);
                return windowInsets;
            });
            root.requestApplyInsets();
        }
    }
}
