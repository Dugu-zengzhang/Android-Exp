package com.example.android.notepad;

import android.content.Context;
import android.content.SharedPreferences;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.ImageView;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Central place for the note category set, their colors and icons. */
final class Categories {
    static final String NEW = "＋ 新建分类";
    static final String MANAGE = "管理分类";
    static final int[] CHOICES = {0xFF8B7AB8, 0xFF6FB3B8, 0xFFC08BB0, 0xFFA8A46B, 0xFF7F9F7F, 0xFFB88B6B};
    static final String[] ICONS = {"star", "heart", "book", "flag", "music", "home"};
    static final String DEFAULT_ICON = "star";

    private static final String PREFS = "categories";
    private static final String KEY = "custom";
    private static final List<String> DEFAULTS = Arrays.asList("未分类", "生活", "学习", "工作");

    private Categories() { }

    static List<String> defaults() { return new ArrayList<>(DEFAULTS); }

    static List<String> customs(Context context) {
        List<String> out = new ArrayList<>();
        for (String[] entry : entries(context)) out.add(entry[0]);
        return out;
    }

    static List<String> all(Context context) {
        List<String> out = defaults();
        out.addAll(customs(context));
        return out;
    }

    static void add(Context context, String name, int color) { add(context, name, color, DEFAULT_ICON); }

    static void add(Context context, String name, int color, String icon) {
        List<String[]> current = entries(context);
        for (int i = 0; i < current.size(); i++) if (current.get(i)[0].equals(name)) current.remove(i--);
        current.add(new String[]{name, Integer.toHexString(color), icon == null ? DEFAULT_ICON : icon});
        prefs(context).edit().putString(KEY, join(current)).apply();
    }

    static void remove(Context context, String name) {
        List<String[]> current = entries(context);
        for (int i = 0; i < current.size(); i++) if (current.get(i)[0].equals(name)) { current.remove(i); break; }
        prefs(context).edit().putString(KEY, join(current)).apply();
    }

    static void rename(Context context, String oldName, String newName) {
        List<String[]> current = entries(context);
        for (String[] entry : current) if (entry[0].equals(oldName)) { entry[0] = newName; break; }
        prefs(context).edit().putString(KEY, join(current)).apply();
    }

    static int color(Context context, String category) {
        switch (category) {
            case "未分类": return 0xFF9AA5A0;
            case "生活": return 0xFF7FA98B;
            case "学习": return 0xFF7A9BC4;
            case "工作": return 0xFFC49A6C;
            case "待办": return 0xFFC48080;
            default: return customColor(context, category);
        }
    }

    static int icon(Context context, String category) {
        switch (category) {
            case "生活": return R.drawable.ic_cat_life;
            case "学习": return R.drawable.ic_cat_study;
            case "工作": return R.drawable.ic_cat_work;
            case "待办": return R.drawable.ic_cat_todo;
            case "未分类": return R.drawable.ic_cat_uncat;
            default: return iconDrawable(customIcon(context, category));
        }
    }

    static int iconDrawable(String key) {
        switch (key == null ? "" : key) {
            case "heart": return R.drawable.ic_cat_heart;
            case "book": return R.drawable.ic_cat_book;
            case "flag": return R.drawable.ic_cat_flag;
            case "music": return R.drawable.ic_cat_music;
            case "home": return R.drawable.ic_cat_home;
            default: return R.drawable.ic_cat_custom;
        }
    }

    static ArrayAdapter<String> spinnerAdapter(Context context, List<String> items) {
        return new ArrayAdapter<String>(context, R.layout.item_category_spinner, items) {
            @Override public View getView(int position, View recycled, ViewGroup parent) {
                View row = render(position, recycled, parent);
                // Selected view has little horizontal room: keep the icon only in the dropdown.
                row.findViewById(R.id.cat_icon).setVisibility(View.GONE);
                return row;
            }
            @Override public View getDropDownView(int position, View recycled, ViewGroup parent) {
                return render(position, recycled, parent);
            }
            private View render(int position, View recycled, ViewGroup parent) {
                View row = recycled != null ? recycled : LayoutInflater.from(context).inflate(R.layout.item_category_spinner, parent, false);
                String name = getItem(position);
                ImageView iconView = (ImageView) row.findViewById(R.id.cat_icon);
                TextView label = (TextView) row.findViewById(R.id.cat_name);
                boolean isNew = NEW.equals(name);
                boolean isManage = MANAGE.equals(name);
                boolean isAll = "全部分类".equals(name);
                if (isNew || isManage) {
                    iconView.setVisibility(View.GONE);
                    label.setText(name);
                    label.setTextColor(0xFF236650);
                } else {
                    iconView.setVisibility(View.VISIBLE);
                    if (isAll) {
                        iconView.setImageResource(R.drawable.ic_cat_uncat);
                        iconView.setColorFilter(0xFF236650);
                        label.setText(name);
                        label.setTextColor(0xFF203B30);
                    } else {
                        iconView.setImageResource(icon(context, name));
                        iconView.setColorFilter(color(context, name));
                        label.setText(name);
                        label.setTextColor(color(context, name));
                    }
                }
                return row;
            }
        };
    }

    private static int customColor(Context context, String category) {
        for (String[] entry : entries(context)) {
            if (entry[0].equals(category)) {
                try { return (int) Long.parseLong(entry[1], 16); }
                catch (NumberFormatException ignored) { }
            }
        }
        return CHOICES[Math.abs(category.hashCode()) % CHOICES.length];
    }

    private static String customIcon(Context context, String category) {
        for (String[] entry : entries(context)) {
            if (entry[0].equals(category)) return entry.length > 2 ? entry[2] : DEFAULT_ICON;
        }
        return DEFAULT_ICON;
    }

    private static List<String[]> entries(Context context) {
        List<String[]> out = new ArrayList<>();
        String joined = prefs(context).getString(KEY, "");
        if (!joined.isEmpty()) for (String line : joined.split("\n")) {
            if (line.isEmpty()) continue;
            out.add(line.split("\\|", -1));
        }
        return out;
    }

    private static String join(List<String[]> entries) {
        StringBuilder builder = new StringBuilder();
        for (String[] entry : entries) {
            if (builder.length() > 0) builder.append('\n');
            builder.append(entry[0]).append('|').append(entry.length > 1 ? entry[1] : "").append('|').append(entry.length > 2 ? entry[2] : DEFAULT_ICON);
        }
        return builder.toString();
    }

    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }
}
