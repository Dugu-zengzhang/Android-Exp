package com.example.android.notepad;

import android.app.Activity;
import android.app.AlarmManager;
import android.app.AlertDialog;
import android.app.PendingIntent;
import android.content.ContentUris;
import android.content.ContentValues;
import android.content.Intent;
import android.database.Cursor;
import android.os.Bundle;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.View;
import android.view.ViewGroup;
import android.widget.*;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Replaces the upstream ListActivity UI, retaining its ContentResolver/provider contract. */
public class NotesList extends Activity {
    public static final String EXTRA_PIN_ID = "pin_id";
    private EditText search;
    private Spinner filter, sort;
    private TextView count, empty;
    private final List<Row> rows = new ArrayList<>();
    private final ExecutorService database = Executors.newSingleThreadExecutor();
    private int generation;
    private BaseAdapter adapter;
    private int mode; // 0 normal, 1 recently deleted, 2 favorites
    private boolean batchMode;
    private boolean ascending;
    private int lastFilterPos;
    private final Set<Long> selected = new HashSet<>();
    private View root;
    private TextView add;
    private LinearLayout batchBar;
    private Button batchDeleteBtn, batchCategoryBtn;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.notes_list);
        NoteUi.insets(this);
        root = findViewById(R.id.root);
        applyTheme();
        search = findViewById(R.id.search);
        filter = findViewById(R.id.filter);
        setupFilter();
        sort = findViewById(R.id.sort);
        sort.setAdapter(NoteUi.textSpinnerAdapter(this, java.util.Arrays.asList(getResources().getStringArray(R.array.sorts))));
        count = findViewById(R.id.count);
        empty = findViewById(R.id.empty);
        add = findViewById(R.id.add);
        batchBar = findViewById(R.id.batch_bar);
        findViewById(R.id.more_menu).setOnClickListener(this::showMoreMenu);
        batchDeleteBtn = findViewById(R.id.batch_delete);
        batchCategoryBtn = findViewById(R.id.batch_category);
        batchDeleteBtn.setOnClickListener(v -> { if (mode == 1) batchRestore(); else batchDelete(); });
        batchCategoryBtn.setOnClickListener(v -> { if (mode == 1) batchPermanentDelete(); else batchChangeCategory(); });
        findViewById(R.id.batch_cancel).setOnClickListener(v -> exitBatchMode());
        ListView list = findViewById(R.id.notes);
        adapter = new BaseAdapter() {
            public int getCount() { return rows.size(); }
            public Row getItem(int position) { return rows.get(position); }
            public long getItemId(int position) { return getItem(position).id; }
            public boolean hasStableIds() { return true; }
            public View getView(int position, View recycled, ViewGroup parent) {
                View view = recycled == null ? getLayoutInflater().inflate(R.layout.noteslist_item, parent, false) : recycled;
                Row row = getItem(position);
                TextView titleView = (TextView) view.findViewById(R.id.note_title);
                titleView.setText(row.title);
                view.findViewById(R.id.note_pin).setVisibility(row.pinned ? View.VISIBLE : View.GONE);
                ((CheckBox) view.findViewById(R.id.note_check)).setVisibility(batchMode ? View.VISIBLE : View.GONE);
                ((CheckBox) view.findViewById(R.id.note_check)).setChecked(selected.contains(row.id));
                ImageView favView = (ImageView) view.findViewById(R.id.note_fav);
                favView.setVisibility(row.favorite ? View.VISIBLE : View.GONE);
                favView.setColorFilter(0xFFF2C94C);
                TextView previewView = (TextView) view.findViewById(R.id.note_preview);
                previewView.setText(row.body.isEmpty() ? "（暂无正文）" : row.body);
                ImageView todoView = (ImageView) view.findViewById(R.id.note_todo);
                boolean completed = row.done == 2;
                if (row.done == 0) {
                    todoView.setVisibility(View.GONE);
                } else if (row.done == 1) {
                    todoView.setVisibility(View.VISIBLE);
                    todoView.setImageResource(R.drawable.ic_todo_open);
                    todoView.setOnClickListener(v -> showCompleteTodoDialog(row.id));
                } else {
                    todoView.setVisibility(View.VISIBLE);
                    todoView.setImageResource(R.drawable.ic_todo_done);
                    todoView.setOnClickListener(v -> confirmCancelComplete(row.id));
                }
                titleView.setTextColor(completed ? 0xFF9AA5A0 : 0xFF203B30);
                previewView.setTextColor(completed ? 0xFF9AA5A0 : 0xFF59675F);
                if (completed) {
                    titleView.setPaintFlags(titleView.getPaintFlags() | android.graphics.Paint.STRIKE_THRU_TEXT_FLAG);
                    previewView.setPaintFlags(previewView.getPaintFlags() | android.graphics.Paint.STRIKE_THRU_TEXT_FLAG);
                } else {
                    titleView.setPaintFlags(titleView.getPaintFlags() & ~android.graphics.Paint.STRIKE_THRU_TEXT_FLAG);
                    previewView.setPaintFlags(previewView.getPaintFlags() & ~android.graphics.Paint.STRIKE_THRU_TEXT_FLAG);
                }
                int color = Categories.color(NotesList.this, row.category);
                view.findViewById(R.id.color_bar).setBackgroundColor(color);
                ImageView iconView = (ImageView) view.findViewById(R.id.note_category_icon);
                iconView.setImageResource(Categories.icon(NotesList.this, row.category));
                iconView.setColorFilter(color);
                TextView categoryView = (TextView) view.findViewById(R.id.note_category);
                categoryView.setText(row.category);
                categoryView.setTextColor(color);
                TextView timeView = (TextView) view.findViewById(R.id.note_time);
                if (mode == 1) {
                    long left = row.deletedAt + 30L * 24 * 3600_000L - System.currentTimeMillis();
                    int days = Math.max(0, (int) (left / (24L * 3600_000L)));
                    timeView.setText("剩余 " + days + " 天后永久删除");
                } else {
                    String text = "修改于 " + NoteUi.modifiedTime(row.modified);
                    if (row.done >= 1 && row.remindAt > 0) {
                        text += " · 提醒 " + NoteUi.remindTime(row.remindAt);
                    }
                    timeView.setText(text);
                }
                return view;
            }
        };
        list.setAdapter(adapter);
        list.setEmptyView(empty);
        list.setOnItemClickListener((parent, view, position, id) -> {
            Row row = (Row) adapter.getItem(position);
            if (batchMode) { toggleSelection(row.id); return; }
            if (mode == 1) { showRestoreDialog(row); return; }
            startActivity(new Intent(this, NoteEditor.class).setData(ContentUris.withAppendedId(NotePad.Notes.CONTENT_URI, row.id)));
        });
        list.setOnItemLongClickListener((parent, view, position, id) -> {
            if (batchMode) return true;
            showNoteMenu(view, (Row) adapter.getItem(position));
            return true;
        });
        add.setOnClickListener(v -> startActivity(new Intent(this, NoteEditor.class)));
        sort.setSelection(getPreferences(MODE_PRIVATE).getInt("sort", 0));
        ascending = getPreferences(MODE_PRIVATE).getBoolean("ascending", false);
        findViewById(R.id.sort_order).setOnClickListener(v -> {
            ascending = !ascending;
            getPreferences(MODE_PRIVATE).edit().putBoolean("ascending", ascending).apply();
            refresh();
        });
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
        sort.setOnItemSelectedListener(selection);
        filter.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            public void onItemSelected(AdapterView<?> p, View v, int pos, long id) {
                String selected = filter.getSelectedItem() == null ? "" : filter.getSelectedItem().toString();
                if (Categories.NEW.equals(selected)) {
                    filter.setSelection(lastFilterPos);
                    promptNewCategory(name -> { setupFilter(); refresh(); });
                    return;
                }
                if (Categories.MANAGE.equals(selected)) {
                    filter.setSelection(lastFilterPos);
                    manageCategories();
                    return;
                }
                lastFilterPos = pos;
                refresh();
            }
            public void onNothingSelected(AdapterView<?> p) { }
        });
        seedIfEmpty();
        handlePinExtra();
    }

    @Override protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handlePinExtra();
    }

    private void handlePinExtra() {
        long id = getIntent().getLongExtra(EXTRA_PIN_ID, -1);
        if (id < 0) return;
        getIntent().removeExtra(EXTRA_PIN_ID);
        ContentValues v = new ContentValues();
        v.put("pinned", 1);
        getContentResolver().update(ContentUris.withAppendedId(NotePad.Notes.CONTENT_URI, id), v, null, null);
    }

    @Override protected void onResume() { super.onResume(); purgeDeleted(); applyTheme(); setupFilter(); refresh(); }
    @Override public void onBackPressed() {
        if (batchMode) { exitBatchMode(); return; }
        if (mode != 0) { switchMode(0); return; }
        super.onBackPressed();
    }
    private void refresh() {
        if (adapter == null || database.isShutdown()) return;
        int request = ++generation;
        String keyword = search.getText().toString().trim();
        String category = filter.getSelectedItemPosition() <= 0 ? "" : filter.getSelectedItem().toString();
        NoteQuery query = new NoteQuery(keyword, category, sort.getSelectedItemPosition(), mode, ascending);
        database.execute(() -> {
            List<Row> result = new ArrayList<>();
            try (Cursor cursor = getContentResolver().query(NotePad.Notes.CONTENT_URI, null, query.selection, query.args, query.order)) {
                if (cursor != null) while (cursor.moveToNext()) result.add(new Row(cursor));
                runOnUiThread(() -> {
                    if (isDestroyed() || request != generation) return;
                    rows.clear(); rows.addAll(result); adapter.notifyDataSetChanged();
                    count.setText(countText(rows.size()));
                    empty.setText(keyword.isEmpty() && category.isEmpty() ? (mode == 1 ? "最近删除为空。" : "还没有笔记，写下第一条吧。") : "没有匹配的笔记，试试其他关键词或分类。");
                });
            } catch (RuntimeException error) {
                runOnUiThread(() -> { if (!isDestroyed() && request == generation) Toast.makeText(this, "读取失败，请重新打开笔记列表", Toast.LENGTH_LONG).show(); });
            }
        });
    }

    private String countText(int size) {
        if (mode == 1) return "共 " + size + " 条笔记 · 笔记在删除前会显示剩余天数（最长30天），之后永久删除";
        if (mode == 2) return "共 " + size + " 条笔记 · 收藏";
        return "共 " + size + " 条笔记";
    }
    @Override protected void onDestroy() { generation++; database.shutdown(); super.onDestroy(); }

    private void setupFilter() {
        String selected = "";
        try {
            if (filter.getAdapter() != null && filter.getSelectedItemPosition() > 0) selected = filter.getSelectedItem().toString();
        } catch (RuntimeException ignored) { }
        List<String> items = new ArrayList<>();
        items.add("全部分类");
        items.addAll(Categories.all(this));
        items.add(Categories.NEW);
        items.add(Categories.MANAGE);
        filter.setAdapter(Categories.spinnerAdapter(this, items));
        int index = selected.isEmpty() ? 0 : Math.max(0, items.indexOf(selected));
        filter.setSelection(index);
        lastFilterPos = index;
    }

    private void showNoteMenu(View anchor, Row row) {
        android.widget.PopupMenu menu = new android.widget.PopupMenu(this, anchor);
        if (mode == 1) {
            menu.getMenu().add(0, 10, 0, "还原");
            if (row.done == 2) menu.getMenu().add(0, 12, 0, "取消完成");
            menu.getMenu().add(0, 11, 0, "彻底删除");
            menu.setOnMenuItemClickListener(item -> {
                if (item.getItemId() == 10) restoreNote(row.id);
                else if (item.getItemId() == 12) cancelCompleteFromTrash(row.id);
                else if (item.getItemId() == 11) permanentDelete(row.id);
                return true;
            });
            menu.show();
            return;
        }
        menu.getMenu().add(0, 0, 0, "批量管理").setIcon(R.drawable.ic_grid);
        menu.getMenu().add(0, 1, 0, row.pinned ? "取消置顶" : "置顶").setIcon(R.drawable.ic_pin);
        menu.getMenu().add(0, 2, 0, "修改分类").setIcon(R.drawable.ic_cat_uncat);
        menu.getMenu().add(0, 3, 0, row.done >= 1 ? "取消待办" : "设为待办").setIcon(R.drawable.ic_todo_open);
        menu.getMenu().add(0, 5, 0, row.favorite ? "取消收藏" : "收藏").setIcon(R.drawable.ic_cat_custom);
        android.view.MenuItem del = menu.getMenu().add(0, 4, 0, "删除");
        del.setIcon(R.drawable.ic_delete);
        android.text.SpannableString red = new android.text.SpannableString("删除");
        red.setSpan(new android.text.style.ForegroundColorSpan(0xFFC0392B), 0, red.length(), 0);
        del.setTitle(red);
        menu.setOnMenuItemClickListener(item -> {
            switch (item.getItemId()) {
                case 0: enterBatchMode(); return true;
                case 1: togglePinned(row); return true;
                case 2: changeCategory(row); return true;
                case 3: toggleTodo(row); return true;
                case 4: confirmDeleteNote(row); return true;
                case 5: toggleFavorite(row); return true;
            }
            return false;
        });
        menu.show();
    }

    private void togglePinned(Row row) {
        ContentValues v = new ContentValues();
        v.put("pinned", row.pinned ? 0 : 1);
        updateNote(row.id, v);
    }

    private void toggleTodo(Row row) {
        ContentValues v = new ContentValues();
        v.put("done", row.done >= 1 ? 0 : 1);
        updateNote(row.id, v);
    }

    private void updateNote(long id, ContentValues values) {
        try {
            getContentResolver().update(ContentUris.withAppendedId(NotePad.Notes.CONTENT_URI, id), values, null, null);
            refresh();
        } catch (RuntimeException error) { Toast.makeText(this, "操作失败，请重试", Toast.LENGTH_SHORT).show(); }
    }

    private void confirmDeleteNote(Row row) {
        new AlertDialog.Builder(this).setTitle("删除笔记？").setMessage("删除后将进入最近删除，可在最近删除中恢复。")
                .setNegativeButton("取消", null)
                .setPositiveButton("删除", (d, w) -> softDelete(row.id)).show();
    }

    private void softDelete(long id) {
        ContentValues v = new ContentValues();
        v.put(NotePad.Notes.COLUMN_NAME_DELETED, 1);
        v.put(NotePad.Notes.COLUMN_NAME_DELETED_AT, System.currentTimeMillis());
        updateNote(id, v);
    }

    private void changeCategory(Row row) {
        showCategoryListDialog("修改分类", name -> {
            ContentValues v = new ContentValues();
            v.put("category", name);
            updateNote(row.id, v);
        });
    }

    private void showCategoryListDialog(String title, final java.util.function.Consumer<String> onPick) {
        List<String> items = new ArrayList<>(Categories.all(this));
        items.add(Categories.NEW);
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
                boolean isNew = Categories.NEW.equals(name);
                row.setBackground(NoteUi.zebraRow(i));
                if (isNew) {
                    icon.setVisibility(View.GONE);
                    label.setText(name);
                    label.setTextColor(0xFF236650);
                } else {
                    icon.setVisibility(View.VISIBLE);
                    icon.setImageResource(Categories.icon(NotesList.this, name));
                    icon.setColorFilter(Categories.color(NotesList.this, name));
                    label.setText(name);
                    label.setTextColor(Categories.color(NotesList.this, name));
                }
                return row;
            }
        };
        list.setAdapter(adapter);
        final AlertDialog[] holder = new AlertDialog[1];
        list.setOnItemClickListener((parent, view, i, id) -> {
            String name = items.get(i);
            if (holder[0] != null) holder[0].dismiss();
            if (Categories.NEW.equals(name)) { promptNewCategory(onPick); return; }
            onPick.accept(name);
        });
        holder[0] = NoteUi.themed(this, new AlertDialog.Builder(this).setTitle(title).setView(list).setNegativeButton("取消", null));
    }

    private void promptNewCategory(final java.util.function.Consumer<String> onCreated) {
        android.widget.EditText input = new android.widget.EditText(this);
        input.setSingleLine(true); input.setHint("分类名称");
        int pad = (int) (16 * getResources().getDisplayMetrics().density);
        input.setPadding(pad, pad, pad, pad);
        final int[] color = {Categories.CHOICES[0]};
        final String[] iconKey = {Categories.DEFAULT_ICON};
        final List<View> dots = new ArrayList<>();
        final List<android.widget.ImageView> iconViews = new ArrayList<>();
        LinearLayout sw = new LinearLayout(this);
        sw.setOrientation(LinearLayout.HORIZONTAL); sw.setPadding(0, pad, 0, 0);
        int s = (int) (36 * getResources().getDisplayMetrics().density);
        int gap = (int) (12 * getResources().getDisplayMetrics().density);
        for (int c : Categories.CHOICES) {
            View dot = new View(this);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(s, s); lp.setMarginEnd(gap);
            dot.setLayoutParams(lp);
            android.graphics.drawable.GradientDrawable bg = new android.graphics.drawable.GradientDrawable();
            bg.setShape(android.graphics.drawable.GradientDrawable.OVAL); bg.setColor(c);
            dot.setBackground(bg); dot.setTag(c);
            dot.setOnClickListener(v -> {
                color[0] = (int) v.getTag();
                for (View x : dots) ((android.graphics.drawable.GradientDrawable) x.getBackground()).setStroke(0, 0);
                ((android.graphics.drawable.GradientDrawable) v.getBackground()).setStroke((int) (3 * getResources().getDisplayMetrics().density), 0xFF555555);
            });
            sw.addView(dot); dots.add(dot);
        }
        if (!dots.isEmpty()) ((android.graphics.drawable.GradientDrawable) dots.get(0).getBackground()).setStroke((int) (3 * getResources().getDisplayMetrics().density), 0xFF555555);
        LinearLayout iw = new LinearLayout(this);
        iw.setOrientation(LinearLayout.HORIZONTAL); iw.setPadding(0, pad, 0, 0);
        int isz = (int) (34 * getResources().getDisplayMetrics().density);
        for (final String key : Categories.ICONS) {
            android.widget.ImageView iv = new android.widget.ImageView(this);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(isz, isz); lp.setMarginEnd(gap);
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
            iw.addView(iv); iconViews.add(iv);
        }
        if (!iconViews.isEmpty()) iconViews.get(0).setBackground(makeIconBg(true));
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL); box.setPadding(pad, pad, pad, pad);
        box.addView(input); box.addView(sw); box.addView(iw);
        NoteUi.themed(this, new AlertDialog.Builder(this).setTitle("新建分类").setView(box)
                .setNegativeButton("取消", null)
                .setPositiveButton("确定", (d, w) -> {
                    String name = input.getText().toString().trim();
                    if (name.isEmpty()) { Toast.makeText(this, "请输入分类名称", Toast.LENGTH_SHORT).show(); return; }
                    if (Categories.NEW.equals(name) || Categories.all(this).contains(name)) { Toast.makeText(this, "该分类已存在", Toast.LENGTH_SHORT).show(); return; }
                    Categories.add(this, name, color[0], iconKey[0]);
                    onCreated.accept(name);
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
                icon.setImageResource(Categories.icon(NotesList.this, name));
                icon.setColorFilter(Categories.color(NotesList.this, name));
                label.setText(isCustom ? name + "（长按管理）" : name);
                label.setTextColor(Categories.color(NotesList.this, name));
                return row;
            }
        };
        list.setAdapter(adapter);
        list.setOnItemLongClickListener((parent, view, i, id) -> {
            String name = items.get(i);
            if (Categories.defaults().contains(name)) { Toast.makeText(NotesList.this, "默认分类不可修改或删除", Toast.LENGTH_SHORT).show(); return true; }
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
                    if (Categories.all(this).contains(newName)) { Toast.makeText(this, "该分类已存在", Toast.LENGTH_SHORT).show(); return; }
                    Categories.rename(this, name, newName);
                    reassignNotes(name, newName);
                    setupFilter(); refresh();
                }).show();
    }

    private void deleteCategory(String name) {
        new AlertDialog.Builder(this).setTitle("删除分类「" + name + "」")
                .setMessage("删除后，该分类下的笔记会移到「未分类」。")
                .setNegativeButton("取消", null)
                .setPositiveButton("删除", (d, w) -> {
                    Categories.remove(this, name);
                    reassignNotes(name, "未分类");
                    setupFilter(); refresh();
                }).show();
    }

    private void reassignNotes(String fromCategory, String toCategory) {
        try {
            ContentValues v = new ContentValues();
            v.put("category", toCategory);
            getContentResolver().update(NotePad.Notes.CONTENT_URI, v, "category = ?", new String[]{fromCategory});
        } catch (RuntimeException error) { Toast.makeText(this, "移动笔记失败", Toast.LENGTH_SHORT).show(); }
    }

    private void showReminderDialog(long noteId) {
        final DatePicker dp = new DatePicker(this);
        final TimePicker tp = new TimePicker(this);
        tp.setIs24HourView(true);
        final Spinner repeat = new Spinner(this);
        ArrayAdapter<String> ra = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, new String[]{"不循环", "日循环", "周循环", "持续几天"});
        ra.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        repeat.setAdapter(ra);
        final EditText days = new EditText(this);
        days.setHint("持续天数");
        days.setInputType(InputType.TYPE_CLASS_NUMBER);
        days.setVisibility(View.GONE);
        repeat.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            public void onItemSelected(AdapterView<?> p, View v, int pos, long id) { days.setVisibility(pos == 3 ? View.VISIBLE : View.GONE); }
            public void onNothingSelected(AdapterView<?> p) { }
        });
        int pad = (int) (16 * getResources().getDisplayMetrics().density);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(pad, pad, pad, pad);
        box.addView(dp);
        box.addView(tp);
        box.addView(repeat);
        box.addView(days);
        // DatePicker + TimePicker together are taller than a phone screen: keep the
        // pickers in a scrollable area and put 取消/确定 above the scroll so they stay
        // reachable on any screen height.
        android.widget.ScrollView scroll = new android.widget.ScrollView(this);
        scroll.addView(box);

        LinearLayout buttonRow = new LinearLayout(this);
        buttonRow.setOrientation(LinearLayout.HORIZONTAL);
        buttonRow.setGravity(android.view.Gravity.END | android.view.Gravity.CENTER_VERTICAL);
        Button cancel = new Button(this);
        cancel.setText("取消");
        cancel.setAllCaps(false);
        cancel.setTextColor(0xFF236650);
        cancel.setBackgroundColor(android.graphics.Color.TRANSPARENT);
        Button ok = new Button(this);
        ok.setText("确定");
        ok.setAllCaps(false);
        ok.setTextColor(0xFF236650);
        ok.setBackgroundColor(android.graphics.Color.TRANSPARENT);
        buttonRow.addView(cancel);
        buttonRow.addView(ok);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setLayoutParams(new android.widget.FrameLayout.LayoutParams(
                android.widget.FrameLayout.LayoutParams.MATCH_PARENT,
                android.widget.FrameLayout.LayoutParams.MATCH_PARENT));
        root.addView(scroll, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        root.addView(buttonRow);

        android.app.AlertDialog dialog = new AlertDialog.Builder(this).setTitle("设置提醒时间").setView(root).create();
        cancel.setOnClickListener(v -> dialog.dismiss());
        ok.setOnClickListener(v -> {
            Calendar cal = Calendar.getInstance();
            cal.set(dp.getYear(), dp.getMonth(), dp.getDayOfMonth(), tp.getHour(), tp.getMinute(), 0);
            long at = cal.getTimeInMillis();
            int rp = repeat.getSelectedItemPosition();
            int dy = 0;
            if (rp == 3) { try { dy = Integer.parseInt(days.getText().toString().trim()); } catch (NumberFormatException ignored) { } }
            scheduleReminder(noteId, at, rp, dy);
            dialog.dismiss();
        });
        dialog.show();
        android.view.Window window = dialog.getWindow();
        if (window != null) {
            int w = (int) (getResources().getDisplayMetrics().widthPixels * 0.92f);
            int h = (int) (getResources().getDisplayMetrics().heightPixels * 0.85f);
            window.setLayout(w, h);
        }
    }

    private void scheduleReminder(long id, long at, int repeat, int days) {
        ContentValues v = new ContentValues();
        v.put(NotePad.Notes.COLUMN_NAME_REMIND_AT, at);
        v.put(NotePad.Notes.COLUMN_NAME_REMIND_REPEAT, repeat);
        v.put(NotePad.Notes.COLUMN_NAME_REMIND_DAYS, days);
        updateNote(id, v);
        ReminderReceiver.schedule(this, id, at);
        Toast.makeText(this, "已设置提醒", Toast.LENGTH_SHORT).show();
    }

    private void cancelReminderAlarm(long id) {
        AlarmManager am = (AlarmManager) getSystemService(ALARM_SERVICE);
        Intent intent = new Intent(this, ReminderReceiver.class);
        intent.putExtra(ReminderReceiver.EXTRA_ID, id);
        PendingIntent pi = PendingIntent.getBroadcast(this, (int) id, intent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        am.cancel(pi);
    }

    private void showCompleteTodoDialog(long noteId) {
        final android.app.AlertDialog[] holder = new android.app.AlertDialog[1];
        final int pad = (int) (16 * getResources().getDisplayMetrics().density);
        final float d = getResources().getDisplayMetrics().density;

        TextView msg = new TextView(this);
        msg.setText("你确定完成这项待办了吗？长按下方按钮完成。\n完成后待办将进入最近删除。");
        msg.setTextSize(16);
        msg.setPadding(0, 0, 0, pad);

        final ProgressBar progress = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        progress.setMax(100);
        progress.setProgress(0);

        final Button confirm = new Button(this);
        confirm.setText("长按完成");
        confirm.setAllCaps(false);
        confirm.setTextColor(android.graphics.Color.WHITE);
        android.graphics.drawable.GradientDrawable bg = new android.graphics.drawable.GradientDrawable();
        bg.setShape(android.graphics.drawable.GradientDrawable.RECTANGLE);
        bg.setCornerRadius((int) (10 * d));
        bg.setColor(0xFF236650);
        confirm.setBackground(bg);

        final android.animation.ObjectAnimator shake = android.animation.ObjectAnimator.ofFloat(
                confirm, "translationX", 0f, -8f * d, 8f * d, -6f * d, 6f * d, -3f * d, 3f * d, 0f);
        shake.setDuration(380);
        shake.setRepeatCount(android.animation.ValueAnimator.INFINITE);

        final boolean[] finished = {false};
        final int[] value = {0};
        final android.os.Handler handler = new android.os.Handler(android.os.Looper.getMainLooper());
        final Runnable tick = new Runnable() {
            @Override public void run() {
                value[0]++;
                progress.setProgress(value[0]);
                if (value[0] >= 100) {
                    if (!finished[0]) {
                        finished[0] = true;
                        shake.cancel();
                        vibrate();
                        ContentValues values = new ContentValues();
                        values.put("done", 2);
                        values.put(NotePad.Notes.COLUMN_NAME_REMIND_AT, 0);
                        values.put(NotePad.Notes.COLUMN_NAME_REMIND_REPEAT, 0);
                        values.put(NotePad.Notes.COLUMN_NAME_REMIND_DAYS, 0);
                        values.put(NotePad.Notes.COLUMN_NAME_DELETED, 1);
                        values.put(NotePad.Notes.COLUMN_NAME_DELETED_AT, System.currentTimeMillis());
                        updateNote(noteId, values);
                        cancelReminderAlarm(noteId);
                        if (holder[0] != null) holder[0].dismiss();
                    }
                } else {
                    handler.postDelayed(this, 15);
                }
            }
        };

        confirm.setOnTouchListener((v, event) -> {
            if (event.getAction() == android.view.MotionEvent.ACTION_DOWN) {
                if (finished[0]) return true;
                value[0] = 0;
                progress.setProgress(0);
                handler.removeCallbacks(tick);
                handler.post(tick);
                if (!shake.isStarted()) shake.start();
                return true;
            }
            if (event.getAction() == android.view.MotionEvent.ACTION_UP || event.getAction() == android.view.MotionEvent.ACTION_CANCEL) {
                handler.removeCallbacks(tick);
                if (!finished[0]) {
                    value[0] = 0;
                    progress.setProgress(0);
                    shake.cancel();
                    Toast.makeText(this, "请长按完成待办", Toast.LENGTH_SHORT).show();
                }
                return true;
            }
            return false;
        });

        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(pad, pad, pad, pad);
        box.addView(msg);
        box.addView(progress);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = pad;
        confirm.setLayoutParams(lp);
        box.addView(confirm);

        Button remind = new Button(this);
        remind.setText("设置提醒时间");
        remind.setAllCaps(false);
        remind.setTextColor(0xFF236650);
        remind.setBackgroundColor(android.graphics.Color.TRANSPARENT);
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        rlp.topMargin = pad;
        remind.setLayoutParams(rlp);
        remind.setOnClickListener(v -> {
            if (holder[0] != null) holder[0].dismiss();
            showReminderDialog(noteId);
        });
        box.addView(remind);

        holder[0] = new AlertDialog.Builder(this).setTitle("完成待办").setView(box).setNegativeButton("取消", null).create();
        holder[0].show();
    }

    private void vibrate() {
        try {
            android.os.Vibrator vibrator = (android.os.Vibrator) getSystemService(VIBRATOR_SERVICE);
            if (vibrator != null && vibrator.hasVibrator()) {
                vibrator.vibrate(android.os.VibrationEffect.createOneShot(90, android.os.VibrationEffect.DEFAULT_AMPLITUDE));
            }
        } catch (RuntimeException ignored) { }
    }

    private void confirmCancelComplete(long noteId) {
        new AlertDialog.Builder(this).setTitle("取消完成？")
                .setMessage("取消完成后，待办将回到笔记列表。")
                .setNegativeButton("取消", null)
                .setPositiveButton("确定", (d, w) -> cancelCompleteFromTrash(noteId)).show();
    }

    private void cancelCompleteFromTrash(long id) {
        ContentValues v = new ContentValues();
        v.put("done", 1);
        v.put(NotePad.Notes.COLUMN_NAME_DELETED, 0);
        v.put(NotePad.Notes.COLUMN_NAME_DELETED_AT, 0);
        updateNote(id, v);
    }

    private void toggleFavorite(Row row) {
        ContentValues v = new ContentValues();
        v.put(NotePad.Notes.COLUMN_NAME_FAVORITE, row.favorite ? 0 : 1);
        updateNote(row.id, v);
    }

    private void showRestoreDialog(Row row) {
        if (row.done == 2) {
            new AlertDialog.Builder(this).setTitle(row.title)
                    .setItems(new String[]{"还原", "取消完成", "彻底删除"}, (d, which) -> {
                        if (which == 0) restoreNote(row.id);
                        else if (which == 1) cancelCompleteFromTrash(row.id);
                        else permanentDelete(row.id);
                    }).show();
        } else {
            new AlertDialog.Builder(this).setTitle(row.title)
                    .setItems(new String[]{"还原", "彻底删除"}, (d, which) -> {
                        if (which == 0) restoreNote(row.id); else permanentDelete(row.id);
                    }).show();
        }
    }

    private void restoreNote(long id) {
        ContentValues v = new ContentValues();
        v.put(NotePad.Notes.COLUMN_NAME_DELETED, 0);
        v.put(NotePad.Notes.COLUMN_NAME_DELETED_AT, 0);
        updateNote(id, v);
    }

    private void permanentDelete(long id) {
        new AlertDialog.Builder(this).setTitle("彻底删除？").setMessage("彻底删除后无法恢复。")
                .setNegativeButton("取消", null)
                .setPositiveButton("删除", (d, w) -> {
                    cancelReminderAlarm(id);
                    getContentResolver().delete(ContentUris.withAppendedId(NotePad.Notes.CONTENT_URI, id), null, null);
                    refresh();
                }).show();
    }

    private void showMoreMenu(View anchor) {
        android.widget.PopupMenu menu = new android.widget.PopupMenu(this, anchor);
        if (mode == 0 || mode == 1) menu.getMenu().add(0, 1, 0, "批量管理");
        if (mode != 0) menu.getMenu().add(0, 2, 0, "返回笔记");
        if (mode != 1) menu.getMenu().add(0, 3, 0, "最近删除");
        if (mode != 2) menu.getMenu().add(0, 4, 0, "收藏");
        menu.getMenu().add(0, 5, 0, "设置主题色");
        menu.setOnMenuItemClickListener(item -> {
            switch (item.getItemId()) {
                case 1: enterBatchMode(); return true;
                case 2: switchMode(0); return true;
                case 3: switchMode(1); return true;
                case 4: switchMode(2); return true;
                case 5: showThemeDialog(); return true;
            }
            return false;
        });
        menu.show();
    }

    private void switchMode(int m) {
        mode = m;
        exitBatchMode();
        refresh();
    }

    private void enterBatchMode() {
        batchMode = true;
        selected.clear();
        batchDeleteBtn.setText(mode == 1 ? "批量还原" : "批量删除");
        batchCategoryBtn.setText(mode == 1 ? "批量彻底删除" : "批量改分类");
        batchBar.setVisibility(View.VISIBLE);
        add.setVisibility(View.GONE);
        adapter.notifyDataSetChanged();
    }

    private void batchRestore() {
        if (selected.isEmpty()) { Toast.makeText(this, "请先选择笔记", Toast.LENGTH_SHORT).show(); return; }
        ContentValues v = new ContentValues();
        v.put(NotePad.Notes.COLUMN_NAME_DELETED, 0);
        v.put(NotePad.Notes.COLUMN_NAME_DELETED_AT, 0);
        for (long id : selected) getContentResolver().update(ContentUris.withAppendedId(NotePad.Notes.CONTENT_URI, id), v, null, null);
        exitBatchMode();
        refresh();
    }

    private void batchPermanentDelete() {
        if (selected.isEmpty()) { Toast.makeText(this, "请先选择笔记", Toast.LENGTH_SHORT).show(); return; }
        new AlertDialog.Builder(this).setTitle("批量彻底删除？").setMessage("彻底删除后无法恢复。")
                .setNegativeButton("取消", null)
                .setPositiveButton("删除", (d, w) -> {
                    for (long id : selected) {
                        cancelReminderAlarm(id);
                        getContentResolver().delete(ContentUris.withAppendedId(NotePad.Notes.CONTENT_URI, id), null, null);
                    }
                    exitBatchMode();
                    refresh();
                }).show();
    }

    private void exitBatchMode() {
        batchMode = false;
        selected.clear();
        batchBar.setVisibility(View.GONE);
        add.setVisibility(mode == 0 ? View.VISIBLE : View.GONE);
        adapter.notifyDataSetChanged();
    }

    private void toggleSelection(long id) {
        if (selected.contains(id)) selected.remove(id); else selected.add(id);
        adapter.notifyDataSetChanged();
    }

    private void batchDelete() {
        if (selected.isEmpty()) { Toast.makeText(this, "请先选择笔记", Toast.LENGTH_SHORT).show(); return; }
        new AlertDialog.Builder(this).setTitle("批量删除？").setMessage("删除后将进入最近删除。")
                .setNegativeButton("取消", null)
                .setPositiveButton("删除", (d, w) -> {
                    for (long id : selected) softDelete(id);
                    exitBatchMode();
                }).show();
    }

    private void batchChangeCategory() {
        if (selected.isEmpty()) { Toast.makeText(this, "请先选择笔记", Toast.LENGTH_SHORT).show(); return; }
        showCategoryListDialog("批量修改分类", this::assignCategoryToSelected);
    }

    private void assignCategoryToSelected(String category) {
        ContentValues v = new ContentValues();
        v.put("category", category);
        for (long id : selected) getContentResolver().update(ContentUris.withAppendedId(NotePad.Notes.CONTENT_URI, id), v, null, null);
        exitBatchMode();
        refresh();
    }

    private static final int[] THEME_COLORS = {0xFFF5F4EF, 0xFFEDF1EC, 0xFFEDF2F7, 0xFFF8EEF0, 0xFFF8F5E9, 0xFFF1EFF6};
    private static final int[] THEME_ACCENT = {0xFF1E4437, 0xFF5B7F66, 0xFF4A6E8C, 0xFFA2687A, 0xFFA08856, 0xFF6F5FA0};

    private void showThemeDialog() {
        int pad = (int) (8 * getResources().getDisplayMetrics().density);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.HORIZONTAL);
        box.setPadding(pad, pad, pad, pad);
        int sw = (int) (36 * getResources().getDisplayMetrics().density);
        int gap = (int) (8 * getResources().getDisplayMetrics().density);
        for (int i = 0; i < THEME_COLORS.length; i++) {
            final int index = i;
            View dot = new View(this);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(sw, sw);
            if (i < THEME_COLORS.length - 1) lp.setMarginEnd(gap);
            dot.setLayoutParams(lp);
            android.graphics.drawable.GradientDrawable bg = new android.graphics.drawable.GradientDrawable();
            bg.setShape(android.graphics.drawable.GradientDrawable.OVAL);
            bg.setColor(THEME_COLORS[i]);
            bg.setStroke(1, 0xFFCCCCCC);
            dot.setBackground(bg);
            dot.setOnClickListener(v -> {
                getSharedPreferences("theme", MODE_PRIVATE).edit().putInt("color", THEME_COLORS[index]).putInt("accent", THEME_ACCENT[index]).apply();
                applyTheme();
            });
            box.addView(dot);
        }
        new AlertDialog.Builder(this).setTitle("设置主题色").setView(box).setPositiveButton("完成", null).show();
    }

    private void applyTheme() {
        android.content.SharedPreferences prefs = getSharedPreferences("theme", MODE_PRIVATE);
        int color = prefs.getInt("color", 0xFFF5F4EF);
        int accent = prefs.getInt("accent", 0xFF1E4437);
        if (root != null) root.setBackgroundColor(color);
        if (add != null) {
            android.graphics.drawable.GradientDrawable fab = new android.graphics.drawable.GradientDrawable();
            fab.setShape(android.graphics.drawable.GradientDrawable.OVAL);
            fab.setColor(accent);
            add.setBackground(fab);
        }
        android.widget.ImageButton moreMenu = findViewById(R.id.more_menu);
        if (moreMenu != null) moreMenu.setColorFilter(accent);
        android.widget.ImageButton sortOrder = findViewById(R.id.sort_order);
        if (sortOrder != null) sortOrder.setColorFilter(accent);
    }

    private void purgeDeleted() {
        long threshold = System.currentTimeMillis() - 30L * 24 * 3600_000L;
        try {
            getContentResolver().delete(NotePad.Notes.CONTENT_URI, "deleted = 1 AND deleted_at > 0 AND deleted_at < ?", new String[]{String.valueOf(threshold)});
        } catch (RuntimeException ignored) { }
    }

    private void seedIfEmpty() {
        if (getPreferences(MODE_PRIVATE).getBoolean("seeded", false)) return;
        try (Cursor c = getContentResolver().query(NotePad.Notes.CONTENT_URI, new String[]{"_id"}, null, null, "_id LIMIT 1")) {
            if (c != null && c.moveToFirst()) return;
        } catch (RuntimeException ignored) { }
        long now = System.currentTimeMillis();
        long day = 24L * 3600_000L;
        long hour = 3600_000L;
        seed("期末复习", "高数第三章重点", "学习", now - 2 * hour, 0, 1, 0, 0, 0, 0, 0, 0);
        seed("买牛奶和面包", "顺便取快递", "生活", now - day, 1, 0, 0, 0, 0, 0, 0, 0);
        seed("交周报", "周五前提交", "工作", now - 4 * day, 1, 0, now + day, 0, 0, 0, 0, 0);
        seed("读书摘抄", "「生活不是缺少美，而是缺少发现。」", "学习", now - 9 * day, 0, 0, 0, 0, 0, 0, 0, 1);
        seed("会议纪要", "讨论了项目进度", "工作", now - 16 * day, 0, 0, 0, 0, 0, 0, 0, 0);
        seed("随手记", "今天天气不错", "未分类", now - 25 * day, 0, 0, 0, 0, 0, 0, 0, 0);
        seed("草稿：旅行计划", "已删除的草稿", "生活", now - 35 * day, 0, 0, 0, 0, 0, 1, now - 3 * day, 0);
        seed("晨跑 5 公里", "已完成", "生活", now - 50 * day, 2, 0, 0, 0, 0, 1, now - 7 * day, 0);
        getPreferences(MODE_PRIVATE).edit().putBoolean("seeded", true).apply();
    }

    private void seed(String title, String body, String category, long created, int done, int pinned, long remindAt, int remindRepeat, int remindDays, int deleted, long deletedAt, int favorite) {
        ContentValues v = new ContentValues();
        v.put("title", title);
        v.put("note", body);
        v.put("category", category);
        v.put("created", created);
        v.put("modified", created);
        v.put("done", done);
        v.put("pinned", pinned);
        v.put(NotePad.Notes.COLUMN_NAME_REMIND_AT, remindAt);
        v.put(NotePad.Notes.COLUMN_NAME_REMIND_REPEAT, remindRepeat);
        v.put(NotePad.Notes.COLUMN_NAME_REMIND_DAYS, remindDays);
        v.put(NotePad.Notes.COLUMN_NAME_DELETED, deleted);
        v.put(NotePad.Notes.COLUMN_NAME_DELETED_AT, deletedAt);
        v.put(NotePad.Notes.COLUMN_NAME_FAVORITE, favorite);
        getContentResolver().insert(NotePad.Notes.CONTENT_URI, v);
    }

    private static class Row {
        long id, modified, deletedAt, remindAt;
        String title, body, category;
        boolean pinned, favorite;
        int done;
        Row(Cursor c) {
            id = c.getLong(c.getColumnIndexOrThrow("_id"));
            modified = c.getLong(c.getColumnIndexOrThrow("modified"));
            title = text(c, "title"); body = text(c, "note"); category = text(c, "category");
            pinned = c.getInt(c.getColumnIndexOrThrow("pinned")) == 1;
            done = c.getInt(c.getColumnIndexOrThrow("done"));
            deletedAt = c.getLong(c.getColumnIndexOrThrow("deleted_at"));
            remindAt = c.getLong(c.getColumnIndexOrThrow("remind_at"));
            favorite = c.getInt(c.getColumnIndexOrThrow("favorite")) == 1;
        }
        private static String text(Cursor c, String column) { String value = c.getString(c.getColumnIndexOrThrow(column)); return value == null ? "" : value; }
    }
}
