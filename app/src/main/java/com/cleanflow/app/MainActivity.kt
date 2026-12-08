package com.cleanflow.app

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale

private val Night = Color(0xFF090D1D)
private val Panel = Color(0xFF151C34)
private val Purple = Color(0xFF9B7BFF)
private val Cyan = Color(0xFF59D7E8)
private val Muted = Color(0xFF9CA8C7)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { CleanFlowApp() }
    }
}

private data class ToolItem(val title: String, val subtitle: String, val icon: ImageVector, val tint: Color)
private data class RamStats(val total: Long, val available: Long, val low: Boolean)
private data class BatteryStats(val level: Int, val status: String, val health: String, val temperature: String, val voltage: String, val plugged: String)

@Composable
private fun CleanFlowApp() {
    var selected by remember { mutableStateOf("الرئيسية") }
    val context = LocalContext.current
    BackHandler(enabled = selected !in setOf("الرئيسية", "الأدوات", "ملفاتي", "الإعدادات")) {
        selected = "الرئيسية"
    }
    var ram by remember { mutableStateOf(readRam(context)) }
    var battery by remember { mutableStateOf(readBattery(context)) }
    val tools = listOf(
        ToolItem("تنظيف التخزين", "حلّل المساحة بأمان", Icons.Rounded.CleaningServices, Purple),
        ToolItem("الملفات المخفية", "ابحث عن الملفات المؤقتة", Icons.Rounded.VisibilityOff, Cyan),
        ToolItem("مدير الملفات", "ملفاتك في مكان واحد", Icons.Rounded.Folder, Color(0xFFFFC36E)),
        ToolItem("استرجاع المحذوفات", "سلة CleanFlow", Icons.Rounded.Restore, Color(0xFF73C8FF)),
        ToolItem("مراقبة الذاكرة", "نظرة على استخدام RAM", Icons.Rounded.Memory, Color(0xFF8FE0B0)),
        ToolItem("البطارية", "معلومات حالة البطارية", Icons.Rounded.BatteryChargingFull, Color(0xFFFF9B9B)),
        ToolItem("مدير التطبيقات", "التطبيقات المثبتة", Icons.Rounded.Apps, Purple),
        ToolItem("الملفات المكررة", "راجع قبل الحذف", Icons.Rounded.ContentCopy, Cyan),
        ToolItem("الخصوصية", "اختصارات أذونات الجهاز", Icons.Rounded.Security, Color(0xFF8FE0B0)),
        ToolItem("أدوات ذكية", "أدوات يومية مفيدة", Icons.Rounded.AutoAwesome, Color(0xFFFFC36E))
    )
    MaterialTheme(colorScheme = darkColorScheme(background = Night, surface = Panel, primary = Purple)) {
        Scaffold(containerColor = Night, bottomBar = {
            NavigationBar(containerColor = Panel) {
                listOf("الرئيسية" to Icons.Rounded.Home, "الأدوات" to Icons.Rounded.GridView, "ملفاتي" to Icons.Rounded.Folder, "الإعدادات" to Icons.Rounded.Settings).forEach { pair ->
                    NavigationBarItem(selected == pair.first, { selected = pair.first }, icon = { Icon(pair.second, null) }, label = { Text(pair.first, fontSize = 10.sp) })
                }
            }
        }) { padding ->
            when (selected) {
                "مراقبة الذاكرة" -> RamScreen(ram, { ram = readRam(context) }, padding) { selected = "الرئيسية" }
                "البطارية" -> BatteryScreen(battery, { battery = readBattery(context) }, padding) { selected = "الرئيسية" }
                "مدير الملفات", "ملفاتي" -> FileManagerScreen(padding) { selected = "الرئيسية" }
                "تنظيف التخزين" -> StorageCleanerScreen(padding) { selected = "الرئيسية" }
                "مدير التطبيقات" -> AppManagerScreen(padding) { selected = "الرئيسية" }
                "الملفات المخفية" -> HiddenFilesScreen(padding) { selected = "الرئيسية" }
                "الملفات المكررة" -> DuplicateFilesScreen(padding) { selected = "الرئيسية" }
                "استرجاع المحذوفات" -> TrashScreen(padding) { selected = "الرئيسية" }
                "الخصوصية" -> PrivacyScreen(padding) { selected = "الرئيسية" }
                "أدوات ذكية" -> SmartToolsScreen(padding) { selected = "الرئيسية" }
                "الأدوات" -> ToolsScreen(tools, padding) { selected = it }
                "الإعدادات" -> SettingsScreen(padding) { selected = "الرئيسية" }
                "الرئيسية" -> HomeScreen(tools, padding, { selected = it }, { selected = "مراقبة الذاكرة" })
                else -> InfoScreen(selected, "هذا القسم ضمن مراحل التطوير التالية. لن يتم حذف أي ملف قبل عرض النتائج وموافقتك.", padding) { selected = "الرئيسية" }
            }
        }
    }
}

@Composable
private fun Header(title: String, subtitle: String, back: (() -> Unit)? = null) {
    Row(Modifier.fillMaxWidth().padding(top = 20.dp, bottom = 18.dp), verticalAlignment = Alignment.CenterVertically) {
        if (back != null) {
            IconButton(onClick = back) { Icon(Icons.Rounded.ArrowBack, null, tint = Color.White) }
            Spacer(Modifier.width(4.dp))
        }
        Column {
            Text(subtitle, color = Muted, fontSize = 13.sp)
            Text(title, color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun HomeScreen(tools: List<ToolItem>, padding: PaddingValues, onTool: (String) -> Unit, onScan: () -> Unit) {
    Column(Modifier.fillMaxSize().background(Night).padding(padding).padding(horizontal = 20.dp)) {
        Header("CleanFlow", "مرحباً بك في")
        Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(26.dp), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(20.dp)) {
                Text("لوحة حالة الجهاز", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Spacer(Modifier.height(8.dp))
                Text("خلّينا نراجع جهازك", color = Color.White, fontSize = 17.sp)
                Text("اعرض بيانات الذاكرة والبطارية الحقيقية.", color = Muted, fontSize = 12.sp)
                Spacer(Modifier.height(12.dp))
                Button(onClick = onScan, colors = ButtonDefaults.buttonColors(containerColor = Purple)) { Text("فحص الذاكرة") }
            }
        }
        Spacer(Modifier.height(20.dp))
        Text("أدوات CleanFlow", color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(12.dp))
        LazyVerticalGrid(GridCells.Fixed(2), verticalArrangement = Arrangement.spacedBy(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(bottom = 18.dp)) {
            items(tools) { item -> ToolCard(item) { onTool(item.title) } }
        }
    }
}

@Composable
private fun ToolsScreen(tools: List<ToolItem>, padding: PaddingValues, onTool: (String) -> Unit) {
    Column(Modifier.fillMaxSize().background(Night).padding(padding).padding(horizontal = 20.dp)) {
        Header("كل الأدوات", "اختر القسم الذي تريد فتحه")
        LazyVerticalGrid(GridCells.Fixed(2), verticalArrangement = Arrangement.spacedBy(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            items(tools) { item -> ToolCard(item) { onTool(item.title) } }
        }
    }
}

@Composable
private fun ToolCard(item: ToolItem, onClick: () -> Unit) {
    Card(Modifier.fillMaxWidth().height(126.dp).clickable(onClick = onClick), shape = RoundedCornerShape(22.dp), colors = CardDefaults.cardColors(containerColor = Panel)) {
        Column(Modifier.fillMaxSize().padding(15.dp), verticalArrangement = Arrangement.SpaceBetween) {
            Box(Modifier.size(38.dp).clip(RoundedCornerShape(13.dp)).background(item.tint.copy(alpha = .15f)), contentAlignment = Alignment.Center) {
                Icon(item.icon, null, tint = item.tint, modifier = Modifier.size(21.dp))
            }
            Column {
                Text(item.title, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                Text(item.subtitle, color = Muted, fontSize = 10.sp)
            }
        }
    }
}

private fun readRam(context: Context): RamStats {
    val manager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
    val info = ActivityManager.MemoryInfo()
    manager.getMemoryInfo(info)
    return RamStats(info.totalMem, info.availMem, info.lowMemory)
}

private fun readBattery(context: Context): BatteryStats {
    val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
    val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
    val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
    val percent = if (level >= 0 && scale > 0) level * 100 / scale else -1
    val status = when (intent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1)) {
        BatteryManager.BATTERY_STATUS_CHARGING -> "قيد الشحن"
        BatteryManager.BATTERY_STATUS_FULL -> "مكتملة"
        BatteryManager.BATTERY_STATUS_DISCHARGING -> "تعمل على البطارية"
        BatteryManager.BATTERY_STATUS_NOT_CHARGING -> "غير متصلة بالشاحن"
        else -> "غير معروف"
    }
    val health = when (intent?.getIntExtra(BatteryManager.EXTRA_HEALTH, -1)) {
        BatteryManager.BATTERY_HEALTH_GOOD -> "جيدة"
        BatteryManager.BATTERY_HEALTH_OVERHEAT -> "حرارة مرتفعة"
        BatteryManager.BATTERY_HEALTH_DEAD -> "ضعيفة"
        BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE -> "جهد مرتفع"
        BatteryManager.BATTERY_HEALTH_COLD -> "باردة"
        else -> "غير متاح"
    }
    val temp = intent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, -1) ?: -1
    val voltage = intent?.getIntExtra(BatteryManager.EXTRA_VOLTAGE, -1) ?: -1
    val plugged = when (intent?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0)) {
        BatteryManager.BATTERY_PLUGGED_USB -> "USB"
        BatteryManager.BATTERY_PLUGGED_AC -> "شاحن كهرباء"
        BatteryManager.BATTERY_PLUGGED_WIRELESS -> "لاسلكي"
        else -> "غير متصل"
    }
    val temperature = if (temp >= 0) String.format(Locale.US, "%.1f °C", temp / 10f) else "غير متاح"
    return BatteryStats(percent, status, health, temperature, if (voltage >= 0) voltage.toString() + " mV" else "غير متاح", plugged)
}

private fun formatBytes(bytes: Long): String = String.format(Locale.US, "%.2f GB", bytes / (1024.0 * 1024.0 * 1024.0))

@Composable
private fun RamScreen(stats: RamStats, refresh: () -> Unit, padding: PaddingValues, back: () -> Unit) {
    val used = (stats.total - stats.available).coerceAtLeast(0)
    val percent = if (stats.total > 0) (used * 100 / stats.total).toInt() else 0
    Column(Modifier.fillMaxSize().background(Night).padding(padding).padding(horizontal = 20.dp)) {
        Header("مراقبة الذاكرة", "قراءة مباشرة من Android", back)
        Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(26.dp), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(22.dp)) {
                Text("استخدام الذاكرة التقريبي", color = Muted, fontSize = 13.sp)
                Text(percent.toString() + "%", color = Color.White, fontSize = 42.sp, fontWeight = FontWeight.Bold)
                LinearProgressIndicator(progress = { (percent / 100f).coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth().height(10.dp).clip(CircleShape), color = Purple)
                Spacer(Modifier.height(18.dp))
                StatRow("إجمالي RAM", formatBytes(stats.total))
                StatRow("المتاح حالياً", formatBytes(stats.available))
                StatRow("المستخدم تقريبياً", formatBytes(used))
                StatRow("حالة ضغط الذاكرة", if (stats.low) "ضغط مرتفع" else "طبيعية")
            }
        }
        Spacer(Modifier.height(14.dp))
        Text("الأرقام تصف ذاكرة الجهاز ككل، ولا تعني أن التطبيق يستطيع تحريرها بضغطة زر.", color = Muted, fontSize = 12.sp)
        Spacer(Modifier.height(16.dp))
        Button(onClick = refresh, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Purple)) { Icon(Icons.Rounded.Refresh, null); Spacer(Modifier.width(8.dp)); Text("تحديث القراءة") }
    }
}

@Composable
private fun BatteryScreen(stats: BatteryStats, refresh: () -> Unit, padding: PaddingValues, back: () -> Unit) {
    Column(Modifier.fillMaxSize().background(Night).padding(padding).padding(horizontal = 20.dp)) {
        Header("البطارية", "بيانات يوفّرها نظام Android", back)
        Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(26.dp), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(22.dp)) {
                Text("مستوى الشحن", color = Muted, fontSize = 13.sp)
                Text(if (stats.level >= 0) stats.level.toString() + "%" else "غير متاح", color = Color.White, fontSize = 44.sp, fontWeight = FontWeight.Bold)
                LinearProgressIndicator(progress = { stats.level.coerceIn(0, 100) / 100f }, modifier = Modifier.fillMaxWidth().height(10.dp).clip(CircleShape), color = Cyan)
                Spacer(Modifier.height(18.dp))
                StatRow("الحالة", stats.status)
                StatRow("صحة البطارية المعلنة", stats.health)
                StatRow("درجة الحرارة", stats.temperature)
                StatRow("الجهد", stats.voltage)
                StatRow("مصدر الطاقة", stats.plugged)
            }
        }
        Spacer(Modifier.height(14.dp))
        Text("قد تختلف البيانات حسب الشركة المصنّعة. هذه القراءة لا تقدّر العمر المتبقي للبطارية.", color = Muted, fontSize = 12.sp)
        Spacer(Modifier.height(16.dp))
        Button(onClick = refresh, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Purple)) { Icon(Icons.Rounded.Refresh, null); Spacer(Modifier.width(8.dp)); Text("تحديث القراءة") }
    }
}

@Composable
private fun StatRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 7.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = Muted, fontSize = 13.sp)
        Text(value, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun InfoScreen(title: String, message: String, padding: PaddingValues, back: () -> Unit) {
    Column(Modifier.fillMaxSize().background(Night).padding(padding).padding(horizontal = 20.dp)) {
        Header(title, "CleanFlow", back)
        Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(24.dp), modifier = Modifier.fillMaxWidth()) {
            Text(message, Modifier.padding(24.dp), color = Color.White, fontSize = 14.sp, lineHeight = 22.sp)
        }
        Spacer(Modifier.height(18.dp))
        OutlinedButton(onClick = back, modifier = Modifier.fillMaxWidth()) { Text("العودة للرئيسية", color = Color.White) }
    }
}
