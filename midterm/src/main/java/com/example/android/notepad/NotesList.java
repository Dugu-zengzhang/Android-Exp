package com.example.android.notepad;

import android.app.Activity;
import android.content.Intent;
import android.content.ContentUris;
import android.database.Cursor;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.view.ViewGroup;
import android.widget.*;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Replaces the upstream ListActivity UI, retaining its ContentResolver/provider contract. */
public class NotesList extends Activity {
    private EditText search;
    private Spinner filter, sort;
    private TextView count, empty;
    private final List<Row> rows = new ArrayList<>();
    private final ExecutorService database = Executors.newSingleThreadExecutor();
    private int generation;
    private BaseAdapter adapter;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.notes_list);
        NoteUi.insets(this);
        search = findViewById(R.id.search);
        filter = findViewById(R.id.filter);
        sort = findViewById(R.id.sort);
        count = findViewById(R.id.count);
        empty = findViewById(R.id.empty);
        ListView list = findViewById(R.id.notes);
        adapter = new BaseAdapter() {
            public int getCount() { return rows.size(); }
            public Row getItem(int position) { return rows.get(position); }
            public long getItemId(int position) { return getItem(position).id; }
            public boolean hasStableIds() { return true; }
            public View getView(int position, View recycled, ViewGroup parent) {
                View view = recycled == null ? getLayoutInflater().inflate(R.layout.noteslist_item, parent, false) : recycled;
                Row row = getItem(position);
                ((TextView) view.findViewById(R.id.note_title)).setText((row.pinned ? "↑ " : "") + row.title);
                ((TextView) view.findViewById(R.id.note_preview)).setText(row.body.isEmpty() ? "（暂无正文）" : row.body);
                String status = row.category.equals("待办") ? (row.done ? " · 已完成" : " · 未完成") : "";
                ((TextView) view.findViewById(R.id.note_time)).setText(row.category + status + "\n修改于 " + NoteUi.time(row.modified));
                return view;
            }
        };
        list.setAdapter(adapter);
        list.setEmptyView(empty);
        list.setOnItemClickListener((parent, view, position, id) -> startActivity(
                new Intent(this, NoteEditor.class).setData(ContentUris.withAppendedId(NotePad.Notes.CONTENT_URI, id))));
        findViewById(R.id.add).setOnClickListener(v -> startActivity(new Intent(this, NoteEditor.class)));
        sort.setSelection(getPreferences(MODE_PRIVATE).getInt("sort", 0));
        search.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int start, int before, int after) { }
            public void onTextChanged(CharSequence s, int start, int before, int after) { refresh(); }
            public void afterTextChanged(Editable value) { }
        });
        AdapterView.OnItemSelectedListener selection = new AdapterView.OnItemSelectedListener() {
            public void onItemSelected(AdapterView<?> p, View v, int pos, long id) {
                getPreferences(MODE_PRIVATE).edit().putInt("sort", sort.getSelectedItemPosition()).apply();
                refresh();
            }
            public void onNothingSelected(AdapterView<?> p) { }
        };
        filter.setOnItemSelectedListener(selection);
        sort.setOnItemSelectedListener(selection);
    }

    @Override protected void onResume() { super.onResume(); refresh(); }
    private void refresh() {
        if (adapter == null || database.isShutdown()) return;
        int request = ++generation;
        String keyword = search.getText().toString().trim();
        String category = filter.getSelectedItemPosition() <= 0 ? "" : filter.getSelectedItem().toString();
        NoteQuery query = new NoteQuery(keyword, category, sort.getSelectedItemPosition());
        database.execute(() -> {
            List<Row> result = new ArrayList<>();
            try (Cursor cursor = getContentResolver().query(NotePad.Notes.CONTENT_URI, null, query.selection, query.args, query.order)) {
                if (cursor != null) while (cursor.moveToNext()) result.add(new Row(cursor));
                runOnUiThread(() -> {
                    if (isDestroyed() || request != generation) return;
                    rows.clear(); rows.addAll(result); adapter.notifyDataSetChanged();
                    count.setText("共 " + rows.size() + " 条笔记 · 置顶优先");
                    empty.setText(keyword.isEmpty() && category.isEmpty() ? "还没有笔记，写下第一条吧。" : "没有匹配的笔记，试试其他关键词或分类。");
                });
            } catch (RuntimeException error) {
                runOnUiThread(() -> { if (!isDestroyed() && request == generation) Toast.makeText(this, "读取失败，请重新打开笔记列表", Toast.LENGTH_LONG).show(); });
            }
        });
    }
    @Override protected void onDestroy() { generation++; database.shutdown(); super.onDestroy(); }

    private static class Row {
        long id, modified;
        String title, body, category;
        boolean pinned, done;
        Row(Cursor c) {
            id = c.getLong(c.getColumnIndexOrThrow("_id"));
            modified = c.getLong(c.getColumnIndexOrThrow("modified"));
            title = text(c, "title"); body = text(c, "note"); category = text(c, "category");
            pinned = c.getInt(c.getColumnIndexOrThrow("pinned")) == 1;
            done = c.getInt(c.getColumnIndexOrThrow("done")) == 1;
        }
        private static String text(Cursor c, String column) { String value = c.getString(c.getColumnIndexOrThrow(column)); return value == null ? "" : value; }
    }
}
