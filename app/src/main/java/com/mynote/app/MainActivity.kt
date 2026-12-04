
package com.mynote.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import android.content.Context
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.dataStore by preferencesDataStore(name = "my_note")
private val NOTES_KEY = stringPreferencesKey("notes")
private val DARK_KEY = booleanPreferencesKey("dark_mode")

data class Note(
    val id: Long,
    val title: String,
    val body: String
)

private fun encodeNotes(notes: List<Note>): String {
    val array = JSONArray()
    notes.forEach {
        array.put(
            JSONObject()
                .put("id", it.id)
                .put("title", it.title)
                .put("body", it.body)
        )
    }
    return array.toString()
}

private fun decodeNotes(raw: String): List<Note> {
    return try {
        val array = JSONArray(raw)
        List(array.length()) { index ->
            val item = array.getJSONObject(index)
            Note(
                item.optLong("id"),
                item.optString("title"),
                item.optString("body")
            )
        }
    } catch (_: Exception) {
        emptyList()
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MyNoteApp()
        }
    }
}

@Composable
fun MyNoteApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val notes by context.dataStore.data
        .map { decodeNotes(it[NOTES_KEY] ?: "[]") }
        .collectAsState(initial = emptyList())

    val darkMode by context.dataStore.data
        .map { it[DARK_KEY] ?: false }
        .collectAsState(initial = false)

    var search by remember { mutableStateOf("") }
    var showEditor by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Note?>(null) }
    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }

    fun saveNotes(updated: List<Note>) {
        scope.launch {
            context.dataStore.edit {
                it[NOTES_KEY] = encodeNotes(updated)
            }
        }
    }

    MaterialTheme(
        colorScheme = if (darkMode) darkColorScheme() else lightColorScheme()
    ) {
        Scaffold { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(16.dp)
            ) {
                Text(
                    text = "یادداشت‌های من",
                    style = MaterialTheme.typography.headlineMedium
                )

                Spacer(Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("حالت تاریک")
                    Switch(
                        checked = darkMode,
                        onCheckedChange = { enabled ->
                            scope.launch {
                                context.dataStore.edit {
                                    it[DARK_KEY] = enabled
                                }
                            }
                        }
                    )
                }

                Spacer(Modifier.height(8.dp))

                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    label = { Text("جست‌وجو در یادداشت‌ها") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                Spacer(Modifier.height(12.dp))

                Button(
                    onClick = {
                        editing = null
                        title = ""
                        body = ""
                        showEditor = true
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("＋ یادداشت جدید")
                }

                Spacer(Modifier.height(12.dp))

                val filtered = notes.filter {
                    it.title.contains(search, ignoreCase = true) ||
                    it.body.contains(search, ignoreCase = true)
                }

                if (filtered.isEmpty()) {
                    Text(
                        text = "هنوز یادداشتی نداری.",
                        modifier = Modifier.padding(12.dp)
                    )
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(filtered, key = { it.id }) { note ->
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        editing = note
                                        title = note.title
                                        body = note.body
                                        showEditor = true
                                    }
                            ) {
                                Column(Modifier.padding(14.dp)) {
                                    Text(
                                        note.title.ifBlank { "بدون عنوان" },
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        note.body,
                                        maxLines = 3
                                    )
                                    TextButton(
                                        onClick = {
                                            saveNotes(notes.filter { it.id != note.id })
                                        }
                                    ) {
                                        Text("حذف یادداشت")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (showEditor) {
            AlertDialog(
                onDismissRequest = { showEditor = false },
                title = {
                    Text(if (editing == null) "یادداشت جدید" else "ویرایش یادداشت")
                },
                text = {
                    Column {
                        OutlinedTextField(
                            value = title,
                            onValueChange = { title = it },
                            label = { Text("عنوان") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = body,
                            onValueChange = { body = it },
                            label = { Text("متن یادداشت") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(150.dp)
                        )
                    }
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            val updated = if (editing == null) {
                                notes + Note(
                                    System.currentTimeMillis(),
                                    title,
                                    body
                                )
                            } else {
                                notes.map {
                                    if (it.id == editing!!.id) {
                                        it.copy(title = title, body = body)
                                    } else it
                                }
                            }
                            saveNotes(updated)
                            showEditor = false
                        }
                    ) {
                        Text("ذخیره")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showEditor = false }) {
                        Text("انصراف")
                    }
                }
            )
        }
    }
}
