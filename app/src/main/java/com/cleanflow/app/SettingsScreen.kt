package com.cleanflow.app

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Policy
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val SettingsNight = Color(0xFF090D1D)
private val SettingsPanel = Color(0xFF151C34)
private val SettingsPurple = Color(0xFF9B7BFF)
private val SettingsMuted = Color(0xFF9CA8C7)

@Composable
fun SettingsScreen(padding: PaddingValues, onBack: () -> Unit) {
    val context = LocalContext.current
    val version = rememberAppVersion(context)

    Column(
        Modifier.fillMaxSize().background(SettingsNight).padding(padding).padding(horizontal = 20.dp)
    ) {
        Row(Modifier.fillMaxWidth().padding(top = 18.dp, bottom = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.Rounded.ArrowBack, null, tint = Color.White) }
            Column {
                Text("تحكم ومعلومات التطبيق", color = SettingsMuted, fontSize = 12.sp)
                Text("الإعدادات", color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Bold)
            }
        }

        Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(22.dp), colors = CardDefaults.cardColors(containerColor = SettingsPanel)) {
            Column(Modifier.padding(18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Smartphone, null, tint = SettingsPurple, modifier = Modifier.size(30.dp))
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text("CleanFlow", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        Text("الإصدار $version", color = SettingsMuted, fontSize = 12.sp)
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text("أدوات واضحة وآمنة لإدارة الملفات ومراجعة حالة الجهاز. لا ينفذ التطبيق حذفاً تلقائياً لملفاتك.", color = SettingsMuted, fontSize = 12.sp, lineHeight = 19.sp)
            }
        }

        Spacer(Modifier.height(14.dp))
        Text("إعدادات الجهاز", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        SettingsAction(Icons.Rounded.Info, "معلومات تطبيق CleanFlow", "الأذونات ومساحة التخزين والإشعارات") {
            launchSettingsIntent(context, Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS).setData(Uri.parse("package:${context.packageName}")))
        }
        SettingsAction(Icons.Rounded.Security, "لوحة الخصوصية", "مراجعة إعدادات الخصوصية المتاحة على جهازك") {
            launchSettingsIntent(context, Intent(android.provider.Settings.ACTION_PRIVACY_SETTINGS))
        }
        SettingsAction(Icons.Rounded.Share, "مشاركة CleanFlow", "شارك التطبيق باستخدام تطبيقات جهازك") {
            val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, "جرّب CleanFlow لإدارة الملفات ومراجعة حالة الجهاز.")
            try {
                context.startActivity(Intent.createChooser(send, "مشاركة CleanFlow"))
            } catch (_: ActivityNotFoundException) { }
        }

        Spacer(Modifier.height(14.dp))
        Text("الخصوصية والبيانات", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = SettingsPanel)) {
            Column(Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Policy, null, tint = SettingsPurple)
                    Spacer(Modifier.width(9.dp))
                    Text("كيف يتعامل CleanFlow مع ملفاتك؟", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                }
                Spacer(Modifier.height(8.dp))
                Text("يستخدم التطبيق صلاحيات اختيار الملفات والمجلدات التي تمنحها له. النسخ التي تضيفها إلى سلة CleanFlow تُحفظ داخل مساحة التطبيق الخاصة، ولا تُرفع إلى خادم بواسطة هذه الميزة. حذف بيانات التطبيق من إعدادات Android قد يؤدي إلى حذف هذه النسخ.", color = SettingsMuted, fontSize = 12.sp, lineHeight = 19.sp)
            }
        }
        Spacer(Modifier.height(16.dp))
        Text("المظهر الحالي: Royal Midnight", color = SettingsMuted, fontSize = 11.sp)
    }
}

@Composable
private fun SettingsAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Card(
        Modifier.fillMaxWidth().padding(bottom = 8.dp).clickable(onClick = onClick),
        shape = RoundedCornerShape(17.dp),
        colors = CardDefaults.cardColors(containerColor = SettingsPanel)
    ) {
        Row(Modifier.fillMaxWidth().padding(15.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = SettingsPurple, modifier = Modifier.size(24.dp))
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(title, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Text(subtitle, color = SettingsMuted, fontSize = 11.sp)
            }
        }
    }
}

@Composable
private fun rememberAppVersion(context: Context): String {
    return androidx.compose.runtime.remember(context) {
        try {
            @Suppress("DEPRECATION")
            context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "غير معروف"
        } catch (_: Exception) { "غير معروف" }
    }
}

private fun launchSettingsIntent(context: Context, intent: Intent) {
    try {
        context.startActivity(intent)
    } catch (_: ActivityNotFoundException) { }
}
