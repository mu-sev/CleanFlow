package com.cleanflow.app

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val PrivacyNight = Color(0xFF090D1D)
private val PrivacyPanel = Color(0xFF151C34)
private val PrivacyPurple = Color(0xFF9B7BFF)
private val PrivacyMuted = Color(0xFF9CA8C7)

@Composable
fun PrivacyScreen(padding: PaddingValues, back: () -> Unit) {
    val context = LocalContext.current

    fun openSettings(intent: Intent) {
        try {
            context.startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            // Some Android versions or manufacturers do not provide this settings page.
        }
    }

    Column(
        Modifier.fillMaxSize().background(PrivacyNight)
            .padding(padding).padding(horizontal = 20.dp)
    ) {
        Row(Modifier.fillMaxWidth().padding(top = 20.dp, bottom = 18.dp)) {
            IconButton(onClick = back) {
                Icon(Icons.Rounded.ArrowBack, contentDescription = "رجوع", tint = Color.White)
            }
            Column {
                Text("حماية بياناتك", color = PrivacyMuted, fontSize = 13.sp)
                Text("الخصوصية", color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Bold)
            }
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = PrivacyPanel),
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(18.dp)) {
                Icon(Icons.Rounded.Security, contentDescription = null, tint = Color(0xFF8FE0B0), modifier = Modifier.size(30.dp))
                Spacer(Modifier.height(10.dp))
                Text("تحكّم في أذونات جهازك", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                Text(
                    "راجع الأذونات من إعدادات Android الرسمية. تغيير أي إذن يتم بقرارك ومن خلال النظام.",
                    color = PrivacyMuted, fontSize = 12.sp, lineHeight = 19.sp
                )
            }
        }

        Spacer(Modifier.height(16.dp))
        PrivacyAction(
            title = "أذونات التطبيقات",
            description = "افتح صفحة إدارة أذونات التطبيقات في الجهاز",
            icon = Icons.Rounded.AdminPanelSettings
        ) {
            openSettings(Intent(Settings.ACTION_MANAGE_APPLICATIONS_SETTINGS))
        }
        PrivacyAction(
            title = "لوحة معلومات الخصوصية",
            description = "اعرض نشاط الأذونات الحديثة إذا كان جهازك يدعمها",
            icon = Icons.Rounded.PrivacyTip
        ) {
            openSettings(Intent(Settings.ACTION_PRIVACY_SETTINGS))
        }
        PrivacyAction(
            title = "أذونات CleanFlow",
            description = "راجع الأذونات الممنوحة لهذا التطبيق",
            icon = Icons.Rounded.AppSettingsAlt
        ) {
            openSettings(
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                    data = Uri.fromParts("package", context.packageName, null)
                }
            )
        }

        Spacer(Modifier.height(14.dp))
        Text(
            "ملاحظة: أسماء القوائم وتوفرها قد يختلفان حسب إصدار Android والشركة المصنّعة. CleanFlow لا يقرأ رسائلك أو صورك ولا يغيّر أذونات التطبيقات نيابةً عنك.",
            color = PrivacyMuted, fontSize = 11.sp, lineHeight = 18.sp
        )
    }
}

@Composable
private fun PrivacyAction(
    title: String,
    description: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp).clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = PrivacyPanel),
        shape = RoundedCornerShape(18.dp)
    ) {
        Row(Modifier.fillMaxWidth().padding(16.dp)) {
            Icon(icon, contentDescription = null, tint = PrivacyPurple, modifier = Modifier.size(26.dp))
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(title, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                Spacer(Modifier.height(4.dp))
                Text(description, color = PrivacyMuted, fontSize = 11.sp, lineHeight = 16.sp)
            }
            Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = PrivacyMuted)
        }
    }
}
