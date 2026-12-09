package com.cleanflow.app

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.content.pm.PackageManager
import java.io.File
import android.provider.DocumentsContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.core.content.ContextCompat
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
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.CancellationException
import java.security.MessageDigest
import java.util.ArrayDeque
import java.util.Locale


internal data class ScannedFile(
    val id: String,
    val name: String,
    val size: Long?,
    val mimeType: String?,
    val hash: String?
)

internal data class StorageReport(
    val totalKnownBytes: Long,
    val largeFiles: List<ScannedFile>,
    val temporaryCandidates: List<ScannedFile>,
    val duplicateGroups: List<List<ScannedFile>>,
    val scannedCount: Int,
    val hashSkippedCount: Int,
    val truncated: Boolean
)

@Composable
fun StorageCleanerScreen(padding: PaddingValues, onBack: () -> Unit) {
    val context = LocalContext.current
    val scanViewModel: StorageCleanerViewModel = viewModel()
    val treeUri = scanViewModel.treeUri
    val report = scanViewModel.report
    val isScanning = scanViewModel.isScanning
    val error = scanViewModel.error
    var hasAllFilesAccess by remember { mutableStateOf(hasWholeStorageAccess(context)) }
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasAllFilesAccess = hasWholeStorageAccess(context)
                if (hasAllFilesAccess && scanViewModel.report == null && !scanViewModel.isScanning) {
                    scanViewModel.scan(context)
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(Unit) {
        if (hasAllFilesAccess) {
            scanViewModel.scan(context)
        } else if (scanViewModel.treeUri == null) {
            restorePersistedTreeUri(context)?.let { scanViewModel.selectFolder(context, it) }
        } else if (scanViewModel.report == null && !scanViewModel.isScanning) {
            scanViewModel.scan(context)
        }
    }

    val folderPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) {
            persistSelectedTreeUri(context, uri)
            scanViewModel.selectFolder(context, uri)
        }
    }

    Column(Modifier.fillMaxSize().background(CleanerNight).padding(padding).padding(horizontal = 20.dp)) {
        Row(
            Modifier.fillMaxWidth().padding(top = 18.dp, bottom = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) { Icon(Icons.Rounded.ArrowBack, null, tint = Color.White) }
            Column(Modifier.weight(1f)) {
                Text("تحليل آمن قبل أي تنظيف", color = CleanerMuted, fontSize = 12.sp)
                Text("تنظيف التخزين", color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Bold)
            }
            IconButton(onClick = { scanViewModel.scan(context) }, enabled = treeUri != null || hasAllFilesAccess) {
                Icon(Icons.Rounded.Refresh, null, tint = Color.White)
            }
        }

        Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = CleanerPanel)) {
            Column(Modifier.padding(16.dp)) {
                Text(if (hasAllFilesAccess) "الوصول الشامل مفعّل" else "فحص مساحة التخزين", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                Text(
                    if (hasAllFilesAccess) "يمكن لـ CleanFlow تحليل الملفات المتاحة في مساحة التخزين المشتركة. لن يحذف أو ينقل أي ملف أثناء الفحص. بعض مجلدات Android المحمية تظل غير متاحة." else "لتحليل مساحة التخزين المشتركة بالكامل، فعّل إذن الوصول إلى كل الملفات. يمكنك بدلاً من ذلك اختيار مجلد محدد دون هذا الإذن.",
                    color = CleanerMuted, fontSize = 12.sp, lineHeight = 19.sp
                )
                Spacer(Modifier.height(12.dp))
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && !hasAllFilesAccess) {
                    Button(
                        onClick = {
                            val intent = Intent(android.provider.Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION).apply {
                                data = Uri.parse("package:${context.packageName}")
                            }
                            try { context.startActivity(intent) } catch (_: Exception) {
                                context.startActivity(Intent(android.provider.Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION))
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = CleanerPurple)
                    ) { Text("السماح بالوصول لكل الملفات") }
                    Spacer(Modifier.height(8.dp))
                }
                Button(
                    onClick = { folderPicker.launch(null) },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = CleanerPurple)
                ) {
                    Icon(Icons.Rounded.FolderOpen, null)
                    Spacer(Modifier.width(8.dp))
                    Text(if (treeUri == null) "اختيار مجلد للفحص بدلاً من ذلك" else "اختيار مجلد آخر")
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        when {
            isScanning -> Box(Modifier.fillMaxWidth().padding(30.dp), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(color = CleanerPurple)
                    Spacer(Modifier.height(10.dp))
                    Text("جارٍ تحليل الملفات ومقارنة المحتوى...", color = CleanerMuted, fontSize = 12.sp)
                }
            }
            error != null -> Text(error!!, color = Color(0xFFFF9B9B), fontSize = 12.sp)
            report != null -> {
                val result = report!!
                Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = CleanerPanel)) {
                    Column(Modifier.padding(16.dp)) {
                        Text("ملخص الفحص", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                        CleanerStat("عدد الملفات التي تم فحصها", result.scannedCount.toString())
                        CleanerStat("إجمالي الحجم المعروف", cleanerFormatBytes(result.totalKnownBytes))
                        CleanerStat("ملفات كبيرة (100 MB فأكثر)", result.largeFiles.size.toString())
                        CleanerStat("ملفات مؤقتة محتملة", result.temporaryCandidates.size.toString())
                        CleanerStat("مجموعات متطابقة بالمحتوى", result.duplicateGroups.size.toString())
                    }
                }
                Spacer(Modifier.height(12.dp))
                if (result.truncated || result.hashSkippedCount > 0) {
                    Text(
                        "الفحص محدود للحفاظ على سرعة الجهاز. تم تجاوز حساب البصمة لـ ${result.hashSkippedCount} ملفاً كبيراً أو إضافياً.",
                        color = CleanerMuted, fontSize = 11.sp, lineHeight = 17.sp
                    )
                    Spacer(Modifier.height(8.dp))
                }
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 20.dp)
                ) {
                    if (result.largeFiles.isNotEmpty()) {
                        item { CleanerSectionTitle("أكبر الملفات") }
                        items(result.largeFiles, key = { "large:${it.id}" }) { file ->
                            CleanerFileRow(file, "ملف كبير")
                        }
                    }
                    if (result.temporaryCandidates.isNotEmpty()) {
                        item { CleanerSectionTitle("ملفات مؤقتة محتملة") }
                        items(result.temporaryCandidates, key = { "temp:${it.id}" }) { file ->
                            CleanerFileRow(file, "راجع قبل اتخاذ قرار")
                        }
                    }
                    if (result.duplicateGroups.isNotEmpty()) {
                        item { CleanerSectionTitle("نسخ متطابقة بالمحتوى") }
                        items(result.duplicateGroups.flatten().distinctBy { it.id }, key = { "dup:${it.id}" }) { file ->
                            CleanerFileRow(file, "تطابق SHA-256")
                        }
                    }
                    if (result.largeFiles.isEmpty() && result.temporaryCandidates.isEmpty() && result.duplicateGroups.isEmpty()) {
                        item { Text("لم يتم العثور على عناصر مطابقة للمعايير داخل المجلد المختار.", color = CleanerMuted, fontSize = 12.sp) }
                    }
                }
            }
            else -> Text(
                if (hasAllFilesAccess) "اضغط تحديث لبدء فحص مساحة التخزين المشتركة." else "بعد اختيار مجلد، ستظهر هنا الملفات الكبيرة والملفات المؤقتة المحتملة والنسخ المتطابقة.",
                color = CleanerMuted, fontSize = 12.sp, lineHeight = 19.sp
            )
        }
    }
}

@Composable
private fun CleanerStat(label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = CleanerMuted, fontSize = 12.sp)
        Text(value, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun CleanerSectionTitle(title: String) {
    Text(title, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(top = 8.dp, bottom = 2.dp))
}

@Composable
private fun CleanerFileRow(file: ScannedFile, note: String) {
    Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = CleanerPanel)) {
        Column(Modifier.padding(12.dp)) {
            Text(file.name, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            Text("${cleanerFormatBytes(file.size ?: 0L)} • $note", color = CleanerMuted, fontSize = 10.sp)
        }
    }
}

internal class StorageCleanerViewModel(private val savedStateHandle: SavedStateHandle) : ViewModel() {
    var treeUri by mutableStateOf(savedStateHandle.get<String>("treeUri")?.let(Uri::parse))
        private set
    var report by mutableStateOf<StorageReport?>(null)
        private set
    var isScanning by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set
    private var scanJob: Job? = null

    fun selectFolder(context: Context, uri: Uri) {
        treeUri = uri
        savedStateHandle["treeUri"] = uri.toString()
        report = null
        scan(context)
    }

    fun scan(context: Context) {
        val selected = treeUri
        val wholeStorage = hasWholeStorageAccess(context)
        if (!wholeStorage && selected == null) return
        scanJob?.cancel()
        scanJob = viewModelScope.launch {
            isScanning = true
            error = null
            try {
                report = if (wholeStorage && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    scanWholeSharedStorage(context.applicationContext)
                } else {
                    scanSelectedTree(context.applicationContext, selected ?: return@launch)
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                error = "تعذّر إكمال الفحص. جرّب اختيار مجلد آخر أو أعد المحاولة."
            } finally {
                isScanning = false
            }
        }
    }
}

internal fun hasWholeStorageAccess(context: Context): Boolean =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) Environment.isExternalStorageManager()
    else ContextCompat.checkSelfPermission(context, android.Manifest.permission.READ_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED &&
        restorePersistedTreeUri(context) != null

private suspend fun scanWholeSharedStorage(context: Context): StorageReport = withContext(Dispatchers.IO) {
    val root = Environment.getExternalStorageDirectory()
    val pending = ArrayDeque<File>()
    pending.add(root)
    val files = mutableListOf<ScannedFile>()
    var totalBytes = 0L
    var truncated = false
    var skippedHashes = 0
    var hashedCount = 0
    var hashedBytes = 0L
    val maxFiles = 12000
    val maxHashedFiles = 350
    val maxHashFileBytes = 25L * 1024L * 1024L
    val maxTotalHashBytes = 150L * 1024L * 1024L

    while (pending.isNotEmpty()) {
        val directory = pending.removeFirst()
        val children = try { directory.listFiles() } catch (_: SecurityException) { null } ?: continue
        for (child in children) {
            if (files.size >= maxFiles) { truncated = true; break }
            if (child.isDirectory) {
                val protectedAndroidArea = child.parentFile?.name == "Android" && child.name in setOf("data", "obb")
                if (!protectedAndroidArea) pending.add(child)
                continue
            }
            if (!child.isFile || !child.canRead()) continue
            val size = child.length().takeIf { it >= 0L }
            if (size != null) totalBytes += size
            var hash: String? = null
            if (size != null && size in 1..maxHashFileBytes &&
                hashedCount < maxHashedFiles && hashedBytes + size <= maxTotalHashBytes) {
                hash = hashLocalFile(child)
                if (hash != null) {
                    hashedCount++
                    hashedBytes += size
                } else skippedHashes++
            } else skippedHashes++
            val mime = android.webkit.MimeTypeMap.getSingleton()
                .getMimeTypeFromExtension(child.extension.lowercase(Locale.ROOT))
            files += ScannedFile(child.absolutePath, child.name, size, mime, hash)
        }
        if (truncated) break
    }
    val large = files.filter { (it.size ?: 0L) >= 100L * 1024L * 1024L }
        .sortedByDescending { it.size ?: 0L }
    val extensions = setOf(".tmp", ".temp", ".log", ".cache", ".bak", ".old", ".dmp")
    val temporary = files.filter { f ->
        val lower = f.name.lowercase(Locale.ROOT)
        extensions.any { lower.endsWith(it) } || lower.startsWith("temp_") ||
            lower.startsWith("tmp_") || lower.contains(".tmp.")
    }.sortedByDescending { it.size ?: 0L }
    val duplicates = files.filter { it.hash != null }.groupBy { it.hash }.values.filter { it.size > 1 }
    StorageReport(totalBytes, large, temporary, duplicates, files.size, skippedHashes, truncated)
}

private fun hashLocalFile(file: File): String? = try {
    val digest = MessageDigest.getInstance("SHA-256")
    file.inputStream().buffered().use { input ->
        val buffer = ByteArray(16 * 1024)
        while (true) {
            val count = input.read(buffer)
            if (count < 0) break
            digest.update(buffer, 0, count)
        }
    }
    digest.digest().joinToString("") { "%02x".format(it) }
} catch (_: Exception) { null }

private suspend fun scanSelectedTree(context: Context, treeUri: Uri): StorageReport =
    withContext(Dispatchers.IO) {
        val pending = ArrayDeque<String>()
        pending.add(DocumentsContract.getTreeDocumentId(treeUri))
        val allFiles = mutableListOf<ScannedFile>()
        var knownBytes = 0L
        var truncated = false
        var hashSkipped = 0
        var hashedCount = 0
        var hashedBytes = 0L
        val maxFiles = 2500
        val maxHashedFiles = 350
        val maxHashFileBytes = 25L * 1024L * 1024L
        val maxTotalHashBytes = 150L * 1024L * 1024L

        while (pending.isNotEmpty()) {
            val parentId = pending.removeFirst()
            val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentId)
            val projection = arrayOf(
                DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                DocumentsContract.Document.COLUMN_MIME_TYPE,
                DocumentsContract.Document.COLUMN_SIZE
            )
            context.contentResolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
                val idCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                val nameCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                val mimeCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE)
                val sizeCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_SIZE)
                while (cursor.moveToNext()) {
                    if (idCol < 0 || nameCol < 0) continue
                    if (allFiles.size >= maxFiles) {
                        truncated = true
                        break
                    }
                    val id = cursor.getString(idCol) ?: continue
                    val name = cursor.getString(nameCol) ?: "بدون اسم"
                    val mime = if (mimeCol >= 0) cursor.getString(mimeCol) else null
                    val size = if (sizeCol >= 0 && !cursor.isNull(sizeCol)) cursor.getLong(sizeCol) else null
                    if (mime == DocumentsContract.Document.MIME_TYPE_DIR) {
                        pending.add(id)
                    } else {
                        if (size != null && size > 0) knownBytes += size
                        var hash: String? = null
                        if (size != null && size in 1..maxHashFileBytes &&
                            hashedCount < maxHashedFiles && hashedBytes + size <= maxTotalHashBytes
                        ) {
                            hash = hashDocument(context, DocumentsContract.buildDocumentUriUsingTree(treeUri, id))
                            if (hash != null) {
                                hashedCount++
                                hashedBytes += size
                            }
                        } else {
                            hashSkipped++
                        }
                        allFiles += ScannedFile(id, name, size, mime, hash)
                    }
                }
            }
            if (truncated) break
        }

        val large = allFiles.filter { (it.size ?: 0L) >= 100L * 1024L * 1024L }
            .sortedByDescending { it.size ?: 0L }
        val temporaryExtensions = setOf(".tmp", ".temp", ".log", ".cache", ".bak", ".old", ".dmp")
        val temporary = allFiles.filter { file ->
            val lower = file.name.lowercase(Locale.ROOT)
            temporaryExtensions.any { lower.endsWith(it) } ||
                lower.startsWith("temp_") || lower.startsWith("tmp_") || lower.contains(".tmp.")
        }.sortedByDescending { it.size ?: 0L }
        val duplicates = allFiles.filter { it.hash != null }
            .groupBy { it.hash }
            .values
            .filter { it.size > 1 }
        StorageReport(knownBytes, large, temporary, duplicates, allFiles.size, hashSkipped, truncated)
    }

private fun hashDocument(context: Context, uri: Uri): String? {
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
    } catch (_: Exception) {
        null
    }
}

private fun cleanerFormatBytes(bytes: Long): String {
    if (bytes < 1024) return "$bytes B"
    val kb = bytes / 1024.0
    if (kb < 1024) return String.format(Locale.getDefault(), "%.1f KB", kb)
    val mb = kb / 1024.0
    if (mb < 1024) return String.format(Locale.getDefault(), "%.1f MB", mb)
    return String.format(Locale.getDefault(), "%.2f GB", mb / 1024.0)
}
