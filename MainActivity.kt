package com.hussein.vpn7

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

private val Blue = Color(0xFF1769E0)
private val DeepBlue = Color(0xFF0B3475)
private val Pale = Color(0xFFF2F7FF)
private val Ink = Color(0xFF14243A)
private val Muted = Color(0xFF65758B)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MaterialTheme(colorScheme = lightColorScheme(primary = Blue, secondary = DeepBlue, background = Pale, surface = Color.White)) { L1App(this) } }
    }
}

private data class Server(val id: String, val name: String, val country: String, val protocol: String, val uri: String)

private fun loadServers(context: Context): List<Server> = runCatching {
    val raw = context.getSharedPreferences("l1_tunnel", Context.MODE_PRIVATE).getString("servers", "[]") ?: "[]"
    val a = JSONArray(raw)
    (0 until a.length()).map { i -> a.getJSONObject(i).let { Server(it.getString("id"), it.getString("name"), it.optString("country"), it.optString("protocol"), it.getString("uri")) } }
}.getOrDefault(emptyList())

private fun saveServers(context: Context, servers: List<Server>) {
    val a = JSONArray()
    servers.forEach { s -> a.put(JSONObject().put("id", s.id).put("name", s.name).put("country", s.country).put("protocol", s.protocol).put("uri", s.uri)) }
    context.getSharedPreferences("l1_tunnel", Context.MODE_PRIVATE).edit().putString("servers", a.toString()).apply()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun L1App(context: Context) {
    var servers by remember { mutableStateOf(loadServers(context)) }
    var selected by remember { mutableStateOf(servers.firstOrNull()?.id) }
    var showAdd by remember { mutableStateOf(false) }
    var showPanel by remember { mutableStateOf(false) }
    var panelUrl by remember { mutableStateOf(context.getSharedPreferences("l1_tunnel", 0).getString("panel_url", "") ?: "") }
    var status by remember { mutableStateOf("أضف سيرفرًا أو حدّث القائمة من لوحة التحكم") }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val current = servers.firstOrNull { it.id == selected }

    fun persist(next: List<Server>) { servers = next; saveServers(context, next); if (selected == null || next.none { it.id == selected }) selected = next.firstOrNull()?.id }

    Scaffold(containerColor = Pale, topBar = {
        TopAppBar(title = { Column { Text("L1 TUNNEL VPN", fontWeight = FontWeight.Black, color = DeepBlue); Text("اتصالك… بثقة", fontSize = 11.sp, color = Muted) } }, actions = {
            IconButton(onClick = { showPanel = true }) { Icon(Icons.Default.Settings, contentDescription = "الإعدادات", tint = DeepBlue) }
        }, colors = TopAppBarDefaults.topAppBarColors(containerColor = Pale))
    }, floatingActionButton = {
        ExtendedFloatingActionButton(onClick = { showAdd = true }, containerColor = Blue, contentColor = Color.White, icon = { Icon(Icons.Default.Add, null) }, text = { Text("إضافة سيرفر") })
    }) { pad ->
        LazyColumn(Modifier.fillMaxSize().padding(pad).padding(horizontal = 18.dp), verticalArrangement = Arrangement.spacedBy(14.dp), contentPadding = PaddingValues(bottom = 100.dp)) {
            item {
                Card(shape = RoundedCornerShape(28.dp), colors = CardDefaults.cardColors(containerColor = Color.White), elevation = CardDefaults.cardElevation(2.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.fillMaxWidth().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(Modifier.size(112.dp).background(Brush.linearGradient(listOf(Blue, DeepBlue)), CircleShape), contentAlignment = Alignment.Center) {
                            Text("L1", color = Color.White, fontSize = 38.sp, fontWeight = FontWeight.Black)
                        }
                        Spacer(Modifier.height(14.dp))
                        Text("${current?.name ?: "لا يوجد سيرفر محدد"}", color = Ink, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                        Text(current?.let { "${it.country}  •  ${it.protocol}" } ?: "اختر سيرفرًا للمتابعة", color = Muted, fontSize = 13.sp)
                        Spacer(Modifier.height(14.dp))
                        Button(onClick = { status = "محرك Xray لم يُربط بعد؛ لن نعرض اتصالًا وهميًا. مرحلة ربط المحرك قيد التنفيذ." }, enabled = current != null, modifier = Modifier.fillMaxWidth().height(52.dp), shape = RoundedCornerShape(16.dp)) { Text("اتصال", fontSize = 17.sp, fontWeight = FontWeight.Bold) }
                        Text("واجهة الاتصال جاهزة — تشغيل النفق يحتاج دمج مكتبة Xray الأصلية", color = Muted, fontSize = 11.sp)
                    }
                }
            }
            item {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Column { Text("السيرفرات", color = Ink, fontWeight = FontWeight.Bold, fontSize = 19.sp); Text("${servers.size} سيرفر محفوظ", color = Muted, fontSize = 12.sp) }
                    OutlinedButton(onClick = {
                        if (panelUrl.isBlank()) { showPanel = true } else {
                            busy = true; status = "جارٍ تحديث السيرفرات…"
                            scope.launch {
                                val result = withContext(Dispatchers.IO) { fetchServerList(panelUrl) }
                                busy = false
                                result.onSuccess { incoming -> persist((servers.filter { old -> incoming.none { it.id == old.id } } + incoming)); status = "تم استيراد ${incoming.size} سيرفر من اللوحة" }
                                    .onFailure { status = "فشل التحديث: ${it.message ?: "تحقق من رابط اللوحة"}" }
                            }
                        }
                    }, enabled = !busy, shape = RoundedCornerShape(12.dp)) { Icon(Icons.Default.CloudDownload, null); Spacer(Modifier.width(6.dp)); Text(if (busy) "تحديث…" else "تحديث") }
                }
            }
            if (servers.isEmpty()) item { EmptyServers { showAdd = true } }
            items(servers, key = { it.id }) { server ->
                ServerRow(server, server.id == selected, onSelect = { selected = server.id }, onDelete = { persist(servers.filterNot { it.id == server.id }) })
            }
            item {
                Card(colors = CardDefaults.cardColors(containerColor = Color(0xFFE5F0FF)), shape = RoundedCornerShape(16.dp)) {
                    Text(status, Modifier.padding(14.dp), color = DeepBlue, fontSize = 13.sp)
                }
            }
            item { Text("L1 TUNNEL VPN  •  Xray Core", Modifier.fillMaxWidth(), color = Muted, fontSize = 11.sp) }
        }
    }

    if (showAdd) AddServerDialog(onDismiss = { showAdd = false }, onSave = { server -> persist(servers + server); selected = server.id; showAdd = false; status = "تم حفظ السيرفر محليًا" })
    if (showPanel) AlertDialog(onDismissRequest = { showPanel = false }, title = { Text("إعداد لوحة التحكم") }, text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("ضع رابط JSON آمنًا (HTTPS). يجب أن تُرجع اللوحة مصفوفة servers.", fontSize = 13.sp, color = Muted)
            OutlinedTextField(value = panelUrl, onValueChange = { panelUrl = it }, label = { Text("رابط API / JSON") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri), modifier = Modifier.fillMaxWidth())
        }
    }, confirmButton = { TextButton(onClick = { context.getSharedPreferences("l1_tunnel", 0).edit().putString("panel_url", panelUrl.trim()).apply(); showPanel = false; status = "تم حفظ رابط اللوحة" }) { Text("حفظ") } }, dismissButton = { TextButton(onClick = { showPanel = false }) { Text("إلغاء") } })
}

@Composable
private fun ServerRow(server: Server, selected: Boolean, onSelect: () -> Unit, onDelete: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth().border(if (selected) 2.dp else 1.dp, if (selected) Blue else Color(0xFFE0E9F5), RoundedCornerShape(18.dp)).clickable { onSelect() }, colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(18.dp)) {
        Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(42.dp).background(if (selected) Color(0xFFDCEBFF) else Pale, CircleShape), contentAlignment = Alignment.Center) { Text("${server.country.take(2).uppercase()}", color = Blue, fontWeight = FontWeight.Bold) }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) { Text(server.name, color = Ink, fontWeight = FontWeight.Bold); Text("${server.country} • ${server.protocol}", color = Muted, fontSize = 12.sp) }
            if (selected) Text("محدد", color = Blue, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            IconButton(onClick = onDelete) { Icon(Icons.Default.Delete, contentDescription = "حذف", tint = Color(0xFFB44D58)) }
        }
    }
}

@Composable
private fun EmptyServers(onAdd: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(26.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text("لا توجد سيرفرات بعد", color = Ink, fontWeight = FontWeight.Bold)
        Text("أضف رابط VLESS أو VMess أو Trojan، أو اربط لوحة التحكم.", color = Muted, fontSize = 12.sp)
        TextButton(onClick = onAdd) { Text("إضافة أول سيرفر") }
    }
}

@Composable
private fun AddServerDialog(onDismiss: () -> Unit, onSave: (Server) -> Unit) {
    var name by remember { mutableStateOf("") }; var country by remember { mutableStateOf("") }; var uri by remember { mutableStateOf("") }; var error by remember { mutableStateOf("") }
    AlertDialog(onDismissRequest = onDismiss, title = { Text("إضافة سيرفر") }, text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(name, { name = it }, label = { Text("اسم السيرفر") }, singleLine = true)
            OutlinedTextField(country, { country = it }, label = { Text("الدولة") }, singleLine = true)
            OutlinedTextField(uri, { uri = it }, label = { Text("رابط VLESS / VMess / Trojan") }, minLines = 2)
            if (error.isNotBlank()) Text(error, color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
        }
    }, confirmButton = { TextButton(onClick = {
        val scheme = uri.substringBefore(":").lowercase()
        if (name.isBlank() || uri.isBlank() || scheme !in listOf("vless", "vmess", "trojan")) error = "أدخل الاسم ورابطًا يبدأ بـ vless:// أو vmess:// أو trojan://"
        else onSave(Server(java.util.UUID.randomUUID().toString(), name.trim(), country.trim().ifBlank { "غير محدد" }, scheme.uppercase(), uri.trim()))
    }) { Text("حفظ") } }, dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } })
}

private suspend fun fetchServerList(endpoint: String): Result<List<Server>> = runCatching {
    require(endpoint.startsWith("https://", true)) { "يُسمح بروابط HTTPS فقط" }
    val json = withContext(Dispatchers.IO) {
        val connection = (URL(endpoint).openConnection() as HttpURLConnection).apply { connectTimeout = 12000; readTimeout = 12000; requestMethod = "GET" }
        try { connection.inputStream.bufferedReader().use { it.readText() } } finally { connection.disconnect() }
    }
    val root = JSONObject(json)
    val array = root.optJSONArray("servers") ?: JSONArray()
    (0 until array.length()).mapNotNull { i ->
        val o = array.optJSONObject(i) ?: return@mapNotNull null
        val uri = o.optString("uri")
        val protocol = uri.substringBefore(":").uppercase()
        if (o.optString("name").isBlank() || protocol !in listOf("VLESS", "VMESS", "TROJAN")) null
        else Server(o.optString("id").ifBlank { java.util.UUID.randomUUID().toString() }, o.getString("name"), o.optString("country", "غير محدد"), protocol, uri)
    }
}
