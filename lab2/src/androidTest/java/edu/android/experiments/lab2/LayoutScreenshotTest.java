package edu.android.experiments.lab2;

import android.app.Activity;
import android.app.Instrumentation;
import android.graphics.Bitmap;
import android.os.SystemClock;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import java.io.File;
import java.io.FileOutputStream;
import org.junit.Test;
import org.junit.runner.RunWith;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

@RunWith(AndroidJUnit4.class)
public class LayoutScreenshotTest {
    @Test public void captureAllXmlLayouts() throws Exception {
        capture(LinearActivity.class, "linear.png");
        capture(TableActivity.class, "table.png");
        capture(CalculatorActivity.class, "calculator.png");
        capture(SpaceActivity.class, "space.png");
    }

    private void capture(Class<? extends Activity> screen, String name) throws Exception {
        try (ActivityScenario<? extends Activity> ignored = ActivityScenario.launch(screen)) {
            Instrumentation instrumentation = InstrumentationRegistry.getInstrumentation();
            instrumentation.waitForIdleSync();
            SystemClock.sleep(500);
            Bitmap bitmap = instrumentation.getUiAutomation().takeScreenshot();
            assertNotNull("设备必须支持真实截图", bitmap);
            File directory = new File(instrumentation.getTargetContext().getExternalFilesDir(null), "screenshots");
            assertTrue(directory.isDirectory() || directory.mkdirs());
            try (FileOutputStream stream = new FileOutputStream(new File(directory, name))) {
                assertTrue(bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream));
            } finally { bitmap.recycle(); }
        }
    }
}
