package com.cleanflow.app

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.InsertDriveFile
import androidx.compose.material.icons.rounded.OpenInNew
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
import kotlinx.coroutines.launch
import java.util.Locale


private data class BrowserItem(
    val id: String,
    val name: String,
    val mimeType: String?,
    val size: Long?,
    val modified: Long?
) {
    val isDirectory: Boolean get() = mimeType == DocumentsContract.Document.MIME_TYPE_DIR
}

private data class FolderLevel(val id: String, val name: String)
private data class PickedFileInfo(val name: String, val size: Long?, val mimeType: String?)

@Composable
fun FileManagerScreen(padding: PaddingValues, onBack: () -> Unit) {
    val context = LocalContext.current
    val restoredTree = remember(context) { restorePersistedTreeUri(context) }
    var treeUri by remember { mutableStateOf(restoredTree) }
    var currentDocumentId by remember { mutableStateOf(restoredTree?.let { runCatching { DocumentsContract.getTreeDocumentId(it) }.getOrNull() }) }
    var folderStack by remember { mutableStateOf(restoredTree?.let { listOf(FolderLevel(DocumentsContract.getTreeDocumentId(it), "المجلد المختار")) } ?: emptyList()) }
    var entries by remember { mutableStateOf(emptyList<BrowserItem>()) }
    var isLoading by remember { mutableStateOf(false) }
    var refreshCounter by remember { mutableIntStateOf(0) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var pickedFile by remember { mutableStateOf<PickedFileInfo?>(null) }
    var pickedFileUri by remember { mutableStateOf<Uri?>(null) }
    var selectionMode by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var showDeleteConfirmation by remember { mutableStateOf(false) }
    var operationMessage by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    val folderPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) {
            persistSelectedTreeUri(context, uri)
            selectedIds = emptySet()
            selectionMode = false
            operationMessage = null
            val rootId = DocumentsContract.getTreeDocumentId(uri)
            treeUri = uri
            currentDocumentId = rootId
            folderStack = listOf(FolderLevel(rootId, "المجلد المختار"))
            errorMessage = null
            pickedFile = null
            pickedFileUri = null
        }
    }

    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            } catch (_: SecurityException) {
                // Some document providers do not offer persistable permissions.
            }
            pickedFileUri = uri
        }
    }

    LaunchedEffect(pickedFileUri) {
        val uri = pickedFileUri ?: return@LaunchedEffect
        pickedFile = queryPickedFileInfo(context, uri)
    }

    LaunchedEffect(treeUri, currentDocumentId, refreshCounter) {
        val uri = treeUri
        val parentId = currentDocumentId
        if (uri == null || parentId == null) {
            entries = emptyList()
            return@LaunchedEffect
        }
        isLoading = true
        errorMessage = null
        try {
            entries = queryFolderChildren(context, uri, parentId)
        } catch (exception: Exception) {
            entries = emptyList()
            errorMessage = "تعذّر قراءة هذا المجلد. جرّب اختيار مجلد آخر."
        } finally {
            isLoading = false
        }
    }

    fun openPickedDocument(uri: Uri, mimeType: String?) {
        try {
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, mimeType ?: context.contentResolver.getType(uri) ?: "*/*")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(intent)
        } catch (_: Exception) {
            errorMessage = "لا يوجد تطبيق مناسب لفتح هذا الملف على الجهاز."
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(FileNight)
            .padding(padding)
            .padding(horizontal = 20.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 18.dp, bottom = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.Rounded.ArrowBack, contentDescription = "رجوع", tint = Color.White)
            }
            Column(Modifier.weight(1f)) {
                Text("ملفاتك في مكان واحد", color = FileMuted, fontSize = 12.sp)
                Text("مدير الملفات", color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Bold)
            }
            TextButton(onClick = { selectionMode = !selectionMode; selectedIds = emptySet() },
                enabled = entries.any { !it.isDirectory }) {
                Text(if (selectionMode) "إلغاء التحديد" else "تحديد", color = FilePurple, fontSize = 12.sp)
            }
            IconButton(onClick = { if (treeUri != null && currentDocumentId != null) refreshCounter++ }, enabled = treeUri != null) {
                Icon(Icons.Rounded.Refresh, contentDescription = "تحديث", tint = Color.White)
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = FilePanel)
        ) {
            Column(Modifier.padding(16.dp)) {
                Text("الوصول الآمن للملفات", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Spacer(Modifier.height(6.dp))
                Text(
                    "اختر مجلداً لاستعراض محتوياته، أو اختر ملفاً مباشرة. لن يطلب التطبيق صلاحية الوصول الشامل للتخزين.",
                    color = FileMuted,
                    fontSize = 12.sp,
                    lineHeight = 19.sp
                )
                Spacer(Modifier.height(14.dp))
                Button(
                    onClick = { folderPicker.launch(null) },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = FilePurple)
                ) {
                    Icon(Icons.Rounded.FolderOpen, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(if (treeUri == null) "اختيار مجلد من الجهاز" else "تغيير المجلد")
                }
                OutlinedButton(
                    onClick = { filePicker.launch(arrayOf("*/*")) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.InsertDriveFile, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("اختيار ملف وفتحه")
                }
            }
        }

        pickedFile?.let { info ->
            Spacer(Modifier.height(12.dp))
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = FilePanel)
            ) {
                Column(Modifier.padding(14.dp)) {
                    Text("الملف المحدد", color = FileMuted, fontSize = 12.sp)
                    Text(info.name, color = Color.White, fontWeight = FontWeight.SemiBold)
                    Text("النوع: ${info.mimeType ?: "غير معروف"}", color = FileMuted, fontSize = 11.sp)
                    Text("الحجم: ${formatFileSize(info.size)}", color = FileMuted, fontSize = 11.sp)
                    TextButton(onClick = { pickedFileUri?.let { openPickedDocument(it, info.mimeType) } }) {
                        Icon(Icons.Rounded.OpenInNew, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("فتح الملف")
                    }
                }
            }
        }

        if (treeUri != null) {
            operationMessage?.let { Text(it, color = FileMuted, fontSize = 11.sp, lineHeight = 16.sp) }
            Spacer(Modifier.height(16.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("محتويات المجلد", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 17.sp, modifier = Modifier.weight(1f))
                Text("${entries.size} عنصر", color = FileMuted, fontSize = 11.sp)
            }
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    folderStack.joinToString("  /  ") { it.name },
                    color = FileMuted,
                    fontSize = 11.sp,
                    modifier = Modifier.weight(1f)
                )
                TextButton(
                    onClick = {
                        if (folderStack.size > 1) {
                            folderStack = folderStack.dropLast(1)
                            currentDocumentId = folderStack.last().id
                        }
                    },
                    enabled = folderStack.size > 1
                ) { Text("للأعلى") }
            }
            if (selectionMode) {
                Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("تم تحديد ${selectedIds.size} ملف", color = FileMuted, fontSize = 12.sp, modifier = Modifier.weight(1f))
                    Button(onClick = { showDeleteConfirmation = true }, enabled = selectedIds.isNotEmpty(),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFB83D58))) {
                        Icon(Icons.Rounded.Delete, contentDescription = null)
                        Spacer(Modifier.width(5.dp))
                        Text("حذف المحدد")
                    }
                }
            }
            when {
                isLoading -> Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = FilePurple)
                }
                errorMessage != null -> Text(errorMessage!!, color = Color(0xFFFF9B9B), fontSize = 12.sp)
                entries.isEmpty() -> Text("هذا المجلد فارغ أو لا يحتوي على عناصر يمكن عرضها.", color = FileMuted, fontSize = 12.sp)
                else -> LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 18.dp)
                ) {
                    items(entries, key = { it.id }) { item ->
                        Card(
                            modifier = Modifier.fillMaxWidth().clickable(enabled = !selectionMode) {
                                if (item.isDirectory) {
                                    folderStack = folderStack + FolderLevel(item.id, item.name)
                                    currentDocumentId = item.id
                                } else {
                                    val documentUri = DocumentsContract.buildDocumentUriUsingTree(treeUri!!, item.id)
                                    openPickedDocument(documentUri, item.mimeType)
                                }
                            },
                            colors = CardDefaults.cardColors(containerColor = FilePanel),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Row(
                                Modifier.fillMaxWidth().padding(13.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    if (item.isDirectory) Icons.Rounded.Folder else Icons.Rounded.InsertDriveFile,
                                    contentDescription = null,
                                    tint = if (item.isDirectory) Color(0xFFFFC36E) else FilePurple,
                                    modifier = Modifier.size(25.dp)
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(item.name, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        if (item.isDirectory) "مجلد" else formatFileSize(item.size),
                                        color = FileMuted,
                                        fontSize = 10.sp
                                    )
                                }
                                if (selectionMode && !item.isDirectory) {
                                    Checkbox(checked = item.id in selectedIds, onCheckedChange = { checked ->
                                        selectedIds = if (checked) selectedIds + item.id else selectedIds - item.id
                                    })
                                } else if (item.isDirectory) {
                                    Text("فتح", color = FilePurple, fontSize = 11.sp)
                                } else {
                                    Icon(Icons.Rounded.OpenInNew, contentDescription = "فتح الملف", tint = FileMuted)
                                }
                            }
                        }
                    }
                }
            }
        } else {
            Spacer(Modifier.height(16.dp))
            Text(
                "لم يتم اختيار مجلد بعد. اضغط على «اختيار مجلد من الجهاز» لبدء استعراض الملفات.",
                color = FileMuted,
                fontSize = 12.sp,
                lineHeight = 19.sp
            )
        }

        if (errorMessage != null && treeUri == null) {
            Text(errorMessage!!, color = Color(0xFFFF9B9B), fontSize = 12.sp)
        }
    }

    if (showDeleteConfirmation) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirmation = false },
            title = { Text("تأكيد حذف الملفات") },
            text = { Text("سيحاول CleanFlow حذف ${selectedIds.size} ملفاً من المجلد الأصلي. لا يمكن التراجع عن الحذف إذا أكّده مزوّد الملفات.") },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteConfirmation = false
                    val selected = entries.filter { it.id in selectedIds && !it.isDirectory }
                    val activeTree = treeUri
                    if (activeTree != null) scope.launch {
                        val result = withContext(Dispatchers.IO) {
                            var deleted = 0
                            var failed = 0
                            selected.forEach { item ->
                                val documentUri = DocumentsContract.buildDocumentUriUsingTree(activeTree, item.id)
                                try {
                                    if (DocumentsContract.deleteDocument(context.contentResolver, documentUri)) deleted++ else failed++
                                } catch (_: Exception) { failed++ }
                            }
                            deleted to failed
                        }
                        selectedIds = emptySet()
                        selectionMode = false
                        refreshCounter++
                        operationMessage = if (result.second == 0) "تم حذف ${result.first} ملفاً من المجلد الأصلي."
                            else "تم حذف ${result.first} ملفاً، وتعذّر حذف ${result.second}. قد لا يدعم المزوّد الحذف."
                    }
                }) { Text("تأكيد الحذف", color = Color(0xFFB83D58)) }
            },
            dismissButton = { TextButton(onClick = { showDeleteConfirmation = false }) { Text("إلغاء") } }
        )
    }
}

private suspend fun queryFolderChildren(
    context: Context,
    treeUri: Uri,
    parentDocumentId: String
): List<BrowserItem> = withContext(Dispatchers.IO) {
    val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentDocumentId)
    val projection = arrayOf(
        DocumentsContract.Document.COLUMN_DOCUMENT_ID,
        DocumentsContract.Document.COLUMN_DISPLAY_NAME,
        DocumentsContract.Document.COLUMN_MIME_TYPE,
        DocumentsContract.Document.COLUMN_SIZE,
        DocumentsContract.Document.COLUMN_LAST_MODIFIED
    )
    val result = mutableListOf<BrowserItem>()
    context.contentResolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
        val idColumn = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
        val nameColumn = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
        val mimeColumn = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE)
        val sizeColumn = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_SIZE)
        val modifiedColumn = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_LAST_MODIFIED)
        while (cursor.moveToNext()) {
            if (idColumn < 0 || nameColumn < 0) continue
            result += BrowserItem(
                id = cursor.getString(idColumn),
                name = cursor.getString(nameColumn) ?: "بدون اسم",
                mimeType = if (mimeColumn >= 0) cursor.getString(mimeColumn) else null,
                size = if (sizeColumn >= 0 && !cursor.isNull(sizeColumn)) cursor.getLong(sizeColumn) else null,
                modified = if (modifiedColumn >= 0 && !cursor.isNull(modifiedColumn)) cursor.getLong(modifiedColumn) else null
            )
        }
    }
    result.sortedWith(compareByDescending<BrowserItem> { it.isDirectory }.thenBy { it.name.lowercase(Locale.getDefault()) })
}

private suspend fun queryPickedFileInfo(context: Context, uri: Uri): PickedFileInfo =
    withContext(Dispatchers.IO) {
        var name = uri.lastPathSegment ?: "ملف محدد"
        var size: Long? = null
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val nameColumn = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                val sizeColumn = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (nameColumn >= 0) name = cursor.getString(nameColumn) ?: name
                if (sizeColumn >= 0 && !cursor.isNull(sizeColumn)) size = cursor.getLong(sizeColumn)
            }
        }
        PickedFileInfo(name, size, context.contentResolver.getType(uri))
    }

private fun formatFileSize(bytes: Long?): String {
    if (bytes == null || bytes < 0) return "الحجم غير متاح"
    if (bytes < 1024) return "$bytes بايت"
    val kb = bytes / 1024.0
    if (kb < 1024) return String.format(Locale.getDefault(), "%.1f KB", kb)
    val mb = kb / 1024.0
    if (mb < 1024) return String.format(Locale.getDefault(), "%.1f MB", mb)
    return String.format(Locale.getDefault(), "%.2f GB", mb / 1024.0)
}
