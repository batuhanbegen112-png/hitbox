package com.androidvirtualmaster

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.androidvirtualmaster.engine.EngineTest
import com.androidvirtualmaster.engine.Vm
import kotlin.concurrent.thread

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        Vm.refresh(this)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(primary = Color(0xFF5B8CFF), surface = Color(0xFF171C2B))) {
                Surface(Modifier.fillMaxSize(), color = Color(0xFF0D101A)) { Home() }
            }
        }
    }

    @Composable
    private fun Home() {
        var ram by remember { mutableFloatStateOf(1536f) }
        var command by remember { mutableStateOf("ps") }
        var test by remember { mutableStateOf("") }
        var confirmDelete by remember { mutableStateOf(false) }
        Column(Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text("Android Virtual Master", fontSize = 22.sp, fontWeight = FontWeight.Bold)

            Column(Modifier.fillMaxWidth()
                .background(Brush.linearGradient(listOf(Color(0xFF2B4EDB), Color(0xFF6A3BD1))), RoundedCornerShape(24.dp))
                .padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Android 5.0", fontSize = 30.sp, fontWeight = FontWeight.Bold, color = Color.White)
                Text(Vm.busy ?: if (Vm.running) "Çalışıyor" else if (Vm.installed) "Hazır" else "Kurulu değil", color = Color.White)
                Button(
                    enabled = Vm.busy == null,
                    colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color(0xFF2B4EDB)),
                    onClick = {
                        if (!Vm.installed) Vm.install(applicationContext)
                        else if (Vm.running) Vm.stop() else Vm.start(applicationContext, ram.toInt())
                    }) { Text(if (!Vm.installed) "İndir ve kur" else if (Vm.running) "Durdur" else "Başlat") }
                Text("Deneme sürümü: sanal ekran henüz yok, açılış aşağıda yazı olarak izlenir. İmaj doğrudan Google’dan iner ve Android SDK lisansına tabidir.",
                    color = Color.White.copy(alpha = .8f), fontSize = 12.sp)
            }

            Panel("Açılış aşamaları") {
                Vm.stages.forEachIndexed { i, s ->
                    Text((if (Vm.stage > i) "✅ " else "⬜ ") + s)
                }
            }

            Panel("RAM: ${ram.toInt()} MB") {
                Slider(ram, { ram = it }, valueRange = 1024f..3072f, steps = 3, enabled = !Vm.running)
            }

            Panel("Misafir terminali") {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(command, { command = it }, Modifier.weight(1f), singleLine = true)
                    Button(enabled = Vm.running, onClick = { Vm.send(command) }) { Text("Gönder") }
                }
                Box(Modifier.fillMaxWidth().height(260.dp).background(Color.Black, RoundedCornerShape(10.dp))
                    .padding(8.dp).verticalScroll(rememberScrollState(), reverseScrolling = true)) {
                    Text(Vm.log.ifEmpty { "Henüz çıktı yok" }, color = Color(0xFF7CFFA0), fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace)
                }
            }

            Panel("Araçlar") {
                OutlinedButton(onClick = {
                    test = "Bekle…"
                    thread { val r = EngineTest.run(applicationContext); runOnUiThread { test = r } }
                }) { Text("Motoru test et") }
                if (test.isNotEmpty()) Text(test, fontSize = 12.sp)
                if (Vm.installed) OutlinedButton(onClick = {
                    if (confirmDelete) { Vm.delete(applicationContext); confirmDelete = false } else confirmDelete = true
                }) { Text(if (confirmDelete) "Emin misin? Tekrar dokun" else "Sanal cihazı sil") }
            }
        }
    }

    @Composable
    private fun Panel(title: String, content: @Composable ColumnScope.() -> Unit) {
        Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(title, fontWeight = FontWeight.Bold)
                content()
            }
        }
    }

    override fun onDestroy() {
        if (isFinishing) Vm.stop()
        super.onDestroy()
    }
}
