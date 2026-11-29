package com.example.android.notepad;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ContentValues;
import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.widget.*;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

/** Explicit save/cancel avoids creating empty notes merely by opening the editor. */
public class NoteEditor extends Activity {
    private static final int EXPORT = 21;
    private Uri noteUri;
    private EditText title, body;
    private Spinner category;
    private CheckBox pinned, done;
    private String baseline = "", pendingExport;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.note_editor);
        NoteUi.insets(this);
        title = findViewById(R.id.title); body = findViewById(R.id.body);
        category = findViewById(R.id.category); pinned = findViewById(R.id.pinned); done = findViewById(R.id.done);
        String restoredUri = state == null ? null : state.getString("uri");
        noteUri = restoredUri != null ? Uri.parse(restoredUri) : getIntent().getData();
        if (noteUri != null) load();
        if (state != null) {
            title.setText(state.getString("draftTitle", "")); body.setText(state.getString("draftBody", ""));
            category.setSelection(state.getInt("category")); pinned.setChecked(state.getBoolean("pinned")); done.setChecked(state.getBoolean("done"));
            baseline = state.getString("baseline", ""); pendingExport = state.getString("export");
        } else baseline = snapshot();
        category.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener() {
            public void onItemSelected(AdapterView<?> parent, android.view.View v, int pos, long id) {
                boolean todo = "待办".equals(category.getSelectedItem().toString());
                done.setEnabled(todo);
                if (!todo) done.setChecked(false);
            }
            public void onNothingSelected(AdapterView<?> parent) { }
        });
        findViewById(R.id.save).setOnClickListener(v -> { if (save()) finish(); });
        findViewById(R.id.back).setOnClickListener(v -> leave());
        findViewById(R.id.delete).setEnabled(noteUri != null);
        findViewById(R.id.delete).setOnClickListener(v -> new AlertDialog.Builder(this).setTitle("删除笔记？")
                .setMessage("删除后无法恢复。").setNegativeButton("取消", null).setPositiveButton("删除", (dialog, which) -> {
                    try { getContentResolver().delete(noteUri, null, null); finish(); }
                    catch (RuntimeException error) { toast("删除失败，笔记仍保留"); }
                }).show());
        findViewById(R.id.export).setOnClickListener(v -> export());
    }

    private void load() {
        try (Cursor c = getContentResolver().query(noteUri, null, null, null, null)) {
            if (c == null || !c.moveToFirst()) { toast("笔记已不存在"); finish(); return; }
            title.setText(c.getString(c.getColumnIndexOrThrow("title"))); body.setText(c.getString(c.getColumnIndexOrThrow("note")));
            String cat = c.getString(c.getColumnIndexOrThrow("category"));
            String[] categories = getResources().getStringArray(R.array.categories);
            for (int i = 0; i < categories.length; i++) if (categories[i].equals(cat)) category.setSelection(i);
            pinned.setChecked(c.getInt(c.getColumnIndexOrThrow("pinned")) == 1);
            done.setChecked(c.getInt(c.getColumnIndexOrThrow("done")) == 1);
            ((TextView) findViewById(R.id.timestamps)).setText("创建 " + NoteUi.time(c.getLong(c.getColumnIndexOrThrow("created")))
                    + "\n修改 " + NoteUi.time(c.getLong(c.getColumnIndexOrThrow("modified"))));
        } catch (RuntimeException error) { toast("读取笔记失败"); finish(); }
    }

    private boolean save() {
        String heading = title.getText().toString().trim();
        if (heading.isEmpty()) { title.setError("请输入标题"); title.requestFocus(); return false; }
        ContentValues values = new ContentValues();
        values.put("title", heading); values.put("note", body.getText().toString());
        values.put("category", category.getSelectedItem().toString());
        values.put("pinned", pinned.isChecked() ? 1 : 0);
        values.put("done", category.getSelectedItem().toString().equals("待办") && done.isChecked() ? 1 : 0);
        try {
            if (noteUri == null) noteUri = getContentResolver().insert(NotePad.Notes.CONTENT_URI, values);
            else if (getContentResolver().update(noteUri, values, null, null) != 1) throw new IllegalStateException("Missing note");
            if (noteUri == null) throw new IllegalStateException("Insert failed");
            baseline = snapshot(); findViewById(R.id.delete).setEnabled(true); toast("已保存"); return true;
        } catch (RuntimeException error) { toast("保存失败，请重试"); return false; }
    }

    private String snapshot() {
        // Length-prefixed fields avoid delimiter collisions with arbitrary user content.
        String t = title.getText().toString(), b = body.getText().toString();
        return t.length() + ":" + t + b.length() + ":" + b + ":" + category.getSelectedItemPosition() + ":" + pinned.isChecked() + ":" + done.isChecked();
    }
    private void leave() {
        if (baseline.equals(snapshot())) { finish(); return; }
        new AlertDialog.Builder(this).setTitle("保存更改？").setMessage("尚未保存的内容会在离开后丢失。")
                .setNegativeButton("继续编辑", null).setNeutralButton("放弃", (d, w) -> finish())
                .setPositiveButton("保存", (d, w) -> { if (save()) finish(); }).show();
    }
    @Override public void onBackPressed() { leave(); }

    private void export() {
        if (!save()) return;
        pendingExport = title.getText() + "\n分类：" + category.getSelectedItem() + "\n导出时间：" + NoteUi.time(System.currentTimeMillis())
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
        state.putInt("category", category.getSelectedItemPosition()); state.putBoolean("pinned", pinned.isChecked());
        state.putBoolean("done", done.isChecked()); state.putString("baseline", baseline); state.putString("export", pendingExport);
    }
    private void toast(String text) { Toast.makeText(this, text, Toast.LENGTH_SHORT).show(); }
}
