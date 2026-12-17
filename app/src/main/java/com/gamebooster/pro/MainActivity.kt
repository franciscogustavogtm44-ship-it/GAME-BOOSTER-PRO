package com.gamebooster.pro

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.BatteryManager
import android.os.Bundle
import android.os.Build
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Bg = Color(0xFF080D12)
private val Panel = Color(0xFF121D26)
private val Neon = Color(0xFF39F58A)
private val Muted = Color(0xFF9BAAB5)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { BoosterApp(this) }
    }
}

data class DeviceStats(val ramFreeMb: Long, val ramTotalMb: Long, val battery: Int, val tempC: Float, val network: String)

private fun readStats(context: Context): DeviceStats {
    val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
    val mi = ActivityManager.MemoryInfo()
    am.getMemoryInfo(mi)
    val bm = context.getSystemService(Context.BATTERY_SERVICE) as BatteryManager
    val battery = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY).coerceIn(0, 100)
    val intent = context.registerReceiver(null, android.content.IntentFilter(Intent.ACTION_BATTERY_CHANGED))
    val temp = (intent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0) / 10f
    val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    val network = if (Build.VERSION.SDK_INT >= 23) {
        val n = cm.activeNetwork
        val caps = cm.getNetworkCapabilities(n)
        when {
            caps == null -> "Sem conexão"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi conectado"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Dados móveis"
            else -> "Conectado"
        }
    } else "Indisponível"
    return DeviceStats(mi.availMem / 1024 / 1024, mi.totalMem / 1024 / 1024, battery, temp, network)
}

@Composable
fun BoosterApp(context: Context) {
    var stats by remember { mutableStateOf(readStats(context)) }
    var selectedGame by remember { mutableStateOf("Free Fire") }
    var showTips by remember { mutableStateOf(false) }
    val games = listOf("Free Fire", "Free Fire MAX", "PUBG Mobile", "Call of Duty Mobile", "Outro jogo")

    MaterialTheme(colorScheme = darkColorScheme(
        background = Bg, surface = Panel, primary = Neon,
        onBackground = Color.White, onSurface = Color.White
    )) {
        Surface(color = Bg, modifier = Modifier.fillMaxSize()) {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
            FeatureCard(icon = "🎯", title = "Painel Flutuante In-Game", desc = "Hz Máximo, Limpeza de RAM e Sensi por Pixels (Realme C65)", action = "ATIVAR", onClick = { if (!android.provider.Settings.canDrawOverlays(context)) { context.startActivity(android.content.Intent(android.provider.Settings.ACTION_MANAGE_OVERLAY_PERMISSION, android.net.Uri.parse("package:${context.packageName}"))) } else { val srv = android.content.Intent(context, FloatingBoosterService::class.java); if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) context.startForegroundService(srv) else context.startService(srv) } })
        }
        item {
                    Text("🎮 GAME BOOSTER PRO", color = Neon, fontSize = 25.sp)
                    Text("CENTRAL DE DESEMPENHO • ANDROID", color = Muted, fontSize = 11.sp)
                }
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(18.dp)) {
                        Column(Modifier.padding(16.dp)) {
                            Text("STATUS DO DISPOSITIVO", color = Neon, fontSize = 13.sp)
                            Spacer(Modifier.height(12.dp))
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Stat("RAM livre", "${stats.ramFreeMb} MB")
                                Stat("Bateria", "${stats.battery}%")
                                Stat("Temperatura", "${"%.1f".format(stats.tempC)}°C")
                            }
                            Spacer(Modifier.height(10.dp))
                            Text("Rede: ${stats.network}", color = Muted, fontSize = 13.sp)
                            Text("Leitura informativa; valores variam conforme o Android.", color = Muted, fontSize = 10.sp)
                            Spacer(Modifier.height(12.dp))
                            Button(
                                onClick = { stats = readStats(context) },
                                colors = ButtonDefaults.buttonColors(containerColor = Neon, contentColor = Color.Black)
                            ) { Text("ATUALIZAR DIAGNÓSTICO") }
                        }
                    }
                }
                item {
                    SectionTitle("PERFIL DE JOGO")
                    Card(colors = CardDefaults.cardColors(containerColor = Panel)) {
                        Column(Modifier.padding(14.dp)) {
                            Text("Escolha o jogo", color = Muted, fontSize = 12.sp)
                            games.forEach { game ->
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    RadioButton(selected = selectedGame == game, onClick = { selectedGame = game }, colors = RadioButtonDefaults.colors(selectedColor = Neon))
                                    Text(game)
                                }
                            }
                            Text("O perfil reúne recomendações seguras. Ele não altera arquivos internos do jogo.", color = Muted, fontSize = 11.sp)
                        }
                    }
                }
                item {
                    SectionTitle("CENTRAL DE OTIMIZAÇÃO")
                    FeatureCard("⚡", "Preparar sessão", "Checklist rápido antes de jogar", "Ver recomendações") { showTips = !showTips }
                    if (showTips) {
                        Card(colors = CardDefaults.cardColors(containerColor = Panel)) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Tip("Feche aplicativos que você abriu e não está usando.")
                                Tip("Ative o modo Não Perturbe para evitar notificações.")
                                Tip("Se o aparelho estiver quente, faça uma pausa e deixe esfriar.")
                                Tip("Use uma conexão Wi-Fi estável ou sinal móvel forte.")
                                Tip("Mantenha o jogo e o Android atualizados.")
                                Tip("Evite jogar enquanto carrega se isso elevar a temperatura.")
                            }
                        }
                    }
                    FeatureCard("🎯", "Toque e controles", "Ajuste sensibilidade e HUD dentro do próprio jogo", "Orientações") {
                        showTips = true
                    }
                    FeatureCard("🖥️", "Tela, resolução e FPS", "Confira as opções oficiais de tela do aparelho", "Orientações") {
                        showTips = true
                    }
                    FeatureCard("🌐", "Conexão e ping", "Veja o tipo de rede conectada", "Atualizar") {
                        stats = readStats(context)
                    }
                    FeatureCard("🔋", "Bateria e temperatura", "Acompanhe os indicadores do dispositivo", "Atualizar") {
                        stats = readStats(context)
                    }
                    FeatureCard("🧠", "Memória RAM", "Consulte a memória disponível", "Atualizar") {
                        stats = readStats(context)
                    }
                }
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF1B2A22)), shape = RoundedCornerShape(16.dp)) {
                        Column(Modifier.padding(14.dp)) {
                            Text("ℹ️ SOBRE A OTIMIZAÇÃO SEGURA", color = Neon)
                            Spacer(Modifier.height(6.dp))
                            Text(
                                "O Android limita o que um app comum pode controlar. Este app não força 90/120 FPS, não muda DPI ou resolução sozinho, não encerra processos de outros apps e não promete reduzir ping. Essas ações dependem do aparelho, do jogo e das permissões do sistema.",
                                color = Color.White, fontSize = 12.sp
                            )
                        }
                    }
                }
                item {
                    Text("GAME BOOSTER PRO • versão 1.0", color = Muted, fontSize = 10.sp, modifier = Modifier.fillMaxWidth())
                }
            }
        }
    }
}

@Composable private fun Stat(label: String, value: String) {
    Column {
        Text(label, color = Muted, fontSize = 11.sp)
        Text(value, color = Neon, fontSize = 17.sp)
    }
}
@Composable private fun SectionTitle(t: String) {
    Text(t, color = Neon, fontSize = 15.sp, modifier = Modifier.padding(top = 4.dp))
}
@Composable private fun Tip(t: String) {
    Row(verticalAlignment = Alignment.Top) {
        Text("✓ ", color = Neon)
        Text(t, color = Color.White, fontSize = 12.sp)
    }
}
@Composable private fun FeatureCard(icon: String, title: String, desc: String, action: String, onClick: () -> Unit) {
    Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(15.dp), modifier = Modifier.padding(vertical = 4.dp)) {
        Row(Modifier.fillMaxWidth().padding(13.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(icon, fontSize = 25.sp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(title, color = Color.White)
                Text(desc, color = Muted, fontSize = 11.sp)
            }
            TextButton(onClick = onClick) { Text(action, color = Neon, fontSize = 11.sp) }
        }
    }
}
