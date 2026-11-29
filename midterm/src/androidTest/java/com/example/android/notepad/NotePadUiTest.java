package com.example.android.notepad;

import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.*;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.*;
import static org.junit.Assert.*;
import android.content.ContentValues;
import android.content.Context;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.SystemClock;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import java.io.File;
import java.io.FileOutputStream;
import org.junit.Test;
import org.junit.runner.RunWith;

/** Real-device smoke test. Screenshots are outputs of UiAutomation, never mockups. */
@RunWith(AndroidJUnit4.class)
public class NotePadUiTest {
    @Test public void listEditorSearchAndDraftRecreation() throws Exception {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        ContentValues value = new ContentValues();
        value.put("title", "复习 Android 数据存储");
        value.put("note", "理解 ContentProvider 与 SQLite 的关系。\n今晚练习参数化查询，验证时间戳更新。");
        value.put("category", "学习"); value.put("pinned", 1);
        Uri first = context.getContentResolver().insert(NotePad.Notes.CONTENT_URI, value);
        value.put("title", "周末阅读计划"); value.put("note", "读完两章，整理一页笔记。");
        value.put("category", "待办"); value.put("pinned", 0); value.put("done", 1);
        Uri second = context.getContentResolver().insert(NotePad.Notes.CONTENT_URI, value);
        try (ActivityScenario<NotesList> scenario = ActivityScenario.launch(NotesList.class)) {
            settle();
            onView(withText("↑ 复习 Android 数据存储")).check(matches(isDisplayed()));
            capture(context, "midterm-list.png");
            onView(withText("↑ 复习 Android 数据存储")).perform(click());
            onView(withId(R.id.title)).check(matches(withText("复习 Android 数据存储")));
            capture(context, "midterm-editor.png");
            onView(withId(R.id.back)).perform(click());
            onView(withId(R.id.search)).perform(replaceText("参数化查询"), closeSoftKeyboard());
            settle();
            onView(withText("↑ 复习 Android 数据存储")).check(matches(isDisplayed()));
            onView(withId(R.id.count)).check(matches(withText("共 1 条笔记 · 置顶优先")));
            capture(context, "midterm-search.png");
        } finally {
            context.getContentResolver().delete(first, null, null);
            context.getContentResolver().delete(second, null, null);
        }
        try (ActivityScenario<NoteEditor> editor = ActivityScenario.launch(NoteEditor.class)) {
            onView(withId(R.id.title)).perform(replaceText("旋转屏幕保留草稿"), closeSoftKeyboard());
            onView(withId(R.id.body)).perform(replaceText("尚未保存的内容"), closeSoftKeyboard());
            editor.recreate();
            onView(withId(R.id.title)).check(matches(withText("旋转屏幕保留草稿")));
            onView(withId(R.id.body)).check(matches(withText("尚未保存的内容")));
        }
    }
    private static void settle() {
        SystemClock.sleep(800); // Give the background query and list layout a bounded settling period.
        InstrumentationRegistry.getInstrumentation().waitForIdleSync();
    }
    private static void capture(Context context, String name) throws Exception {
        settle();
        Bitmap screenshot = InstrumentationRegistry.getInstrumentation().getUiAutomation().takeScreenshot();
        assertNotNull(screenshot);
        File directory = new File(context.getExternalFilesDir(null), "screenshots");
        assertTrue(directory.isDirectory() || directory.mkdirs());
        try (FileOutputStream out = new FileOutputStream(new File(directory, name))) {
            assertTrue(screenshot.compress(Bitmap.CompressFormat.PNG, 100, out));
        } finally { screenshot.recycle(); }
    }
}
