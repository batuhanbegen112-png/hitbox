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

                    when (val current = screen) {
                        is Screen.Home -> HomeScreen(
                            devices = devices,
                            engineState = engineState,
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
