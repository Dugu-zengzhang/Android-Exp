package edu.android.experiments.lab2

import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.graphics.Bitmap
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.text.style.TextDecoration
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TasksUiTest {
    @get:Rule val compose = createAndroidComposeRule<TasksActivity>()

    @Test fun addToggleRotateAndDeleteTask() {
        compose.onNodeWithText("已完成：1 / 3").assertIsDisplayed()
        screenshot("compose-initial.png")
        compose.onNodeWithText("请输入学习任务").performTextInput("复习 LazyColumn")
        compose.onNodeWithText("添加").performClick()
        compose.onNodeWithText("已完成：1 / 4").assertIsDisplayed()
        compose.onNodeWithText("复习 LazyColumn").performClick()
        compose.onNodeWithText("学习状态管理").performClick()
        compose.onNodeWithText("已完成：3 / 4").assertIsDisplayed()
        assertStrikethrough("学习 Column 和 Row", true)
        assertStrikethrough("复习 LazyColumn", true)
        assertStrikethrough("学习状态管理", true)
        assertStrikethrough("完成 Compose 实验", false)
        screenshot("compose-added-checked.png")

        rotate(ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE, Configuration.ORIENTATION_LANDSCAPE)
        compose.onNodeWithText("已完成：3 / 4").assertIsDisplayed()
        rotate(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT, Configuration.ORIENTATION_PORTRAIT)
        compose.onNodeWithText("已完成：3 / 4").assertIsDisplayed()
        compose.onAllNodesWithText("删除")[3].performClick()
        compose.onNodeWithText("已完成：2 / 3").assertIsDisplayed()
        assertEquals(0, compose.onAllNodesWithText("复习 LazyColumn").fetchSemanticsNodes().size)
    }

    private fun assertStrikethrough(text: String, expected: Boolean) {
        val annotated = compose.onNodeWithText(text).fetchSemanticsNode()
            .config[SemanticsProperties.Text].first()
        val strikethrough = annotated.spanStyles.any { it.item.textDecoration == TextDecoration.LineThrough }
        assertEquals(expected, strikethrough)
    }

    private fun rotate(requested: Int, expected: Int) {
        compose.activityRule.scenario.onActivity { it.requestedOrientation = requested }
        compose.waitUntil(10_000) { compose.activity.resources.configuration.orientation == expected }
        compose.waitForIdle()
    }

    private fun screenshot(name: String) {
        compose.mainClock.advanceTimeBy(1_000)
        compose.waitForIdle()
        android.os.SystemClock.sleep(300)
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val bitmap = instrumentation.uiAutomation.takeScreenshot()
        assertNotNull(bitmap)
        val directory = File(instrumentation.targetContext.getExternalFilesDir(null), "screenshots")
        assertTrue(directory.isDirectory || directory.mkdirs())
        File(directory, name).outputStream().use {
            assertTrue(bitmap!!.compress(Bitmap.CompressFormat.PNG, 100, it))
        }
        bitmap!!.recycle()
    }
}
