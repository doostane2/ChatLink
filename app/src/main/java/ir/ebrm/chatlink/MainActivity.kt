package ir.ebrm.chatlink

import android.os.Bundle
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

private data class Messenger(val name: String, val prefix: String, val color: Long, val packages: List<String>)
private val messengers = listOf(
    Messenger("واتس‌اپ", "https://wa.me/98", 0xFF128C55, listOf("com.whatsapp", "com.whatsapp.w4b")),
    Messenger("تلگرام", "https://t.me/+98", 0xFF187DAF, listOf("org.telegram.messenger", "org.telegram.messenger.web")),
    Messenger("بله", "https://ble.ir/+98", 0xFF008578, listOf("ir.nasim"))
)
private fun normalize(input: String): String? {
    val digits = input.map { c -> when(c) {
        in '۰'..'۹' -> '0' + (c - '۰')
        in '٠'..'٩' -> '0' + (c - '٠')
        else -> c
    }}.joinToString("").replace(Regex("[\\s()+-]"), "")
    val number = when {
        digits.startsWith("0098") -> digits.drop(4)
        digits.startsWith("98") -> digits.drop(2)
        digits.startsWith("0") -> digits.drop(1)
        else -> digits
    }
    return number.takeIf { it.matches(Regex("9[0-9]{9}")) }
}
class MainActivity : ComponentActivity() {
    private fun installed(pkg: String): Boolean = try {
        packageManager.getPackageInfo(pkg, 0); true
    } catch (_: Exception) { false }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val shared = if (intent.action == Intent.ACTION_SEND) intent.getStringExtra(Intent.EXTRA_TEXT).orEmpty() else ""
        setContent {
            val systemDark = isSystemInDarkTheme()
            var dark by rememberSaveable { mutableStateOf(systemDark) }
            var phone by rememberSaveable { mutableStateOf("") }
            var message by rememberSaveable { mutableStateOf(shared) }
            val number = normalize(phone)
            MaterialTheme(colorScheme = if (dark) darkColorScheme(primary = Color(0xFFFFB4AB)) else lightColorScheme(primary = Color(0xFFA50000))) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Scaffold { padding ->
                        Column(Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Text("ChatLink", style = MaterialTheme.typography.headlineMedium)
                                Spacer(Modifier.weight(1f))
                                TextButton(onClick = { dark = !dark }) { Text(if (dark) "☀" else "☾") }
                            }
                            Text("ارتباط مستقیم با مشتری", style = MaterialTheme.typography.titleLarge)
                            Text("بدون نیاز به ذخیره شماره موبایل")
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                OutlinedTextField(phone, { phone = it }, Modifier.fillMaxWidth(), label = { Text("شماره موبایل") }, placeholder = { Text("09123456789") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), trailingIcon = { TextButton(onClick = { phone = "" }) { Text("×") } }, isError = phone.isNotBlank() && number == null)
                            }
                            if (phone.isNotBlank() && number == null) Text("شماره موبایل معتبر وارد کنید.", color = MaterialTheme.colorScheme.error)
                            if (message.isNotEmpty()) {
                                OutlinedTextField(message, { message = it }, Modifier.fillMaxWidth(), label = { Text("متن آماده ارسال") })
                                Text("متن برای واتس‌اپ در لینک قرار می‌گیرد؛ برای تلگرام و بله می‌توانید آن را کپی کنید.")
                                TextButton(onClick = {
                                    val clipboard = getSystemService(android.content.ClipboardManager::class.java)
                                    clipboard.setPrimaryClip(android.content.ClipData.newPlainText("ChatLink", message))
                                }) { Text("کپی متن") }
                            }
                            messengers.forEach { app ->
                                Button(onClick = {
                                    val base = app.prefix + number
                                    val url = if (app.name == "واتس‌اپ" && message.isNotBlank()) base + "?text=" + Uri.encode(message) else base
                                    val uri = Uri.parse(url)
                                    try {
                                        val preferred = app.packages.firstOrNull { installed(it) }
                                        val target = Intent(Intent.ACTION_VIEW, uri)
                                        if (preferred != null) target.setPackage(preferred)
                                        try { startActivity(target) } catch (_: android.content.ActivityNotFoundException) { startActivity(Intent(Intent.ACTION_VIEW, uri)) }
                                    } catch (_: Exception) {
                                        Toast.makeText(this@MainActivity, "باز کردن لینک ممکن نیست", Toast.LENGTH_SHORT).show()
                                    }
                                }, enabled = number != null, modifier = Modifier.fillMaxWidth().height(56.dp), colors = ButtonDefaults.buttonColors(containerColor = Color(app.color), contentColor = Color.White)) {
                                    Text("ارسال پیام در " + app.name)
                                }
                                Text(if (app.packages.any { installed(it) }) "برنامه نصب است" else "نصب برنامه شناسایی نشد؛ لینک از مسیر سیستم باز می‌شود", style = MaterialTheme.typography.bodySmall)
                            }
                            HorizontalDivider()
                            Text("فروشگاه فرش و موکت ابراهیمی", modifier = Modifier.align(Alignment.CenterHorizontally))
                            Text("2.0-alpha01", modifier = Modifier.align(Alignment.CenterHorizontally))
                        }
                    }
                }
            }
        }
    }
}
