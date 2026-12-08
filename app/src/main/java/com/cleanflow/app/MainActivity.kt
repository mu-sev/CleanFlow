package com.cleanflow.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Night = Color(0xFF090D1D)
private val Panel = Color(0xFF151C34)
private val Purple = Color(0xFF9B7BFF)
private val Cyan = Color(0xFF59D7E8)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { CleanFlowApp() }
    }
}

private data class ToolItem(val title: String, val subtitle: String, val icon: ImageVector, val tint: Color)

@Composable
private fun CleanFlowApp() {
    var selected by remember { mutableStateOf("الرئيسية") }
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
            NavigationBar(containerColor = Panel, contentColor = Color.White) {
                listOf("الرئيسية" to Icons.Rounded.Home, "الأدوات" to Icons.Rounded.GridView, "ملفاتي" to Icons.Rounded.Folder, "الإعدادات" to Icons.Rounded.Settings).forEach { (label, icon) ->
                    NavigationBarItem(selected = selected == label, onClick = { selected = label }, icon = { Icon(icon, null) }, label = { Text(label, fontSize = 10.sp) })
                }
            }
        }) { padding ->
            Column(Modifier.fillMaxSize().background(Night).padding(padding).padding(horizontal = 20.dp)) {
                Row(Modifier.fillMaxWidth().padding(top = 20.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        Text("مرحباً بك في", color = Color(0xFF9CA8C7), fontSize = 13.sp)
                        Text("CleanFlow", color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Bold)
                    }
                    Box(Modifier.size(44.dp).clip(CircleShape).background(Panel), contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.NotificationsNone, null, tint = Color.White)
                    }
                }
                Spacer(Modifier.height(20.dp))
                Card(shape = RoundedCornerShape(28.dp), colors = CardDefaults.cardColors(containerColor = Panel), modifier = Modifier.fillMaxWidth()) {
                    Box(Modifier.background(Brush.linearGradient(listOf(Color(0xFF30245C), Color(0xFF172A49)))).padding(20.dp)) {
                        Column {
                            Text("لوحة حالة الجهاز", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 17.sp)
                            Spacer(Modifier.height(14.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(Modifier.size(88.dp).clip(CircleShape).background(Color(0x339B7BFF)), contentAlignment = Alignment.Center) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Icon(Icons.Rounded.AutoAwesome, null, tint = Purple, modifier = Modifier.size(25.dp))
                                        Text("جاهز", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                                Spacer(Modifier.width(18.dp))
                                Column(Modifier.weight(1f)) {
                                    Text("خلّينا نراجع جهازك", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                                    Text("ابدأ فحصاً يعرض فرص توفير المساحة المتاحة للمراجعة.", color = Color(0xFFD0D5E8), fontSize = 12.sp, lineHeight = 18.sp)
                                    Spacer(Modifier.height(10.dp))
                                    Button(onClick = { selected = "الفحص الذكي" }, colors = ButtonDefaults.buttonColors(containerColor = Purple), shape = RoundedCornerShape(14.dp), contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp)) {
                                        Text("ابدأ الفحص", color = Color.White, fontSize = 12.sp)
                                    }
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(22.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("أدوات CleanFlow", color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                    Text("عرض الكل", color = Purple, fontSize = 12.sp)
                }
                Spacer(Modifier.height(12.dp))
                LazyVerticalGrid(columns = GridCells.Fixed(2), verticalArrangement = Arrangement.spacedBy(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(bottom = 18.dp)) {
                    items(tools) { item -> ToolCard(item) { selected = item.title } }
                }
            }
        }
    }
}

@Composable
private fun ToolCard(item: ToolItem, onClick: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth().height(126.dp).clickable(onClick = onClick), shape = RoundedCornerShape(22.dp), colors = CardDefaults.cardColors(containerColor = Panel)) {
        Column(Modifier.fillMaxSize().padding(15.dp), verticalArrangement = Arrangement.SpaceBetween) {
            Box(Modifier.size(38.dp).clip(RoundedCornerShape(13.dp)).background(item.tint.copy(alpha = 0.15f)), contentAlignment = Alignment.Center) {
                Icon(item.icon, null, tint = item.tint, modifier = Modifier.size(21.dp))
            }
            Column {
                Text(item.title, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                Text(item.subtitle, color = Color(0xFF9CA8C7), fontSize = 10.sp)
            }
        }
    }
}
