package com.cleanflow.app

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

private val TrashNight = Color(0xFF090D1D)
private val TrashPanel = Color(0xFF151C34)
private val TrashPurple = Color(0xFF9B7BFF)
private val TrashMuted = Color(0xFF9CA8C7)

private data class TrashEntry(
    val id: String,
    val name: String,
    val mime: String,
    val size: Long,
    val storedName: String,
    val originalUri: String
)

@Composable
fun TrashScreen(padding: PaddingValues, onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var entries by remember { mutableStateOf(loadTrashEntries(context)) }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var pendingRestore by remember { mutableStateOf<TrashEntry?>(null) }

    val importPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            busy = true
            message = null
            scope.launch {
                val result = withContext(Dispatchers.IO) { saveCopyToTrash(context, uri) }
                entries = loadTrashEntries(context)
                message = if (result) "تم حفظ نسخة داخل سلة CleanFlow. الملف الأصلي لم يتم حذفه." else "تعذّر نسخ الملف. تأكد من إمكانية الوصول إليه ثم حاول مجدداً."
                busy = false
            }
        }
    }

    val restorePicker = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("*/*")) { destination ->
        val entry = pendingRestore
        if (destination != null && entry != null) {
            busy = true
            scope.launch {
                val success = withContext(Dispatchers.IO) { restoreTrashCopy(context, entry, destination) }
                if (success) {
                    removeTrashEntry(context, entry)
                    entries = loadTrashEntries(context)
                    message = "تمت استعادة النسخة إلى المكان الذي اخترته."
                } else {
                    message = "لم تكتمل الاستعادة. احتفظنا بالنسخة داخل السلة."
                }
                pendingRestore = null
                busy = false
            }
        } else {
            pendingRestore = null
        }
    }

    Column(Modifier.fillMaxSize().background(TrashNight).padding(padding).padding(horizontal = 20.dp)) {
        Row(Modifier.fillMaxWidth().padding(top = 18.dp, bottom = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.Rounded.ArrowBack, null, tint = Color.White) }
            Column(Modifier.weight(1f)) {
                Text("نسخ احتياطية محلية", color = TrashMuted, fontSize = 12.sp)
                Text("سلة CleanFlow", color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Bold)
            }
        }

        Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(22.dp), colors = CardDefaults.cardColors(containerColor = TrashPanel)) {
            Column(Modifier.padding(16.dp)) {
                Text("احتفظ بنسخة واستعدها وقتما تحتاج", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                Text(
                    "اختر ملفاً لنسخ نسخة منه إلى مساحة التطبيق الخاصة. لا نحذف الملف الأصلي تلقائياً، ولا نستطيع استعادة ملفات حُذفت نهائياً قبل حفظ نسخة منها هنا.",
                    color = TrashMuted, fontSize = 12.sp, lineHeight = 19.sp
                )
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = { importPicker.launch(arrayOf("*/*")) },
                    enabled = !busy,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = TrashPurple)
                ) {
                    Icon(Icons.Rounded.FolderOpen, null)
                    Spacer(Modifier.width(8.dp))
                    Text("إضافة نسخة إلى السلة")
                }
            }
        }

        Spacer(Modifier.height(14.dp))
        message?.let { Text(it, color = Color(0xFF9FE3B4), fontSize = 12.sp, lineHeight = 18.sp) }
        if (busy) {
            Box(Modifier.fillMaxWidth().padding(22.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = TrashPurple)
            }
        }
        Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("النسخ المحفوظة", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp, modifier = Modifier.weight(1f))
            Text("${entries.size} ملف", color = TrashMuted, fontSize = 11.sp)
        }
        if (entries.isEmpty()) {
            Text("السلة فارغة حالياً. أضف نسخة من ملف لتظهر هنا.", color = TrashMuted, fontSize = 12.sp)
        } else {
            LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(9.dp), contentPadding = PaddingValues(bottom = 18.dp)) {
                items(entries, key = { it.id }) { entry ->
                    Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = TrashPanel)) {
                        Column(Modifier.fillMaxWidth().padding(13.dp)) {
                            Text(entry.name, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            Text(trashFormatSize(entry.size), color = TrashMuted, fontSize = 11.sp)
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                TextButton(onClick = {
                                    pendingRestore = entry
                                    restorePicker.launch(entry.name)
                                }, enabled = !busy) {
                                    Icon(Icons.Rounded.Restore, null)
                                    Spacer(Modifier.width(4.dp))
                                    Text("استعادة")
                                }
                                TextButton(onClick = {
                                    removeTrashEntry(context, entry)
                                    entries = loadTrashEntries(context)
                                    message = "تم حذف النسخة المحفوظة من سلة CleanFlow فقط."
                                }, enabled = !busy) {
                                    Icon(Icons.Rounded.DeleteOutline, null)
                                    Spacer(Modifier.width(4.dp))
                                    Text("حذف النسخة", color = Color(0xFFFFA0A0))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun trashPrefs(context: Context) =
    context.getSharedPreferences("cleanflow_trash_v1", Context.MODE_PRIVATE)

private fun loadTrashEntries(context: Context): List<TrashEntry> {
    val raw = trashPrefs(context).getString("entries", "[]") ?: "[]"
    return try {
        val json = JSONArray(raw)
        (0 until json.length()).mapNotNull { index ->
            val item = json.optJSONObject(index) ?: return@mapNotNull null
            TrashEntry(
                id = item.optString("id"),
                name = item.optString("name"),
                mime = item.optString("mime", "*/*"),
                size = item.optLong("size"),
                storedName = item.optString("storedName"),
                originalUri = item.optString("originalUri")
            )
        }.filter { File(File(context.filesDir, "cleanflow_trash"), it.storedName).isFile }
    } catch (_: Exception) { emptyList() }
}

private fun saveTrashEntries(context: Context, entries: List<TrashEntry>) {
    val json = JSONArray()
    entries.forEach { entry ->
        json.put(JSONObject().apply {
            put("id", entry.id)
            put("name", entry.name)
            put("mime", entry.mime)
            put("size", entry.size)
            put("storedName", entry.storedName)
            put("originalUri", entry.originalUri)
        })
    }
    trashPrefs(context).edit().putString("entries", json.toString()).apply()
}

private fun saveCopyToTrash(context: Context, source: Uri): Boolean {
    return try {
        val dir = File(context.filesDir, "cleanflow_trash").apply { mkdirs() }
        val id = UUID.randomUUID().toString()
        val name = queryTrashDisplayName(context, source) ?: "file_$id"
        val storedName = "$id.bin"
        val destination = File(dir, storedName)
        context.contentResolver.openInputStream(source)?.use { input ->
            destination.outputStream().use { output -> input.copyTo(output) }
        } ?: return false
        val entry = TrashEntry(
            id = id,
            name = name,
            mime = context.contentResolver.getType(source) ?: "*/*",
            size = destination.length(),
            storedName = storedName,
            originalUri = source.toString()
        )
        saveTrashEntries(context, loadTrashEntries(context) + entry)
        true
    } catch (_: Exception) { false }
}

private fun queryTrashDisplayName(context: Context, uri: Uri): String? {
    return try {
        context.contentResolver.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) cursor.getString(0) else null
        }
    } catch (_: Exception) { null }
}

private fun restoreTrashCopy(context: Context, entry: TrashEntry, destination: Uri): Boolean {
    return try {
        val source = File(File(context.filesDir, "cleanflow_trash"), entry.storedName)
        if (!source.isFile) return false
        context.contentResolver.openOutputStream(destination, "w")?.use { output ->
            source.inputStream().use { input -> input.copyTo(output) }
        } ?: return false
        true
    } catch (_: Exception) { false }
}

private fun removeTrashEntry(context: Context, entry: TrashEntry) {
    File(File(context.filesDir, "cleanflow_trash"), entry.storedName).delete()
    saveTrashEntries(context, loadTrashEntries(context).filterNot { it.id == entry.id })
}

private fun trashFormatSize(bytes: Long): String {
    if (bytes < 1024) return "$bytes B"
    if (bytes < 1024L * 1024L) return String.format("%.1f KB", bytes / 1024.0)
    if (bytes < 1024L * 1024L * 1024L) return String.format("%.1f MB", bytes / (1024.0 * 1024.0))
    return String.format("%.2f GB", bytes / (1024.0 * 1024.0 * 1024.0))
}
