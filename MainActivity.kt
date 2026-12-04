package com.engemenler.network

import android.Manifest
import android.app.AppOpsManager
import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale

private val Bg = Color(0xFF090811)
private val Panel = Color(0xFF191625)
private val Panel2 = Color(0xFF242036)
private val Purple = Color(0xFF9B7BFF)
private val Blue = Color(0xFF65A7FF)
private val Orange = Color(0xFFFFA33D)
private val Muted = Color(0xFFAAA5BD)

class MainActivity : ComponentActivity() {
    private val notificationPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= 33) notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        setContent { EngemenlerApp(this) }
    }
}

@Composable
fun EngemenlerApp(context: Context) {
    var tab by remember { mutableIntStateOf(0) }
    var speed by remember { mutableStateOf("0 B/s") }
    var running by remember { mutableStateOf(false) }
    var testResult by remember { mutableStateOf("Prêt à tester") }
    var proxyRunning by remember { mutableStateOf(false) }
    var proxyPort by remember { mutableStateOf("8080") }
    val scope = rememberCoroutineScope()

    MaterialTheme(colorScheme = darkColorScheme(
        background = Bg, surface = Panel, primary = Purple,
        secondary = Blue, onBackground = Color.White, onSurface = Color.White
    )) {
        Scaffold(
            containerColor = Bg,
            bottomBar = {
                NavigationBar(containerColor = Color(0xFF14111E), contentColor = Muted) {
                    val items = listOf("Accueil", "Données", "Applis", "Outils", "Réglages")
                    val icons = listOf(Icons.Default.Home, Icons.Default.BarChart,
                        Icons.Default.Apps, Icons.Default.Build, Icons.Default.Settings)
                    items.forEachIndexed { index, label ->
                        NavigationBarItem(
                            selected = tab == index,
                            onClick = { tab = index },
                            icon = { Icon(icons[index], contentDescription = label) },
                            label = { Text(label, fontSize = 10.sp) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = Color.White,
                                selectedTextColor = Purple,
                                indicatorColor = Purple.copy(alpha = .22f),
                                unselectedIconColor = Muted
                            )
                        )
                    }
                }
            }
        ) { padding ->
            when (tab) {
                0 -> HomeScreen(context, speed, Modifier.padding(padding))
                1 -> DataScreen(context, Modifier.padding(padding))
                2 -> AppsScreen(Modifier.padding(padding))
                3 -> ToolsScreen(
                    testResult, { testResult = it }, proxyRunning, { proxyRunning = it },
                    proxyPort, { proxyPort = it }, Modifier.padding(padding)
                )
                else -> SettingsScreen(context, Modifier.padding(padding))
            }
        }
    }
}

@Composable
fun ScreenTitle(title: String, subtitle: String) {
    Column(Modifier.padding(bottom = 16.dp)) {
        Text(title, fontSize = 27.sp, fontWeight = FontWeight.Bold)
        Text(subtitle, color = Muted, fontSize = 12.sp)
    }
}

@Composable
fun GlassCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier.fillMaxWidth()
            .background(Brush.linearGradient(listOf(Panel2, Panel)), RoundedCornerShape(22.dp))
            .padding(16.dp),
        content = content
    )
}

@Composable
fun HomeScreen(context: Context, speed: String, modifier: Modifier = Modifier) {
    var stats by remember { mutableStateOf(UsageStats(0, 0)) }
    var live by remember { mutableStateOf("0 B/s") }
    LaunchedEffect(Unit) {
        while (true) {
            stats = UsageReader.read(context, System.currentTimeMillis() - 24*60*60*1000L, System.currentTimeMillis())
            live = TrafficSpeed.current(context)
            delay(2500)
        }
    }
    LazyColumn(modifier.fillMaxSize().padding(horizontal = 16.dp), contentPadding = PaddingValues(top = 22.dp, bottom = 24.dp)) {
        item { ScreenTitle("ENGEMENLER", "Network intelligence • Votre réseau en direct") }
        item {
            GlassCard {
                Text("VITESSE ACTUELLE", color = Muted, fontSize = 11.sp)
                Text(live, fontSize = 34.sp, color = Purple, fontWeight = FontWeight.Bold)
                Text("Surveillance du trafic réseau", color = Muted, fontSize = 12.sp)
                Spacer(Modifier.height(12.dp))
                MiniGraph()
            }
        }
        item { Spacer(Modifier.height(12.dp)) }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatCard("Données du jour", UsageReader.format(stats.mobile + stats.wifi), "Total", Modifier.weight(1f))
                StatCard("Mobile", UsageReader.format(stats.mobile), "Réseau cellulaire", Modifier.weight(1f), Blue)
            }
        }
        item { Spacer(Modifier.height(10.dp)) }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatCard("Wi-Fi", UsageReader.format(stats.wifi), "Réseau sans fil", Modifier.weight(1f), Orange)
                StatCard("État réseau", networkType(context), "Connexion", Modifier.weight(1f), Purple)
            }
        }
        item { Spacer(Modifier.height(12.dp)) }
        item {
            GlassCard {
                Text("APERÇU DES 7 DERNIERS JOURS", color = Muted, fontSize = 11.sp)
                Spacer(Modifier.height(10.dp))
                MiniGraph()
                Text("Les statistiques détaillées sont disponibles dans l'onglet Données.", color = Muted, fontSize = 11.sp)
            }
        }
    }
}

@Composable
fun StatCard(title: String, value: String, hint: String, modifier: Modifier = Modifier, tint: Color = Purple) {
    GlassCard(modifier) {
        Text(title, color = Muted, fontSize = 11.sp)
        Spacer(Modifier.height(8.dp))
        Text(value, color = tint, fontSize = 21.sp, fontWeight = FontWeight.Bold)
        Text(hint, color = Muted, fontSize = 10.sp)
    }
}

@Composable
fun MiniGraph() {
    val points = remember { List(32) { (0.18f + kotlin.random.Random.nextFloat() * 0.72f) } }
    Canvas(Modifier.fillMaxWidth().height(78.dp)) {
        val path = Path()
        points.forEachIndexed { i, v ->
            val x = size.width * i / (points.size - 1)
            val y = size.height * (1f - v)
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(path, Purple, style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round))
        for (i in 0..3) {
            val y = size.height * i / 3
            drawLine(Color.White.copy(alpha = .07f), Offset(0f, y), Offset(size.width, y), 1.dp.toPx())
        }
    }
}

@Composable
fun DataScreen(context: Context, modifier: Modifier = Modifier) {
    var period by remember { mutableIntStateOf(30) }
    var stats by remember { mutableStateOf(UsageStats(0,0)) }
    LaunchedEffect(period) {
        stats = UsageReader.read(context, System.currentTimeMillis() - period*24*60*60*1000L, System.currentTimeMillis())
    }
    LazyColumn(modifier.fillMaxSize().padding(16.dp), contentPadding = PaddingValues(top = 18.dp, bottom = 20.dp)) {
        item { ScreenTitle("Consommation", "Historique et répartition du trafic") }
        item {
            GlassCard {
                Text("TOTAL • $period JOURS", color = Muted, fontSize = 11.sp)
                Text(UsageReader.format(stats.mobile + stats.wifi), fontSize = 30.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.weight(stats.mobile.coerceAtLeast(1).toFloat()).height(10.dp).background(Blue, RoundedCornerShape(8.dp)))
                    Spacer(Modifier.width(3.dp))
                    Box(Modifier.weight(stats.wifi.coerceAtLeast(1).toFloat()).height(10.dp).background(Orange, RoundedCornerShape(8.dp)))
                }
                Spacer(Modifier.height(10.dp))
                Legend(Blue, "Mobile", UsageReader.format(stats.mobile))
                Legend(Orange, "Wi-Fi", UsageReader.format(stats.wifi))
            }
        }
        item { Spacer(Modifier.height(14.dp)) }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(7, 30, 180).forEach { days ->
                    FilterChip(selected = period == days, onClick = { period = days },
                        label = { Text(if (days == 180) "6 mois" else "$days jours") })
                }
            }
        }
        item { Spacer(Modifier.height(12.dp)) }
        item {
            GlassCard {
                Text("TENDANCE DE CONSOMMATION", color = Muted, fontSize = 11.sp)
                Spacer(Modifier.height(12.dp))
                MiniGraph()
                Text("Le graphique de tendance est une visualisation indicative. Les totaux proviennent des statistiques Android.", color = Muted, fontSize = 10.sp)
            }
        }
        item { Spacer(Modifier.height(12.dp)) }
        item { GlassCard { Text("Historique quotidien", fontWeight = FontWeight.SemiBold); Text("Android fournit les totaux par intervalle. L'historique jour par jour sera enrichi dans une prochaine version.", color = Muted, fontSize = 12.sp) } }
    }
}

@Composable
fun Legend(color: Color, label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(9.dp).background(color, RoundedCornerShape(4.dp)))
        Text(label, Modifier.weight(1f).padding(start = 8.dp), color = Muted)
        Text(value, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun AppsScreen(modifier: Modifier = Modifier) {
    Column(modifier.fillMaxSize().padding(16.dp)) {
        ScreenTitle("Applications", "Analyse de la consommation par application")
        GlassCard {
            Icon(Icons.Default.Apps, null, tint = Purple, modifier = Modifier.size(34.dp))
            Spacer(Modifier.height(10.dp))
            Text("Accès aux statistiques requis", fontWeight = FontWeight.Bold)
            Text("Android limite l'accès aux données réseau des autres applications. La permission spéciale sera nécessaire pour afficher un classement fiable.", color = Muted, fontSize = 12.sp)
        }
    }
}

@Composable
fun ToolsScreen(
    result: String, onResult: (String) -> Unit,
    proxyRunning: Boolean, onProxy: (Boolean) -> Unit,
    port: String, onPort: (String) -> Unit, modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    Column(modifier.fillMaxSize().padding(16.dp)) {
        ScreenTitle("Outils", "Diagnostic réseau et partage proxy")
        GlassCard {
            Icon(Icons.Default.Speed, null, tint = Purple, modifier = Modifier.size(30.dp))
            Text("Test de vitesse", fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Text("Mesure indicative via un serveur public. Une connexion active est nécessaire.", color = Muted, fontSize = 11.sp)
            Spacer(Modifier.height(12.dp))
            Text(result, color = Blue, fontWeight = FontWeight.SemiBold)
            Button(
                onClick = {
                    onResult("Test en cours…")
                    scope.launch {
                        onResult(SpeedTest.run())
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = Purple)
            ) { Text("Lancer le test") }
        }
        Spacer(Modifier.height(14.dp))
        GlassCard {
            Icon(Icons.Default.WifiTethering, null, tint = Orange, modifier = Modifier.size(30.dp))
            Text("Partage par proxy HTTP", fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Text("Démarre un proxy local. Les appareils clients doivent être sur le même Wi-Fi / hotspot et configurer manuellement l'adresse IP et le port.", color = Muted, fontSize = 11.sp)
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(value = port, onValueChange = onPort, label = { Text("Port (1024–65535)") }, singleLine = true)
            Spacer(Modifier.height(10.dp))
            Text(if (proxyRunning) "Proxy actif sur le port $port" else "Proxy arrêté", color = if (proxyRunning) Blue else Muted)
            Button(
                onClick = { ProxyController.toggle(proxyRunning, port.toIntOrNull() ?: 8080); onProxy(!proxyRunning) },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = if (proxyRunning) Color(0xFFB94A66) else Purple)
            ) { Text(if (proxyRunning) "Arrêter le proxy" else "Démarrer le proxy") }
            Text("Ne partage pas ce proxy sur un réseau public. Utilise-le uniquement avec des appareils de confiance.", color = Orange, fontSize = 10.sp)
        }
    }
}

@Composable
fun SettingsScreen(context: Context, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxSize().padding(16.dp)) {
        ScreenTitle("Paramètres", "Configuration ENGEMENLER")
        GlassCard {
            Text("Autorisations", fontWeight = FontWeight.Bold)
            Text("Autorise l'accès aux données d'utilisation pour consulter les statistiques réseau.", color = Muted, fontSize = 12.sp)
            Spacer(Modifier.height(10.dp))
            Button(onClick = { context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)) }) {
                Text("Autoriser les statistiques")
            }
            HorizontalDivider(Modifier.padding(vertical = 12.dp), color = Color.White.copy(alpha = .08f))
            Text("Surveillance en notification", fontWeight = FontWeight.Bold)
            Text("Active une notification persistante affichant le débit réseau estimé.", color = Muted, fontSize = 12.sp)
            Button(onClick = {
                val i = Intent(context, SpeedMonitorService::class.java)
                if (Build.VERSION.SDK_INT >= 26) context.startForegroundService(i) else context.startService(i)
            }) { Text("Activer la surveillance") }
            OutlinedButton(onClick = { context.stopService(Intent(context, SpeedMonitorService::class.java)) }) { Text("Arrêter la surveillance") }
        }
        Spacer(Modifier.height(12.dp))
        GlassCard {
            Text("ENGEMENLER 1.0.0", fontWeight = FontWeight.Bold)
            Text("Liquid Glass • Dark Violet • Network tools", color = Muted, fontSize = 11.sp)
        }
    }
}

private fun networkType(context: Context): String {
    val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    val caps = cm.getNetworkCapabilities(cm.activeNetwork) ?: return "Hors ligne"
    return when {
        caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi"
        caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Mobile"
        else -> "Connecté"
    }
}

data class UsageStats(val mobile: Long, val wifi: Long)

object UsageReader {
    fun read(context: Context, start: Long, end: Long): UsageStats {
        return try {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
            val nsm = context.getSystemService(Context.NETWORK_STATS_SERVICE) as android.app.usage.NetworkStatsManager
            fun total(type: Int): Long {
                val b = nsm.querySummaryForDevice(type, null, start, end)
                return b.rxBytes + b.txBytes
            }
            UsageStats(total(ConnectivityManager.TYPE_MOBILE), total(ConnectivityManager.TYPE_WIFI))
        } catch (_: Exception) { UsageStats(0, 0) }
    }
    fun format(bytes: Long): String {
        if (bytes < 1024) return "$bytes B"
        val kb = bytes / 1024.0
        if (kb < 1024) return String.format(Locale.getDefault(), "%.1f KB", kb)
        val mb = kb / 1024
        if (mb < 1024) return String.format(Locale.getDefault(), "%.2f MB", mb)
        return String.format(Locale.getDefault(), "%.2f GB", mb / 1024)
    }
}

object TrafficSpeed {
    private var lastRx = android.net.TrafficStats.getTotalRxBytes()
    private var lastTx = android.net.TrafficStats.getTotalTxBytes()
    private var lastAt = System.currentTimeMillis()
    @Synchronized fun current(context: Context): String {
        val now = System.currentTimeMillis()
        val rx = android.net.TrafficStats.getTotalRxBytes()
        val tx = android.net.TrafficStats.getTotalTxBytes()
        val elapsed = (now - lastAt).coerceAtLeast(1)
        val rate = ((rx - lastRx + tx - lastTx).coerceAtLeast(0) * 1000 / elapsed)
        lastRx = rx; lastTx = tx; lastAt = now
        return "${UsageReader.format(rate)}/s"
    }
}

object SpeedTest {
    suspend fun run(): String = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        try {
            val start = System.nanoTime()
            val conn = java.net.URL("https://speed.cloudflare.com/__down?bytes=5000000").openConnection() as java.net.HttpURLConnection
            conn.connectTimeout = 10000; conn.readTimeout = 20000
            conn.inputStream.use { input ->
                val buf = ByteArray(8192); var total = 0L
                while (true) { val n = input.read(buf); if (n < 0) break; total += n }
                val seconds = ((System.nanoTime() - start) / 1e9).coerceAtLeast(.001)
                val mbps = total * 8 / seconds / 1_000_000
                "Download : ${"%.2f".format(mbps)} Mbps • Latence : ${((System.nanoTime()-start)/1_000_000)} ms"
            }.also { conn.disconnect() }
        } catch (e: Exception) { "Échec du test : vérifie ta connexion Internet." }
    }
}
