package com.example.android.notepad;

import static org.junit.Assert.*;
import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.net.Uri;
import android.os.SystemClock;
import androidx.test.platform.app.InstrumentationRegistry;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import org.junit.Test;
import org.junit.runner.RunWith;

@RunWith(AndroidJUnit4.class)
public class NotePadIntegrationTest {
    private final Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
    private final ContentResolver resolver = context.getContentResolver();

    @Test public void crudSearchTimestampsAndMetadata() {
        ContentValues value = new ContentValues();
        value.put("title", "integration-'100%_标题"); value.put("note", "只在正文中出现的检索词");
        value.put("category", "待办"); value.put("pinned", 1); value.put("done", 0);
        Uri uri = resolver.insert(NotePad.Notes.CONTENT_URI, value);
        assertNotNull(uri);
        try {
            long created;
            long modifiedBefore;
            try (Cursor c = resolver.query(uri, null, null, null, null)) {
                assertTrue(c.moveToFirst()); created = c.getLong(c.getColumnIndexOrThrow("created"));
                modifiedBefore = c.getLong(c.getColumnIndexOrThrow("modified"));
                assertTrue(created > 0); assertEquals(created, modifiedBefore);
            }
            for (String keyword : new String[]{"100%_", "只在正文中出现", "'100"}) {
                NoteQuery q = new NoteQuery(keyword, "待办", 0);
                try (Cursor c = resolver.query(uri, null, q.selection, q.args, q.order)) { assertEquals(1, c.getCount()); }
            }
            NoteQuery absent = new NoteQuery("not-in-this-note", "", 0);
            try (Cursor c = resolver.query(uri, null, absent.selection, absent.args, absent.order)) { assertEquals(0, c.getCount()); }
            value.clear(); value.put("done", 1); value.put("title", "已修改标题");
            SystemClock.sleep(5); // make sure the provider's millisecond timestamp advances
            assertEquals(1, resolver.update(uri, value, null, null));
            try (Cursor c = resolver.query(uri, null, null, null, null)) {
                assertTrue(c.moveToFirst()); assertEquals(1, c.getInt(c.getColumnIndexOrThrow("done")));
                assertEquals(created, c.getLong(c.getColumnIndexOrThrow("created")));
                assertTrue("修改后 modified 应严格大于插入时的值",
                        c.getLong(c.getColumnIndexOrThrow("modified")) > modifiedBefore);
            }
        } finally { assertEquals(1, resolver.delete(uri, null, null)); }
        try (Cursor c = resolver.query(uri, null, null, null, null)) { assertEquals(0, c.getCount()); }
    }

    @Test public void versionTwoUpgradePreservesExistingNotes() {
        // Isolated in-memory database never changes the user's notes.
        try (SQLiteDatabase db = SQLiteDatabase.create(null)) {
            db.execSQL("CREATE TABLE notes (_id INTEGER PRIMARY KEY, title TEXT, note TEXT, created INTEGER, modified INTEGER)");
            db.execSQL("INSERT INTO notes VALUES (7,'old title','old body',100,200)");
            NotePadProvider.DatabaseHelper helper = new NotePadProvider.DatabaseHelper(context);
            helper.onUpgrade(db, 2, 3); helper.close();
            try (Cursor c = db.rawQuery("SELECT * FROM notes WHERE _id=7", null)) {
                assertTrue(c.moveToFirst()); assertEquals("old body", c.getString(c.getColumnIndexOrThrow("note")));
                assertEquals(100, c.getLong(c.getColumnIndexOrThrow("created")));
                assertEquals("生活", c.getString(c.getColumnIndexOrThrow("category")));
                assertEquals(0, c.getInt(c.getColumnIndexOrThrow("done")));
                assertEquals(0, c.getInt(c.getColumnIndexOrThrow("pinned")));
            }
        }
    }

    @Test public void itemUriCannotUpdateOtherNotesThroughOrSelection() {
        ContentValues v = new ContentValues(); v.put("title", "first");
        Uri first = resolver.insert(NotePad.Notes.CONTENT_URI, v);
        v.put("title", "second"); Uri second = resolver.insert(NotePad.Notes.CONTENT_URI, v);
        try {
            v.put("title", "changed"); assertEquals(1, resolver.update(first, v, "1=1 OR 1=1", null));
            try (Cursor c = resolver.query(second, null, null, null, null)) {
                assertTrue(c.moveToFirst()); assertEquals("second", c.getString(c.getColumnIndexOrThrow("title")));
            }
        } finally { resolver.delete(first, null, null); resolver.delete(second, null, null); }
    }
}
