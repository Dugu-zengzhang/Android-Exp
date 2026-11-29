package com.example.android.notepad;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ContentValues;
import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.*;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/** Explicit save/cancel avoids creating empty notes merely by opening the editor. */
public class NoteEditor extends Activity {
    private static final int EXPORT = 21;
    private Uri noteUri;
    private EditText title, body;
    private Spinner category;
    private String baseline = "", pendingExport;
    private String categoryName = "未分类";
    private int lastCategoryPos;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.note_editor);
        NoteUi.insets(this);
        title = findViewById(R.id.title); body = findViewById(R.id.body);
        category = findViewById(R.id.category);
        setupCategories();
        category.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener() {
            public void onItemSelected(AdapterView<?> parent, android.view.View v, int pos, long id) {
                String selected = category.getSelectedItem() == null ? "" : category.getSelectedItem().toString();
                if (Categories.NEW.equals(selected)) {
                    category.setSelection(lastCategoryPos);
                    promptNewCategory();
                    return;
                }
                if (Categories.MANAGE.equals(selected)) {
                    category.setSelection(lastCategoryPos);
                    manageCategories();
                    return;
                }
                lastCategoryPos = pos;
                categoryName = selected;
            }
            public void onNothingSelected(AdapterView<?> parent) { }
        });
        String restoredUri = state == null ? null : state.getString("uri");
        noteUri = restoredUri != null ? Uri.parse(restoredUri) : getIntent().getData();
        if (noteUri != null) load();
        if (state != null) {
            title.setText(state.getString("draftTitle", "")); body.setText(state.getString("draftBody", ""));
            categoryName = state.getString("category", "未分类");
            baseline = state.getString("baseline", ""); pendingExport = state.getString("export");
        } else baseline = snapshot();
        updateCategory();
        findViewById(R.id.save).setOnClickListener(v -> { if (save()) finish(); });
        findViewById(R.id.back).setOnClickListener(v -> leave());
        findViewById(R.id.more).setOnClickListener(this::showMore);
        applyTheme();
    }

    private void applyTheme() {
        android.content.SharedPreferences prefs = getSharedPreferences("theme", MODE_PRIVATE);
        int color = prefs.getInt("color", 0xFFF5F4EF);
        int accent = prefs.getInt("accent", 0xFF1E4437);
        findViewById(R.id.root).setBackgroundColor(color);
        findViewById(R.id.title_divider).setBackgroundColor(accent);
        ((Button) findViewById(R.id.back)).setTextColor(accent);
        ((Button) findViewById(R.id.save)).setTextColor(accent);
        ((Button) findViewById(R.id.save)).setCompoundDrawableTintList(android.content.res.ColorStateList.valueOf(accent));
        ((android.widget.ImageButton) findViewById(R.id.more)).setColorFilter(accent);
    }

    private void load() {
        try (Cursor c = getContentResolver().query(noteUri, null, null, null, null)) {
            if (c == null || !c.moveToFirst()) { toast("笔记已不存在"); finish(); return; }
            title.setText(c.getString(c.getColumnIndexOrThrow("title"))); body.setText(c.getString(c.getColumnIndexOrThrow("note")));
            String cat = c.getString(c.getColumnIndexOrThrow("category"));
            categoryName = (cat == null || cat.isEmpty()) ? "未分类" : cat;
            ((TextView) findViewById(R.id.timestamps)).setText("创建 " + NoteUi.time(c.getLong(c.getColumnIndexOrThrow("created")))
                    + "\n修改 " + NoteUi.time(c.getLong(c.getColumnIndexOrThrow("modified"))));
        } catch (RuntimeException error) { toast("读取笔记失败"); finish(); }
    }

    private void setupCategories() {
        List<String> items = new ArrayList<>(Categories.all(this));
        items.add(Categories.NEW);
        items.add(Categories.MANAGE);
        category.setAdapter(Categories.spinnerAdapter(this, items));
    }

    private void updateCategory() {
        int index = Categories.all(this).indexOf(categoryName);
        category.setSelection(index >= 0 ? index : 0);
    }

    private void promptNewCategory() {
        android.widget.EditText input = new android.widget.EditText(this);
        input.setSingleLine(true);
        input.setHint("分类名称");
        int pad = (int) (16 * getResources().getDisplayMetrics().density);
        input.setPadding(pad, pad, pad, pad);

        final int[] selectedColor = {Categories.CHOICES[0]};
        final String[] iconKey = {Categories.DEFAULT_ICON};
        final List<View> swatchViews = new ArrayList<>();
        final List<android.widget.ImageView> iconViews = new ArrayList<>();
        LinearLayout swatches = new LinearLayout(this);
        swatches.setOrientation(LinearLayout.HORIZONTAL);
        swatches.setPadding(0, pad, 0, 0);
        int sw = (int) (36 * getResources().getDisplayMetrics().density);
        int gap = (int) (12 * getResources().getDisplayMetrics().density);
        for (int color : Categories.CHOICES) {
            View dot = new View(this);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(sw, sw);
            lp.setMarginEnd(gap);
            dot.setLayoutParams(lp);
            android.graphics.drawable.GradientDrawable bg = new android.graphics.drawable.GradientDrawable();
            bg.setShape(android.graphics.drawable.GradientDrawable.OVAL);
            bg.setColor(color);
            dot.setBackground(bg);
            dot.setTag(color);
            dot.setOnClickListener(v -> {
                selectedColor[0] = (int) v.getTag();
                for (View s : swatchViews) ((android.graphics.drawable.GradientDrawable) s.getBackground()).setStroke(0, 0);
                ((android.graphics.drawable.GradientDrawable) v.getBackground()).setStroke((int) (3 * getResources().getDisplayMetrics().density), 0xFF555555);
            });
            swatches.addView(dot);
            swatchViews.add(dot);
        }
        if (!swatchViews.isEmpty()) {
            ((android.graphics.drawable.GradientDrawable) swatchViews.get(0).getBackground()).setStroke((int) (3 * getResources().getDisplayMetrics().density), 0xFF555555);
        }

        LinearLayout iconRow = new LinearLayout(this);
        iconRow.setOrientation(LinearLayout.HORIZONTAL);
        iconRow.setPadding(0, pad, 0, 0);
        int isz = (int) (34 * getResources().getDisplayMetrics().density);
        for (final String key : Categories.ICONS) {
            android.widget.ImageView iv = new android.widget.ImageView(this);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(isz, isz);
            lp.setMarginEnd(gap);
            iv.setLayoutParams(lp);
            iv.setImageResource(Categories.iconDrawable(key));
            iv.setColorFilter(0xFF666666);
            int ip = (int) (7 * getResources().getDisplayMetrics().density);
            iv.setPadding(ip, ip, ip, ip);
            iv.setBackground(makeIconBg(false));
            iv.setOnClickListener(v -> {
                iconKey[0] = key;
                for (android.widget.ImageView x : iconViews) x.setBackground(makeIconBg(false));
                iv.setBackground(makeIconBg(true));
            });
            iconRow.addView(iv);
            iconViews.add(iv);
        }
        if (!iconViews.isEmpty()) iconViews.get(0).setBackground(makeIconBg(true));

        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(pad, pad, pad, pad);
        box.addView(input);
        box.addView(swatches);
        box.addView(iconRow);

        NoteUi.themed(this, new AlertDialog.Builder(this).setTitle("新建分类").setView(box)
                .setNegativeButton("取消", null)
                .setPositiveButton("确定", (dialog, which) -> {
                    String name = input.getText().toString().trim();
                    if (name.isEmpty()) { toast("请输入分类名称"); return; }
                    if (Categories.NEW.equals(name) || Categories.all(this).contains(name)) { toast("该分类已存在"); return; }
                    Categories.add(this, name, selectedColor[0], iconKey[0]);
                    categoryName = name;
                    setupCategories();
                    updateCategory();
                }));
    }

    private android.graphics.drawable.GradientDrawable makeIconBg(boolean selected) {
        android.graphics.drawable.GradientDrawable bg = new android.graphics.drawable.GradientDrawable();
        bg.setShape(android.graphics.drawable.GradientDrawable.RECTANGLE);
        bg.setCornerRadius(8 * getResources().getDisplayMetrics().density);
        bg.setColor(0xFFF1F1F1);
        if (selected) bg.setStroke((int) (3 * getResources().getDisplayMetrics().density), 0xFF236650);
        return bg;
    }

    private void manageCategories() {
        List<String> items = new ArrayList<>(Categories.all(this));
        ListView list = new ListView(this);
        list.setDividerHeight(0);
        BaseAdapter adapter = new BaseAdapter() {
            public int getCount() { return items.size(); }
            public Object getItem(int i) { return items.get(i); }
            public long getItemId(int i) { return i; }
            public View getView(int i, View recycled, ViewGroup parent) {
                View row = recycled != null ? recycled : getLayoutInflater().inflate(R.layout.item_category_spinner, parent, false);
                String name = items.get(i);
                ImageView icon = (ImageView) row.findViewById(R.id.cat_icon);
                TextView label = (TextView) row.findViewById(R.id.cat_name);
                boolean isCustom = !Categories.defaults().contains(name);
                row.setBackground(NoteUi.zebraRow(i));
                icon.setVisibility(View.VISIBLE);
                icon.setImageResource(Categories.icon(NoteEditor.this, name));
                icon.setColorFilter(Categories.color(NoteEditor.this, name));
                label.setText(isCustom ? name + "（长按管理）" : name);
                label.setTextColor(Categories.color(NoteEditor.this, name));
                return row;
            }
        };
        list.setAdapter(adapter);
        list.setOnItemLongClickListener((parent, view, i, id) -> {
            String name = items.get(i);
            if (Categories.defaults().contains(name)) { toast("默认分类不可修改或删除"); return true; }
            showManageCategoryMenu(name);
            return true;
        });
        NoteUi.themed(this, new AlertDialog.Builder(this).setTitle("管理分类").setView(list)
                .setNegativeButton("关闭", null));
    }

    private void showManageCategoryMenu(String name) {
        new AlertDialog.Builder(this).setTitle(name)
                .setItems(new String[]{"修改", "删除"}, (d, which) -> {
                    if (which == 0) renameCategory(name); else deleteCategory(name);
                }).show();
    }

    private void renameCategory(String name) {
        android.widget.EditText input = new android.widget.EditText(this);
        input.setSingleLine(true); input.setText(name); input.setSelectAllOnFocus(true);
        int pad = (int) (16 * getResources().getDisplayMetrics().density);
        input.setPadding(pad, pad, pad, pad);
        new AlertDialog.Builder(this).setTitle("修改分类").setView(input)
                .setNegativeButton("取消", null)
                .setPositiveButton("确定", (d, w) -> {
                    String newName = input.getText().toString().trim();
                    if (newName.isEmpty() || newName.equals(name)) return;
                    if (Categories.all(this).contains(newName)) { toast("该分类已存在"); return; }
                    Categories.rename(this, name, newName);
                    reassignNotes(name, newName);
                    if (categoryName.equals(name)) categoryName = newName;
                    setupCategories(); updateCategory();
                }).show();
    }

    private void deleteCategory(String name) {
        new AlertDialog.Builder(this).setTitle("删除分类「" + name + "」")
                .setMessage("删除后，该分类下的笔记会移到「未分类」。")
                .setNegativeButton("取消", null)
                .setPositiveButton("删除", (d, w) -> {
                    Categories.remove(this, name);
                    reassignNotes(name, "未分类");
                    if (categoryName.equals(name)) categoryName = "未分类";
                    setupCategories(); updateCategory();
                }).show();
    }

    private void reassignNotes(String fromCategory, String toCategory) {
        try {
            ContentValues v = new ContentValues();
            v.put("category", toCategory);
            getContentResolver().update(NotePad.Notes.CONTENT_URI, v, "category = ?", new String[]{fromCategory});
        } catch (RuntimeException error) { toast("移动笔记失败"); }
    }

    private boolean save() {
        String heading = title.getText().toString().trim();
        if (heading.isEmpty()) { title.setError("请输入标题"); title.requestFocus(); return false; }
        ContentValues values = new ContentValues();
        values.put("title", heading); values.put("note", body.getText().toString());
        values.put("category", categoryName);
        try {
            if (noteUri == null) noteUri = getContentResolver().insert(NotePad.Notes.CONTENT_URI, values);
            else if (getContentResolver().update(noteUri, values, null, null) != 1) throw new IllegalStateException("Missing note");
            if (noteUri == null) throw new IllegalStateException("Insert failed");
            baseline = snapshot(); toast("已保存"); return true;
        } catch (RuntimeException error) { toast("保存失败，请重试"); return false; }
    }

    private String snapshot() {
        // Length-prefixed fields avoid delimiter collisions with arbitrary user content.
        String t = title.getText().toString(), b = body.getText().toString();
        return t.length() + ":" + t + b.length() + ":" + b + ":" + categoryName;
    }
    private void leave() {
        if (baseline.equals(snapshot())) { finish(); return; }
        new AlertDialog.Builder(this).setTitle("保存更改？").setMessage("尚未保存的内容会在离开后丢失。")
                .setNegativeButton("继续编辑", null).setNeutralButton("放弃", (d, w) -> finish())
                .setPositiveButton("保存", (d, w) -> { if (save()) finish(); }).show();
    }
    @Override public void onBackPressed() { leave(); }

    private void showMore(View anchor) {
        android.widget.PopupMenu menu = new android.widget.PopupMenu(this, anchor);
        menu.inflate(R.menu.editor_menu);
        android.view.MenuItem deleteItem = menu.getMenu().findItem(R.id.menu_delete);
        deleteItem.setEnabled(noteUri != null);
        android.text.SpannableString redDelete = new android.text.SpannableString(getString(R.string.delete));
        redDelete.setSpan(new android.text.style.ForegroundColorSpan(0xFFC0392B), 0, redDelete.length(), 0);
        deleteItem.setTitle(redDelete);
        menu.setOnMenuItemClickListener(item -> {
            int id = item.getItemId();
            if (id == R.id.menu_copy) copy();
            else if (id == R.id.menu_share) share();
            else if (id == R.id.menu_count) count();
            else if (id == R.id.menu_export) export();
            else if (id == R.id.menu_delete) confirmDelete();
            else return false;
            return true;
        });
        menu.show();
    }

    private void confirmDelete() {
        new AlertDialog.Builder(this).setTitle("删除笔记？")
                .setMessage("删除后无法恢复。").setNegativeButton("取消", null)
                .setPositiveButton("删除", (dialog, which) -> {
                    try { getContentResolver().delete(noteUri, null, null); finish(); }
                    catch (RuntimeException error) { toast("删除失败，笔记仍保留"); }
                }).show();
    }

    private void copy() {
        String text = (title.getText().toString().trim() + "\n\n" + body.getText().toString()).trim();
        if (text.isEmpty()) { toast("内容为空"); return; }
        android.content.ClipboardManager cm = (android.content.ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
        cm.setPrimaryClip(android.content.ClipData.newPlainText("note", text));
        toast("已复制全文");
    }

    private void share() {
        String text = (title.getText().toString().trim() + "\n\n" + body.getText().toString()).trim();
        if (text.isEmpty()) { toast("内容为空"); return; }
        Intent intent = new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text);
        try { startActivity(Intent.createChooser(intent, "分享笔记")); }
        catch (android.content.ActivityNotFoundException error) { toast("设备未提供分享服务"); }
    }

    private void count() {
        int t = title.getText().toString().length(), b = body.getText().toString().length();
        new AlertDialog.Builder(this).setTitle("字数统计")
                .setMessage("标题 " + t + " 字符，正文 " + b + " 字符，共 " + (t + b) + " 字符。")
                .setPositiveButton("知道了", null).show();
    }

    private void export() {
        if (!save()) return;
        pendingExport = title.getText() + "\n分类：" + categoryName + "\n导出时间：" + NoteUi.time(System.currentTimeMillis())
                + "\n\n" + body.getText() + "\n";
        Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("text/plain")
                .putExtra(Intent.EXTRA_TITLE, title.getText().toString().replaceAll("[\\\\/:*?\"<>|]", "_") + ".txt");
        try { startActivityForResult(intent, EXPORT); }
        catch (android.content.ActivityNotFoundException error) { toast("设备未提供文件保存服务"); }
    }
    @Override protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request, result, data);
        if (request != EXPORT || result != RESULT_OK || data == null || data.getData() == null || pendingExport == null) return;
        try (OutputStream stream = getContentResolver().openOutputStream(data.getData(), "wt")) {
            if (stream == null) throw new java.io.IOException("No stream");
            stream.write(pendingExport.getBytes(StandardCharsets.UTF_8)); pendingExport = null; toast("已导出 UTF-8 文本");
        } catch (java.io.IOException | SecurityException error) { toast("导出失败，请重新选择保存位置"); }
    }
    @Override protected void onSaveInstanceState(Bundle state) {
        super.onSaveInstanceState(state);
        if (noteUri != null) state.putString("uri", noteUri.toString());
        state.putString("draftTitle", title.getText().toString()); state.putString("draftBody", body.getText().toString());
        state.putString("category", categoryName); state.putString("baseline", baseline); state.putString("export", pendingExport);
    }
    private void toast(String text) { Toast.makeText(this, text, Toast.LENGTH_SHORT).show(); }
}
