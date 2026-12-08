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
import java.security.MessageDigest
import java.util.ArrayDeque
import java.util.Locale

private val DuplicateNight = Color(0xFF090D1D)
private val DuplicatePanel = Color(0xFF151C34)
private val DuplicatePurple = Color(0xFF9B7BFF)
private val DuplicateMuted = Color(0xFF9CA8C7)

private data class DuplicateFile(val id: String, val name: String, val size: Long, val uri: Uri)
private data class DuplicateReport(val groups: List<List<DuplicateFile>>, val scanned: Int, val skipped: Int, val truncated: Boolean)

@Composable
fun DuplicateFilesScreen(padding: PaddingValues, onBack: () -> Unit) {
    val context = LocalContext.current
    var tree by remember { mutableStateOf<Uri?>(null) }
    var report by remember { mutableStateOf<DuplicateReport?>(null) }
    var scanning by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var refreshKey by remember { mutableIntStateOf(0) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            } catch (_: SecurityException) { }
            tree = uri
            report = null
            message = null
            refreshKey++
        }
    }

    LaunchedEffect(tree, refreshKey) {
        val selected = tree ?: return@LaunchedEffect
        scanning = true
        message = null
        try {
            report = withContext(Dispatchers.IO) { scanDuplicates(context, selected) }
        } catch (_: Exception) {
            message = "تعذّر إكمال الفحص. اختر مجلداً آخر أو أعد المحاولة."
        } finally {
            scanning = false
        }
    }

    Column(Modifier.fillMaxSize().background(DuplicateNight).padding(padding).padding(horizontal = 20.dp)) {
        Row(Modifier.fillMaxWidth().padding(top = 18.dp, bottom = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.Rounded.ArrowBack, null, tint = Color.White) }
            Column(Modifier.weight(1f)) {
                Text("مقارنة المحتوى قبل أي قرار", color = DuplicateMuted, fontSize = 12.sp)
                Text("الملفات المكررة", color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Bold)
            }
            IconButton(onClick = { if (tree != null) refreshKey++ }, enabled = tree != null) {
                Icon(Icons.Rounded.Refresh, null, tint = Color.White)
            }
        }
        Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(22.dp), colors = CardDefaults.cardColors(containerColor = DuplicatePanel)) {
            Column(Modifier.padding(16.dp)) {
                Text("اختر مجلداً للبحث عن النسخ المتطابقة", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                Text("يفحص التطبيق الملفات داخل المجلد المختار فقط، ويقارن بصمة SHA-256 بعد مطابقة الأحجام. لا يحذف أو ينقل أي ملف.", color = DuplicateMuted, fontSize = 12.sp, lineHeight = 19.sp)
                Spacer(Modifier.height(12.dp))
                Button(onClick = { picker.launch(null) }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = DuplicatePurple)) {
                    Icon(Icons.Rounded.FolderOpen, null)
                    Spacer(Modifier.width(8.dp))
                    Text(if (tree == null) "اختيار مجلد" else "اختيار مجلد آخر")
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        if (scanning) {
            Box(Modifier.fillMaxWidth().padding(28.dp), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(color = DuplicatePurple)
                    Spacer(Modifier.height(10.dp))
                    Text("جارٍ فحص الملفات ومقارنة البصمات...", color = DuplicateMuted, fontSize = 12.sp)
                }
            }
        } else {
            message?.let { Text(it, color = Color(0xFFFF9B9B), fontSize = 12.sp) }
            report?.let { result ->
                Text("تم فحص " + result.scanned + " ملفاً • مجموعات التكرار: " + result.groups.size, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                if (result.skipped > 0 || result.truncated) {
                    Spacer(Modifier.height(6.dp))
                    Text("تم تجاوز حساب البصمة لـ " + result.skipped + " ملفاً بسبب حدود الأداء، وقد يكون الفحص غير شامل.", color = DuplicateMuted, fontSize = 11.sp, lineHeight = 17.sp)
                }
                Spacer(Modifier.height(8.dp))
                if (result.groups.isEmpty()) {
                    Text("لم يتم العثور على نسخ متطابقة ضمن الملفات التي أمكن فحصها.", color = DuplicateMuted, fontSize = 12.sp)
                } else {
                    LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(bottom = 18.dp)) {
                        items(result.groups.flatten(), key = { it.id }) { file ->
                            Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = DuplicatePanel)) {
                                Column(Modifier.padding(12.dp)) {
                                    Text(file.name, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                    Text(duplicateFormatBytes(file.size) + " • نسخة مطابقة", color = DuplicateMuted, fontSize = 11.sp)
                                    TextButton(onClick = { openDuplicateFile(context, file) }) { Text("فتح الملف", color = DuplicatePurple) }
                                }
                            }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Text("الفحص محدود للحفاظ على أداء الجهاز. لن يتم حذف أي نسخة تلقائياً.", color = DuplicateMuted, fontSize = 11.sp, lineHeight = 17.sp)
    }
}

private suspend fun scanDuplicates(context: Context, tree: Uri): DuplicateReport {
    val candidates = withContext(Dispatchers.IO) {
        val pending = ArrayDeque<String>()
        pending.add(DocumentsContract.getTreeDocumentId(tree))
        val files = mutableListOf<DuplicateFile>()
        var truncated = false
        val maxFiles = 2500
        while (pending.isNotEmpty()) {
            val parent = pending.removeFirst()
            val children = DocumentsContract.buildChildDocumentsUriUsingTree(tree, parent)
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
                    if (files.size >= maxFiles) { truncated = true; break }
                    if (idCol < 0 || nameCol < 0 || mimeCol < 0 || sizeCol < 0) continue
                    val id = cursor.getString(idCol) ?: continue
                    val mime = cursor.getString(mimeCol)
                    if (mime == DocumentsContract.Document.MIME_TYPE_DIR) {
                        pending.add(id)
                    } else if (!cursor.isNull(sizeCol)) {
                        val size = cursor.getLong(sizeCol)
                        if (size > 0L) {
                            val name = cursor.getString(nameCol) ?: "بدون اسم"
                            files.add(DuplicateFile(id, name, size, DocumentsContract.buildDocumentUriUsingTree(tree, id)))
                        }
                    }
                }
            }
            if (truncated) break
        }
        Triple(files, truncated, files.size)
    }

    val files = candidates.first
    val eligible = files.groupBy { it.size }.values.filter { it.size > 1 }.flatten()
    val hashes = mutableMapOf<String, MutableList<DuplicateFile>>()
    var hashedCount = 0
    var hashedBytes = 0L
    var skipped = 0
    val maxHashFileBytes = 25L * 1024L * 1024L
    val maxTotalHashBytes = 150L * 1024L * 1024L
    val maxHashedFiles = 350
    for (file in eligible) {
        if (file.size > maxHashFileBytes || hashedCount >= maxHashedFiles || hashedBytes + file.size > maxTotalHashBytes) {
            skipped++
            continue
        }
        val hash = hashDuplicateDocument(context, file.uri)
        if (hash == null) {
            skipped++
        } else {
            hashes.getOrPut(hash) { mutableListOf() }.add(file)
            hashedCount++
            hashedBytes += file.size
        }
    }
    val groups = hashes.values.filter { it.size > 1 }.sortedByDescending { it.first().size }
    return DuplicateReport(groups, files.size, skipped, candidates.second)
}

private fun hashDuplicateDocument(context: Context, uri: Uri): String? {
    return try {
        val digest = MessageDigest.getInstance("SHA-256")
        context.contentResolver.openInputStream(uri)?.use { input ->
            val buffer = ByteArray(16 * 1024)
            while (true) {
                val count = input.read(buffer)
                if (count < 0) break
                digest.update(buffer, 0, count)
            }
        } ?: return null
        digest.digest().joinToString("") { "%02x".format(it) }
    } catch (_: Exception) { null }
}

private fun openDuplicateFile(context: Context, file: DuplicateFile) {
    try {
        val mime = context.contentResolver.getType(file.uri) ?: "*/*"
        context.startActivity(Intent(Intent.ACTION_VIEW).setDataAndType(file.uri, mime).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION))
    } catch (_: Exception) { }
}

private fun duplicateFormatBytes(bytes: Long): String {
    if (bytes < 1024) return "$bytes B"
    if (bytes < 1024L * 1024L) return String.format(Locale.getDefault(), "%.1f KB", bytes / 1024.0)
    if (bytes < 1024L * 1024L * 1024L) return String.format(Locale.getDefault(), "%.1f MB", bytes / (1024.0 * 1024.0))
    return String.format(Locale.getDefault(), "%.2f GB", bytes / (1024.0 * 1024.0 * 1024.0))
}
