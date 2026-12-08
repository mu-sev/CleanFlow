package com.cleanflow.app

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.ArrayDeque
import java.util.Locale

private val HiddenNight = Color(0xFF090D1D)
private val HiddenPanel = Color(0xFF151C34)
private val HiddenPurple = Color(0xFF9B7BFF)
private val HiddenMuted = Color(0xFF9CA8C7)

private data class HiddenEntry(val id: String, val name: String, val size: Long?, val uri: Uri)

@Composable
fun HiddenFilesScreen(padding: PaddingValues, onBack: () -> Unit) {
    val context = LocalContext.current
    var selectedTree by remember { mutableStateOf<Uri?>(null) }
    var entries by remember { mutableStateOf<List<HiddenEntry>>(emptyList()) }
    var scanning by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var refreshKey by remember { mutableIntStateOf(0) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            } catch (_: SecurityException) { }
            selectedTree = uri
            entries = emptyList()
            message = null
            refreshKey++
        }
    }

    LaunchedEffect(selectedTree, refreshKey) {
        val tree = selectedTree ?: return@LaunchedEffect
        scanning = true
        message = null
        try {
            val result = withContext(Dispatchers.IO) { findHiddenEntries(context, tree) }
            entries = result.first
            message = when {
                result.second -> "وصل الفحص إلى الحد الآمن؛ قد توجد عناصر أخرى لم تُفحص."
                result.first.isEmpty() -> "لم تظهر ملفات أو مجلدات مخفية بالاسم داخل المجلد المختار."
                else -> "هذه العناصر أسماؤها تبدأ بنقطة (.) أو تحتوي على مؤشرات إخفاء شائعة."
            }
        } catch (_: Exception) {
            message = "تعذّر قراءة هذا المجلد. جرّب اختيار مجلد آخر."
        } finally {
            scanning = false
        }
    }

    Column(Modifier.fillMaxSize().background(HiddenNight).padding(padding).padding(horizontal = 20.dp)) {
        Row(Modifier.fillMaxWidth().padding(top = 18.dp, bottom = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.Rounded.ArrowBack, null, tint = Color.White) }
            Column(Modifier.weight(1f)) {
                Text("عرض محدود وآمن عبر صلاحية اختيارك", color = HiddenMuted, fontSize = 11.sp)
                Text("الملفات المخفية", color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Bold)
            }
            IconButton(onClick = { if (selectedTree != null) refreshKey++ }, enabled = selectedTree != null) {
                Icon(Icons.Rounded.Refresh, null, tint = Color.White)
            }
        }

        Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(22.dp), colors = CardDefaults.cardColors(containerColor = HiddenPanel)) {
            Column(Modifier.padding(16.dp)) {
                Text("اختر مجلداً للبحث", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                Text("يعرض التطبيق العناصر التي يسمح مزوّد الملفات برؤيتها داخل المجلد المختار فقط. بعض المزوّدات تخفي عناصرها ولا تتيح الوصول إليها.", color = HiddenMuted, fontSize = 12.sp, lineHeight = 19.sp)
                Spacer(Modifier.height(12.dp))
                Button(onClick = { picker.launch(null) }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = HiddenPurple)) {
                    Icon(Icons.Rounded.FolderOpen, null)
                    Spacer(Modifier.width(8.dp))
                    Text(if (selectedTree == null) "اختيار مجلد" else "تغيير المجلد")
                }
            }
        }

        Spacer(Modifier.height(14.dp))
        if (scanning) {
            Box(Modifier.fillMaxWidth().padding(28.dp), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(color = HiddenPurple)
                    Spacer(Modifier.height(10.dp))
                    Text("جارٍ البحث داخل المجلد...", color = HiddenMuted, fontSize = 12.sp)
                }
            }
        } else {
            message?.let { Text(it, color = HiddenMuted, fontSize = 12.sp, lineHeight = 18.sp) }
            if (entries.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                Text("العناصر المعثور عليها: ${entries.size}", color = Color.White, fontWeight = FontWeight.Bold)
                LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(vertical = 10.dp)) {
                    items(entries, key = { it.id }) { entry ->
                        Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = HiddenPanel)) {
                            Column(Modifier.padding(12.dp)) {
                                Text(entry.name, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                Text(if (entry.size != null) hiddenFormatBytes(entry.size) else "الحجم غير متاح", color = HiddenMuted, fontSize = 11.sp)
                                TextButton(onClick = { openHiddenEntry(context, entry) }) { Text("فتح", color = HiddenPurple) }
                            }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Text("لا يتم حذف أو تعديل أي ملف. هذه الأداة لا تفحص مجلدات النظام أو تتجاوز قيود Android.", color = HiddenMuted, fontSize = 11.sp, lineHeight = 17.sp)
    }
}

private suspend fun findHiddenEntries(context: Context, tree: Uri): Pair<List<HiddenEntry>, Boolean> {
    val pending = ArrayDeque<String>()
    pending.add(DocumentsContract.getTreeDocumentId(tree))
    val found = mutableListOf<HiddenEntry>()
    var visited = 0
    var truncated = false
    val maxVisited = 3000
    while (pending.isNotEmpty()) {
        val parentId = pending.removeFirst()
        val children = DocumentsContract.buildChildDocumentsUriUsingTree(tree, parentId)
        context.contentResolver.query(
            children,
            arrayOf(DocumentsContract.Document.COLUMN_DOCUMENT_ID, DocumentsContract.Document.COLUMN_DISPLAY_NAME, DocumentsContract.Document.COLUMN_MIME_TYPE, DocumentsContract.Document.COLUMN_SIZE),
            null, null, null
        )?.use { cursor ->
            val idCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
            val nameCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
            val mimeCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE)
            val sizeCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_SIZE)
            while (cursor.moveToNext()) {
                if (visited >= maxVisited) { truncated = true; break }
                if (idCol < 0 || nameCol < 0 || mimeCol < 0) continue
                visited++
                val id = cursor.getString(idCol) ?: continue
                val name = cursor.getString(nameCol) ?: continue
                val mime = cursor.getString(mimeCol)
                val size = if (sizeCol >= 0 && !cursor.isNull(sizeCol)) cursor.getLong(sizeCol) else null
                val uri = DocumentsContract.buildDocumentUriUsingTree(tree, id)
                if (mime == DocumentsContract.Document.MIME_TYPE_DIR) {
                    if (name.startsWith(".") || name.startsWith("~")) found.add(HiddenEntry(id, name, size, uri))
                    pending.add(id)
                } else if (name.startsWith(".") || name.startsWith("~") || name.endsWith(".nomedia", ignoreCase = true)) {
                    found.add(HiddenEntry(id, name, size, uri))
                }
            }
        }
        if (truncated) break
    }
    return found.sortedBy { it.name.lowercase(Locale.ROOT) } to truncated
}

private fun openHiddenEntry(context: Context, entry: HiddenEntry) {
    try {
        val mime = context.contentResolver.getType(entry.uri) ?: "*/*"
        val intent = Intent(Intent.ACTION_VIEW).setDataAndType(entry.uri, mime).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        context.startActivity(intent)
    } catch (_: Exception) { }
}

private fun hiddenFormatBytes(bytes: Long): String {
    if (bytes < 1024) return "$bytes B"
    if (bytes < 1024L * 1024L) return String.format(Locale.getDefault(), "%.1f KB", bytes / 1024.0)
    if (bytes < 1024L * 1024L * 1024L) return String.format(Locale.getDefault(), "%.1f MB", bytes / (1024.0 * 1024.0))
    return String.format(Locale.getDefault(), "%.2f GB", bytes / (1024.0 * 1024.0 * 1024.0))
}
