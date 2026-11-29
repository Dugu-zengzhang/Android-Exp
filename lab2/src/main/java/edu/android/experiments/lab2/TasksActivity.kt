package edu.android.experiments.lab2

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private data class StudyTask(val id: Long, val title: String, val done: Boolean = false)

private val TaskSaver = listSaver<List<StudyTask>, String>(
    save = { tasks -> tasks.map { "${it.id}|${it.done}|${it.title}" } },
    restore = { rows -> rows.map {
        val parts = it.split('|', limit = 3)
        StudyTask(parts[0].toLong(), parts[2], parts[1].toBoolean())
    } }
)

class TasksActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = lightColorScheme(
                primary = Color(0xFFBC202C), onPrimary = Color.White,
                background = Color(0xFFF4F8FA), surface = Color.White
            )) {
                TaskScreen(onBack = { finish() })
            }
        }
    }
}

@Composable
private fun TaskScreen(onBack: () -> Unit) {
    var tasks by rememberSaveable(stateSaver = TaskSaver) {
        mutableStateOf(listOf(
            StudyTask(1, "学习 Column 和 Row", true),
            StudyTask(2, "学习状态管理"),
            StudyTask(3, "完成 Compose 实验")
        ))
    }
    var nextId by rememberSaveable { mutableLongStateOf(4L) }
    var draft by rememberSaveable { mutableStateOf("") }
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val addTask = {
        val title = draft.trim()
        if (title.isNotEmpty() && tasks.size < 200) {
            tasks = tasks + StudyTask(nextId++, title)
            draft = ""
            focusManager.clearFocus()
            keyboard?.hide()
        }
    }

    Scaffold(contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = MaterialTheme.colorScheme.background) { insets ->
        Column(Modifier.fillMaxSize().padding(insets).imePadding().padding(horizontal = 16.dp)) {
            TextButton(onClick = onBack) { Text("‹ 返回实验目录") }
            Text("课程学习任务", fontSize = 26.sp, fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(16.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = draft, onValueChange = { draft = it.take(80) },
                    modifier = Modifier.weight(1f), singleLine = true,
                    placeholder = { Text("请输入学习任务") },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { addTask() }))
                Button(onClick = addTask, enabled = draft.isNotBlank() && tasks.size < 200,
                    shape = RoundedCornerShape(6.dp)) { Text("添加") }
            }
            Spacer(Modifier.height(16.dp))
            Text("已完成：${tasks.count { it.done }} / ${tasks.size}",
                color = Color(0xFF58646B), fontSize = 14.sp)
            Spacer(Modifier.height(12.dp))
            if (tasks.isEmpty()) Text("暂无任务，添加一项学习计划吧。")
            if (tasks.size >= 200) Text("已达到 200 项上限，请先删除已完成的任务。")
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(tasks, key = { it.id }) { task ->
                    Row(Modifier.fillMaxWidth().background(Color.White, RoundedCornerShape(4.dp))
                        .padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Row(Modifier.weight(1f).toggleable(value = task.done, role = Role.Checkbox,
                            onValueChange = { checked ->
                                tasks = tasks.map { if (it.id == task.id) it.copy(done = checked) else it }
                            }), verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = task.done, onCheckedChange = null)
                            Text(buildAnnotatedString {
                                withStyle(SpanStyle(textDecoration = if (task.done)
                                    TextDecoration.LineThrough else TextDecoration.None)) {
                                    append(task.title)
                                }
                            }, modifier = Modifier.padding(vertical = 14.dp),
                                fontSize = 15.sp,
                                color = if (task.done) Color(0xFF737B7F) else Color(0xFF263238))
                        }
                        TextButton(onClick = { tasks = tasks.filterNot { it.id == task.id } }) { Text("删除") }
                    }
                }
            }
        }
    }
}
