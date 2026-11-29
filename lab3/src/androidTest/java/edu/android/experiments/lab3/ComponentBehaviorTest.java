package edu.android.experiments.lab3;

import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.Espresso.openActionBarOverflowOrOptionsMenu;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.action.ViewActions.closeSoftKeyboard;
import static androidx.test.espresso.action.ViewActions.replaceText;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.isDisplayed;
import static androidx.test.espresso.matcher.ViewMatchers.withId;
import static androidx.test.espresso.matcher.ViewMatchers.withText;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.graphics.Bitmap;
import android.Manifest;
import android.app.Notification;
import android.app.NotificationManager;
import android.os.Build;
import android.os.SystemClock;
import android.service.notification.StatusBarNotification;
import android.widget.ListView;
import android.widget.TextView;
import androidx.appcompat.view.menu.MenuBuilder;
import androidx.recyclerview.widget.RecyclerView;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import org.junit.Test;
import org.junit.runner.RunWith;

@RunWith(AndroidJUnit4.class)
public final class ComponentBehaviorTest {
    @Test
    public void selectedAnimalIsNotificationTitleAndAppIcon() {
        android.app.Instrumentation instrumentation = InstrumentationRegistry.getInstrumentation();
        android.content.Context context = instrumentation.getTargetContext();
        if (Build.VERSION.SDK_INT >= 33) {
            instrumentation.getUiAutomation().grantRuntimePermission(context.getPackageName(),
                    Manifest.permission.POST_NOTIFICATIONS);
        }
        NotificationManager manager = context.getSystemService(NotificationManager.class);
        manager.cancelAll();
        try (ActivityScenario<AnimalListActivity> scenario = ActivityScenario.launch(AnimalListActivity.class)) {
            scenario.onActivity(activity -> {
                ListView list = activity.findViewById(R.id.animal_list);
                list.performItemClick(list.getChildAt(0), 0, list.getItemIdAtPosition(0));
            });
            long deadline = SystemClock.elapsedRealtime() + 5000;
            StatusBarNotification[] notifications = manager.getActiveNotifications();
            while (notifications.length == 0 && SystemClock.elapsedRealtime() < deadline) {
                SystemClock.sleep(100);
                notifications = manager.getActiveNotifications();
            }
            assertEquals(1, notifications.length);
            Notification notification = notifications[0].getNotification();
            assertEquals("Lion", notification.extras.getString(Notification.EXTRA_TITLE));
            int iconResource = Build.VERSION.SDK_INT >= 28
                    ? notification.getSmallIcon().getResId() : notification.icon;
            assertEquals(R.drawable.ic_android, iconResource);
            assertEquals(context.getApplicationInfo().icon, iconResource);
            assertNotNull(notification.contentIntent);
        } finally {
            manager.cancelAll();
        }
    }

    @Test
    public void recyclingAndScrollingPreserveClickIdentity() {
        try (ActivityScenario<RecyclerActivity> scenario = ActivityScenario.launch(RecyclerActivity.class)) {
            for (int i = 0; i < 12; i++) onView(withId(R.id.add_animal)).perform(click());
            int[] positions = {17, 0, 12, 5};
            String[] expectedNames = {"Elephant #18", "Lion", "Lion #13", "Elephant"};
            for (int i = 0; i < positions.length; i++) {
                final int position = positions[i];
                final String expectedName = expectedNames[i];
                scenario.onActivity(activity -> {
                    RecyclerView list = activity.findViewById(R.id.animal_recycler);
                    list.stopScroll();
                    list.scrollToPosition(position);
                });
                onView(withId(R.id.animal_recycler)).check(matches(isDisplayed()));
                InstrumentationRegistry.getInstrumentation().waitForIdleSync();
                scenario.onActivity(activity -> {
                    RecyclerView list = activity.findViewById(R.id.animal_recycler);
                    RecyclerView.ViewHolder holder = list.findViewHolderForAdapterPosition(position);
                    assertNotNull("Scrolled row must be bound", holder);
                    TextView label = holder.itemView.findViewById(R.id.animal_name);
                    assertEquals(expectedName, label.getText().toString());
                    holder.itemView.performClick();
                });
                onView(withId(R.id.last_selected)).check(matches(withText("最近点击：" + expectedName)));
            }
        }
    }

    @Test
    public void simpleAdapterUsesOriginalAnimalOrder() throws IOException {
        try (ActivityScenario<AnimalListActivity> scenario = ActivityScenario.launch(AnimalListActivity.class)) {
            scenario.onActivity(activity -> {
                ListView list = activity.findViewById(R.id.animal_list);
                assertEquals(6, list.getCount());
                assertEquals("Lion", ((java.util.Map<?, ?>) list.getItemAtPosition(0)).get("name"));
                assertEquals("Elephant", ((java.util.Map<?, ?>) list.getItemAtPosition(5)).get("name"));
            });
            capture("01-simpleadapter.png");
        }
    }

    @Test
    public void addingRecordsSurvivesRecreation() throws IOException {
        try (ActivityScenario<RecyclerActivity> scenario = ActivityScenario.launch(RecyclerActivity.class)) {
            onView(withId(R.id.record_count)).check(matches(withText("共 6 条记录")));
            capture("05-recyclerview.png");
            for (int i = 0; i < 10; i++) onView(withId(R.id.add_animal)).perform(click());
            onView(withId(R.id.record_count)).check(matches(withText("共 16 条记录")));
            scenario.recreate();
            onView(withId(R.id.record_count)).check(matches(withText("共 16 条记录")));
            scenario.onActivity(activity -> {
                RecyclerView list = activity.findViewById(R.id.animal_recycler);
                assertEquals(16, list.getAdapter().getItemCount());
                assertEquals(15L, list.getAdapter().getItemId(15));
            });
            capture("06-recyclerview-added.png");
        }
    }

    @Test
    public void multiChoiceDeletesExactlyTheSelectedRows() throws IOException {
        try (ActivityScenario<ActionModeActivity> scenario = ActivityScenario.launch(ActionModeActivity.class)) {
            scenario.onActivity(activity -> {
                ListView list = activity.findViewById(R.id.selection_list);
                list.setItemChecked(0, true);
                list.setItemChecked(2, true);
                assertEquals(2, list.getCheckedItemCount());
            });
            capture("04-actionmode.png");
            onView(withId(R.id.delete_selected)).perform(click());
            scenario.onActivity(activity -> {
                ListView list = activity.findViewById(R.id.selection_list);
                assertEquals(3, list.getCount());
                assertEquals("Two", list.getItemAtPosition(0));
                assertEquals("Four", list.getItemAtPosition(1));
                assertEquals("Five", list.getItemAtPosition(2));
            });
            scenario.recreate();
            scenario.onActivity(activity -> assertEquals(3,
                    ((ListView) activity.findViewById(R.id.selection_list)).getCount()));
        }
    }

    @Test
    public void signInRequiresBothFieldsAndReturnsUsernameOnly() throws IOException {
        try (ActivityScenario<DialogActivity> scenario = ActivityScenario.launch(DialogActivity.class)) {
            onView(withId(R.id.show_dialog)).perform(click());
            capture("02-alertdialog.png");
            onView(withText(R.string.sign_in)).perform(click());
            onView(withId(R.id.username)).check(matches(isDisplayed()));
            onView(withId(R.id.username)).perform(replaceText("Android"), closeSoftKeyboard());
            onView(withId(R.id.password)).perform(replaceText("test-password"), closeSoftKeyboard());
            onView(withText(R.string.sign_in)).perform(click());
            onView(withId(R.id.login_result)).check(matches(withText("输入校验通过，欢迎 Android（本地演示）")));
        }
    }

    @Test
    public void fontSelectionSurvivesRecreation() throws IOException {
        try (ActivityScenario<MenuActivity> scenario = ActivityScenario.launch(MenuActivity.class)) {
            scenario.onActivity(activity -> {
                MenuBuilder menu = new MenuBuilder(activity);
                activity.onCreateOptionsMenu(menu);
                assertNotNull("菜单项必须来自 font_menu.xml 并经 onCreateOptionsMenu 加载",
                        menu.findItem(R.id.font_large));
                activity.onOptionsItemSelected(menu.findItem(R.id.font_large));
                activity.onOptionsItemSelected(menu.findItem(R.id.color_red));
            });
            scenario.recreate();
            scenario.onActivity(activity -> {
                android.widget.TextView text = activity.findViewById(R.id.sample_text);
                float expected = android.util.TypedValue.applyDimension(android.util.TypedValue.COMPLEX_UNIT_SP,
                        20, activity.getResources().getDisplayMetrics());
                assertEquals(expected, text.getTextSize(), 0.1f);
                assertEquals(android.graphics.Color.RED, text.getCurrentTextColor());
            });
            openActionBarOverflowOrOptionsMenu(InstrumentationRegistry.getInstrumentation().getTargetContext());
            capture("03-xml-menu.png");
        }
    }

    /** Saves actual device pixels; these are not generated previews. */
    private static void capture(String filename) throws IOException {
        android.app.Instrumentation instrumentation = InstrumentationRegistry.getInstrumentation();
        instrumentation.waitForIdleSync();
        // Idle Java queues do not imply that window transitions have finished drawing.
        SystemClock.sleep(2600);
        instrumentation.waitForIdleSync();
        Bitmap screenshot = instrumentation.getUiAutomation().takeScreenshot();
        assertNotNull("Device screenshot must be available", screenshot);
        File directory = new File(instrumentation.getTargetContext().getExternalFilesDir(null), "screenshots");
        assertTrue("Screenshot directory must exist", directory.isDirectory() || directory.mkdirs());
        try (FileOutputStream output = new FileOutputStream(new File(directory, filename))) {
            assertTrue(screenshot.compress(Bitmap.CompressFormat.PNG, 100, output));
        } finally {
            screenshot.recycle();
        }
    }
}
