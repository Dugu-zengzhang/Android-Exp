package com.example.android.notepad;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.graphics.Insets;
import android.os.Build;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

final class NoteUi {
    private NoteUi() { }
    static String time(long millis) {
        return new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(new Date(millis));
    }
    static String modifiedTime(long millis) {
        long now = System.currentTimeMillis();
        long diff = Math.max(0, now - millis);
        if (diff < 5 * 60_000L) {
            long minutes = diff / 60_000L;
            return minutes <= 0 ? "刚刚" : minutes + " 分钟前";
        }
        Calendar nowCal = Calendar.getInstance();
        nowCal.setTimeInMillis(now);
        Calendar cal = Calendar.getInstance();
        cal.setTimeInMillis(millis);
        boolean sameDay = cal.get(Calendar.YEAR) == nowCal.get(Calendar.YEAR) && cal.get(Calendar.DAY_OF_YEAR) == nowCal.get(Calendar.DAY_OF_YEAR);
        if (sameDay) return "今天 " + new SimpleDateFormat("HH:mm", Locale.getDefault()).format(new Date(millis));
        if (cal.get(Calendar.YEAR) == nowCal.get(Calendar.YEAR)) return new SimpleDateFormat("M月d日", Locale.getDefault()).format(new Date(millis));
        return new SimpleDateFormat("yyyy年M月d日", Locale.getDefault()).format(new Date(millis));
    }
    static String remindTime(long millis) {
        return new SimpleDateFormat("M月d日 HH:mm", Locale.getDefault()).format(new Date(millis));
    }
    static int accent(Context context) {
        return context.getSharedPreferences("theme", Context.MODE_PRIVATE).getInt("accent", 0xFF1E4437);
    }
    static android.graphics.drawable.ColorDrawable zebraRow(int position) {
        return new android.graphics.drawable.ColorDrawable(position % 2 == 0 ? 0xFFFFFFFF : 0xFFE3EAE6);
    }
    static ArrayAdapter<String> textSpinnerAdapter(Context context, List<String> items) {
        return new ArrayAdapter<String>(context, R.layout.item_category_spinner, items) {
            @Override public View getView(int position, View recycled, ViewGroup parent) {
                return render(position, recycled, parent);
            }
            @Override public View getDropDownView(int position, View recycled, ViewGroup parent) {
                return render(position, recycled, parent);
            }
            private View render(int position, View recycled, ViewGroup parent) {
                View row = recycled != null ? recycled : LayoutInflater.from(context).inflate(R.layout.item_category_spinner, parent, false);
                ImageView icon = (ImageView) row.findViewById(R.id.cat_icon);
                TextView label = (TextView) row.findViewById(R.id.cat_name);
                icon.setVisibility(View.GONE);
                label.setText(getItem(position));
                label.setTextColor(0xFF203B30);
                return row;
            }
        };
    }
    static AlertDialog themed(Activity activity, AlertDialog.Builder builder) {
        AlertDialog dialog = builder.create();
        dialog.setOnShowListener(d -> {
            int accent = accent(activity);
            Button pos = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
            Button neg = dialog.getButton(AlertDialog.BUTTON_NEGATIVE);
            Button neu = dialog.getButton(AlertDialog.BUTTON_NEUTRAL);
            if (pos != null) pos.setTextColor(accent);
            if (neg != null) neg.setTextColor(accent);
            if (neu != null) neu.setTextColor(accent);
            android.widget.TextView title = dialog.getWindow().findViewById(16908310); // android.R.id.alertTitle
            if (title != null) title.setTextColor(accent);
        });
        dialog.show();
        return dialog;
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
