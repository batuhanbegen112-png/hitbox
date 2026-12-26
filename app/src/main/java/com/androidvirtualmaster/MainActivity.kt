package com.androidvirtualmaster

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.fillMaxSize
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.androidvirtualmaster.engine.EngineState
import com.androidvirtualmaster.ui.HomeScreen
import com.androidvirtualmaster.ui.NewVmScreen
import com.androidvirtualmaster.vm.VmManager
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.androidvirtualmaster.engine.EngineTest

private sealed class Screen {
    data object Home : Screen()
    data object NewVm : Screen()
}

class MainActivity : ComponentActivity() {

    private lateinit var vmManager: VmManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        vmManager = VmManager(applicationContext)

        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    var screen by remember { mutableStateOf<Screen>(Screen.Home) }
                    val devices by vmManager.observeDevices().collectAsStateWithLifecycle(initialValue = emptyList())
                    val engineState by vmManager.engineState.collectAsStateWithLifecycle(
                        initialValue = EngineState.Idle
                    )

                    var testResult by remember { mutableStateOf<String?>(null) }
                    testResult?.let { msg ->
                        AlertDialog(
                            onDismissRequest = { testResult = null },
                            confirmButton = { TextButton(onClick = { testResult = null }) { Text("Tamam") } },
                            title = { Text("Motor testi") },
                            text = { Text(msg, Modifier.verticalScroll(rememberScrollState())) }
                        )
                    }

                    when (screen) {
                        is Screen.Home -> HomeScreen(
                            devices = devices,
                            engineState = engineState,
                            onTestEngine = {
                                testResult = "Çalışıyor, bekle…"
                                lifecycleScope.launch {
                                    testResult = withContext(Dispatchers.IO) { EngineTest.run(applicationContext) }
                                }
                            },
                            onCreateNew = { screen = Screen.NewVm },
                            onOpen = { device ->
                                lifecycleScope.launch {
                                    if (!device.imageDownloaded) {
                                        vmManager.downloadImageFor(device.id) { }
                                    }
                                    vmManager.start(device.id).onFailure {
                                        Toast.makeText(this@MainActivity, it.message, Toast.LENGTH_LONG).show()
                                    }
                                }
                            }
                        )
                        is Screen.NewVm -> NewVmScreen(
                            onConfirm = { name, version, ram, storage ->
                                lifecycleScope.launch {
                                    vmManager.createDevice(name, version, ram, storage)
                                    screen = Screen.Home
                                }
                            }
                        )
                    }
                }
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        lifecycleScope.launch { vmManager.stop() }
    }
}
