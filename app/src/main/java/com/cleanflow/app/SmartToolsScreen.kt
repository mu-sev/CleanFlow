package com.cleanflow.app

import android.content.ActivityNotFoundException
import android.content.Intent
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val SmartNight = Color(0xFF090D1D)
private val SmartPanel = Color(0xFF151C34)
private val SmartPurple = Color(0xFF9B7BFF)
private val SmartCyan = Color(0xFF59D7E8)
private val SmartMuted = Color(0xFF9CA8C7)

private data class SmartAction(
    val title: String,
    val description: String,
    val icon: ImageVector,
    val intent: () -> Intent
)

@Composable
fun SmartToolsScreen(padding: PaddingValues, back: () -> Unit) {
    val context = LocalContext.current
    val actions = listOf(
        SmartAction("إعدادات التخزين", "راجع مساحة الجهاز وإدارة التخزين", Icons.Rounded.Storage) {
            Intent(Settings.ACTION_INTERNAL_STORAGE_SETTINGS)
        },
        SmartAction("توفير البطارية", "افتح إعدادات توفير الطاقة", Icons.Rounded.BatterySaver) {
            Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS)
        },
        SmartAction("إعدادات الشاشة", "تحكم في السطوع وحجم العرض", Icons.Rounded.DisplaySettings) {
            Intent(Settings.ACTION_DISPLAY_SETTINGS)
        },
        SmartAction("إعدادات Wi-Fi", "إدارة الشبكات والاتصال اللاسلكي", Icons.Rounded.Wifi) {
            Intent(Settings.ACTION_WIFI_SETTINGS)
        },
        SmartAction("التاريخ والوقت", "إعداد الوقت والمنطقة الزمنية", Icons.Rounded.Schedule) {
            Intent(Settings.ACTION_DATE_SETTINGS)
        }
    )

    Column(
        Modifier.fillMaxSize().background(SmartNight)
            .padding(padding).padding(horizontal = 20.dp)
    ) {
        Row(
            Modifier.fillMaxWidth().padding(top = 20.dp, bottom = 18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = back) {
                Icon(Icons.Rounded.ArrowBack, contentDescription = "رجوع", tint = Color.White)
            }
            Column {
                Text("اختصارات سريعة", color = SmartMuted, fontSize = 13.sp)
                Text("أدوات ذكية", color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Bold)
            }
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = SmartPanel),
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(18.dp)) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = SmartCyan, modifier = Modifier.size(30.dp))
                Spacer(Modifier.height(10.dp))
                Text("تحكم أسرع في جهازك", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                Spacer(Modifier.height(5.dp))
                Text(
                    "اختصارات مباشرة لإعدادات Android. كل تغيير يتم داخل إعدادات النظام وباختيارك.",
                    color = SmartMuted, fontSize = 12.sp, lineHeight = 18.sp
                )
            }
        }

        Spacer(Modifier.height(16.dp))
        actions.forEach { action ->
            Card(
                modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp)
                    .clickable {
                        try {
                            context.startActivity(action.intent())
                        } catch (_: ActivityNotFoundException) {
                            Toast.makeText(context, "الإعداد ده غير متاح على الجهاز.", Toast.LENGTH_SHORT).show()
                        }
                    },
                colors = CardDefaults.cardColors(containerColor = SmartPanel),
                shape = RoundedCornerShape(18.dp)
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(action.icon, contentDescription = null, tint = SmartPurple, modifier = Modifier.size(26.dp))
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(action.title, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                        Spacer(Modifier.height(4.dp))
                        Text(action.description, color = SmartMuted, fontSize = 11.sp)
                    }
                    Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = SmartMuted)
                }
            }
        }

        Spacer(Modifier.height(4.dp))
        OutlinedButton(
            onClick = {
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, "جرّب CleanFlow: https://github.com/mu-sev/CleanFlow")
                }
                try {
                    context.startActivity(Intent.createChooser(shareIntent, "مشاركة CleanFlow"))
                } catch (_: ActivityNotFoundException) {
                    Toast.makeText(context, "مفيش تطبيق متاح للمشاركة حاليًا.", Toast.LENGTH_SHORT).show()
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Rounded.Share, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("مشاركة CleanFlow", color = Color.White)
        }
    }
}
