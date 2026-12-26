package com.androidvirtualmaster

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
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
        var tab by remember { mutableIntStateOf(0) }
        var ram by remember { mutableFloatStateOf(prefs().getFloat("ram", 1536f)) }
        Scaffold(containerColor = Color(0xFF0D101A), bottomBar = {
            NavigationBar {
                listOf("📱" to "Cihazlar", "🖥" to "Ekran", "⚙" to "Ayarlar", "⌨" to "Terminal").forEachIndexed { i, (icon, name) ->
                    NavigationBarItem(tab == i, { tab = i }, { Text(icon, fontSize = 20.sp) }, label = { Text(name) })
                }
            }
        }) { pad ->
            Column(Modifier.padding(pad).fillMaxSize().verticalScroll(rememberScrollState()).padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)) {
                when (tab) {
                    0 -> Devices(ram.toInt()) { tab = 1 }
                    1 -> Screen()
                    2 -> Settings(ram) { ram = it; prefs().edit().putFloat("ram", it).apply() }
                    else -> Terminal()
                }
            }
        }
    }

    private fun prefs() = getSharedPreferences("avm", MODE_PRIVATE)

    @Composable
    private fun Devices(ram: Int, openScreen: () -> Unit) {
        Text("Android Virtual Master", fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Column(Modifier.fillMaxWidth()
            .background(Brush.linearGradient(listOf(Color(0xFF2B4EDB), Color(0xFF6A3BD1))), RoundedCornerShape(24.dp))
            .padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Android 5.0", fontSize = 30.sp, fontWeight = FontWeight.Bold, color = Color.White)
            Text(Vm.busy ?: if (Vm.running) "Çalışıyor" else if (!Vm.installed) "Kurulu değil" else if (Vm.saved) "Uykuda" else "Kapalı", color = Color.White)
            val white = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color(0xFF2B4EDB))
            Button(enabled = Vm.busy == null, colors = white, onClick = {
                if (!Vm.installed) Vm.install(applicationContext)
                else { if (!Vm.running) Vm.start(applicationContext, ram); openScreen() }
            }) { Text(if (!Vm.installed) "İndir ve kur" else if (Vm.running) "Ekrana git" else if (Vm.saved) "Devam et" else "Başlat") }
            if (Vm.running) {
                Button(enabled = Vm.busy == null && Vm.stage == Vm.stages.size, colors = white,
                    onClick = { Vm.sleep(applicationContext, ram) }) { Text("Uyut (hızlı açılış için)") }
                TextButton(onClick = { Vm.stop() }) { Text("Tamamen kapat", color = Color.White) }
            }
            if (Vm.note.isNotEmpty()) Text(Vm.note, color = Color.White, fontSize = 12.sp)
        }
        Panel("Açılış aşamaları") { Vm.stages.forEachIndexed { i, s -> Text((if (Vm.stage > i) "✅ " else "⬜ ") + s) } }
    }

    @Composable
    private fun Screen() {
        val bmp = Vm.frame
        if (bmp == null) {
            Text(if (Vm.running) "Görüntü bekleniyor…" else "Cihaz kapalı. Cihazlar sekmesinden başlat.")
            return
        }
        Image(bmp.asImageBitmap(), "Sanal Android", Modifier.fillMaxWidth().aspectRatio(0.6f).pointerInput(Unit) {
            var from = Offset.Zero; var to = Offset.Zero
            fun x(o: Offset) = (o.x * 480 / size.width).toInt()
            fun y(o: Offset) = (o.y * 800 / size.height).toInt()
            awaitEachGesture {
                val down = awaitFirstDown(); down.consume(); from = down.position; to = from
                while (true) {
                    val c = awaitPointerEvent().changes.first(); c.consume(); to = c.position
                    if (!c.pressed) break
                }
                if ((to - from).getDistance() < 40f) Vm.send("input tap ${x(from)} ${y(from)}")
                else Vm.send("input swipe ${x(from)} ${y(from)} ${x(to)} ${y(to)} 300")
            }
        })
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            listOf("◀" to 4, "●" to 3, "■" to 187, "Uyandır" to 224).forEach { (t, k) ->
                TextButton(onClick = { Vm.send("input keyevent $k") }) { Text(t, fontSize = 18.sp) }
            }
        }
    }

    @Composable
    private fun Settings(ram: Float, setRam: (Float) -> Unit) {
        var test by remember { mutableStateOf("") }
        var confirmDelete by remember { mutableStateOf(false) }
        Panel("RAM: ${ram.toInt()} MB") {
            Slider(ram, setRam, valueRange = 1024f..3072f, steps = 3, enabled = !Vm.running)
            Text("RAM değişirse kayıtlı uyku durumu kullanılmaz.", fontSize = 12.sp)
        }
        Panel("Araçlar") {
            OutlinedButton(onClick = {
                test = "Bekle…"
                thread { val r = EngineTest.run(applicationContext); runOnUiThread { test = r } }
            }, enabled = !Vm.running) { Text("Motoru test et") }
            if (test.isNotEmpty()) Text(test, fontSize = 12.sp)
            if (Vm.installed) OutlinedButton(onClick = {
                if (confirmDelete) { Vm.delete(applicationContext); confirmDelete = false } else confirmDelete = true
            }) { Text(if (confirmDelete) "Emin misin? Tekrar dokun" else "Sanal cihazı sil") }
        }
    }

    @Composable
    private fun Terminal() {
        var command by remember { mutableStateOf("ps") }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(command, { command = it }, Modifier.weight(1f), singleLine = true)
            Button(enabled = Vm.running, onClick = { Vm.send(command) }) { Text("Gönder") }
        }
        Box(Modifier.fillMaxWidth().height(420.dp).background(Color.Black, RoundedCornerShape(10.dp))
            .padding(8.dp).verticalScroll(rememberScrollState(), reverseScrolling = true)) {
            Text(Vm.log.ifEmpty { "Henüz çıktı yok" }, color = Color(0xFF7CFFA0), fontSize = 10.sp, fontFamily = FontFamily.Monospace)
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
