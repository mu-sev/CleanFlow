package com.cleanflow.app

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.OpenInNew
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
import java.util.Locale

private val AppsNight = Color(0xFF090D1D)
private val AppsPanel = Color(0xFF151C34)
private val AppsPurple = Color(0xFF9B7BFF)
private val AppsMuted = Color(0xFF9CA8C7)

private data class InstalledApp(val label: String, val packageName: String)

@Composable
fun AppManagerScreen(padding: PaddingValues, onBack: () -> Unit) {
    val context = LocalContext.current
    var apps by remember { mutableStateOf(emptyList<InstalledApp>()) }
    var isLoading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var query by remember { mutableStateOf("") }
    var refresh by remember { mutableIntStateOf(0) }

    LaunchedEffect(refresh) {
        isLoading = true
        error = null
        try {
            apps = loadLaunchableApps(context)
        } catch (_: Exception) {
            error = "تعذّر تحميل قائمة التطبيقات على هذا الجهاز."
            apps = emptyList()
        } finally {
            isLoading = false
        }
    }

    val filtered = remember(apps, query) {
        val term = query.trim().lowercase(Locale.getDefault())
        if (term.isEmpty()) apps else apps.filter {
            it.label.lowercase(Locale.getDefault()).contains(term) ||
                it.packageName.lowercase(Locale.getDefault()).contains(term)
        }
    }

    Column(Modifier.fillMaxSize().background(AppsNight).padding(padding).padding(horizontal = 20.dp)) {
        Row(Modifier.fillMaxWidth().padding(top = 18.dp, bottom = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.Rounded.ArrowBack, contentDescription = "رجوع", tint = Color.White) }
            Column(Modifier.weight(1f)) {
                Text("التطبيقات الظاهرة في قائمة التشغيل", color = AppsMuted, fontSize = 12.sp)
                Text("مدير التطبيقات", color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Bold)
            }
            IconButton(onClick = { refresh++ }) { Icon(Icons.Rounded.Apps, contentDescription = "تحديث", tint = Color.White) }
        }
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            placeholder = { Text("ابحث باسم التطبيق أو الحزمة", color = AppsMuted) },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = AppsMuted) },
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = Color.White, unfocusedTextColor = Color.White,
                focusedBorderColor = AppsPurple, unfocusedBorderColor = AppsMuted, cursorColor = AppsPurple
            )
        )
        Spacer(Modifier.height(12.dp))
        Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = AppsPanel)) {
            Column(Modifier.padding(14.dp)) {
                Text("إدارة آمنة", color = Color.White, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(5.dp))
                Text(
                    "يعرض CleanFlow التطبيقات التي يتيح Android ظهورها في قائمة التشغيل. يمكنك فتح التطبيق أو صفحة معلوماته في إعدادات النظام. لا يتم حذف أي تطبيق من هنا.",
                    color = AppsMuted, fontSize = 11.sp, lineHeight = 17.sp
                )
                Spacer(Modifier.height(8.dp))
                Text("${apps.size} تطبيق", color = AppsPurple, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }
        }
        Spacer(Modifier.height(12.dp))
        when {
            isLoading -> Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = AppsPurple) }
            error != null -> Text(error!!, color = Color(0xFFFF9B9B), fontSize = 12.sp)
            filtered.isEmpty() -> Text("لا توجد تطبيقات مطابقة للبحث.", color = AppsMuted, fontSize = 12.sp)
            else -> LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(bottom = 18.dp)) {
                items(filtered, key = { it.packageName }) { app ->
                    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = AppsPanel)) {
                        Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Surface(color = AppsPurple.copy(alpha = .16f), shape = RoundedCornerShape(12.dp), modifier = Modifier.size(42.dp)) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(app.label.take(1).uppercase(), color = AppsPurple, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                                }
                            }
                            Spacer(Modifier.width(11.dp))
                            Column(Modifier.weight(1f)) {
                                Text(app.label, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                Text(app.packageName, color = AppsMuted, fontSize = 9.sp)
                            }
                            IconButton(onClick = { openInstalledApp(context, app.packageName) }) {
                                Icon(Icons.Rounded.OpenInNew, contentDescription = "فتح التطبيق", tint = AppsPurple)
                            }
                            IconButton(onClick = { openAppDetails(context, app.packageName) }) {
                                Icon(Icons.Rounded.Info, contentDescription = "معلومات التطبيق", tint = AppsMuted)
                            }
                        }
                    }
                }
            }
        }
    }
}

private suspend fun loadLaunchableApps(context: Context): List<InstalledApp> = withContext(Dispatchers.IO) {
    val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
    @Suppress("DEPRECATION")
    val resolved = context.packageManager.queryIntentActivities(intent, 0)
    resolved.mapNotNull { info ->
        val activityInfo = info.activityInfo ?: return@mapNotNull null
        InstalledApp(
            label = info.loadLabel(context.packageManager)?.toString()?.takeIf { it.isNotBlank() } ?: activityInfo.packageName,
            packageName = activityInfo.packageName
        )
    }.distinctBy { it.packageName }.sortedBy { it.label.lowercase(Locale.getDefault()) }
}

private fun openInstalledApp(context: Context, packageName: String) {
    try {
        val launchIntent = context.packageManager.getLaunchIntentForPackage(packageName)
        if (launchIntent != null) context.startActivity(launchIntent)
    } catch (_: Exception) {
        // The app may no longer expose a launchable activity.
    }
}

private fun openAppDetails(context: Context, packageName: String) {
    try {
        context.startActivity(Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.parse("package:$packageName")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        })
    } catch (_: Exception) {
        // Settings may be unavailable on a customized Android build.
    }
}
