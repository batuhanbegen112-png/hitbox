package com.androidvirtualmaster.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.androidvirtualmaster.data.VirtualDevice
import com.androidvirtualmaster.engine.EngineState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    devices: List<VirtualDevice>,
    engineState: EngineState,
    onTestEngine: () -> Unit,
    onCreateNew: () -> Unit,
    onOpen: (VirtualDevice) -> Unit
) {
    Scaffold(
        topBar = { TopAppBar(title = { Text("Android Virtual Master") }) },
        floatingActionButton = {
            FloatingActionButton(onClick = onCreateNew) {
                Icon(Icons.Default.Add, contentDescription = "Yeni sanal cihaz")
            }
        }
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize().padding(16.dp)) {

            EngineStatusBanner(engineState)
            Button(onClick = onTestEngine) { Text("Motoru test et") }

            Spacer(Modifier.height(12.dp))
            Text("Sanal Cihazlarım", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))

            if (devices.isEmpty()) {
                Text(
                    "Henüz sanal cihaz yok. Sağ alttaki + ile yeni bir tane oluştur.",
                    style = MaterialTheme.typography.bodyMedium
                )
            } else {
                LazyColumn {
                    items(devices) { device ->
                        VirtualDeviceCard(device = device, onClick = { onOpen(device) })
                        Spacer(Modifier.height(8.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun EngineStatusBanner(state: EngineState) {
    val (text, color) = when (state) {
        is EngineState.Idle -> "Motor boşta" to MaterialTheme.colorScheme.surfaceVariant
        is EngineState.Probing -> "Cihaz yetenekleri kontrol ediliyor…" to MaterialTheme.colorScheme.secondaryContainer
        is EngineState.Booting -> "Sanal Android açılıyor…" to MaterialTheme.colorScheme.secondaryContainer
        is EngineState.Running -> "Çalışıyor" to MaterialTheme.colorScheme.primaryContainer
        is EngineState.Stopping -> "Durduruluyor…" to MaterialTheme.colorScheme.secondaryContainer
        is EngineState.Failed -> "Hata: ${state.reason}" to MaterialTheme.colorScheme.errorContainer
    }
    Surface(color = color, shape = MaterialTheme.shapes.medium) {
        Text(text, Modifier.padding(12.dp), style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun VirtualDeviceCard(device: VirtualDevice, onClick: () -> Unit) {
    ElevatedCard(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Text(device.name, style = MaterialTheme.typography.titleMedium)
            Text(
                "${device.androidVersionId} · ${device.ramMb} MB RAM · ${device.storageMb} MB depolama",
                style = MaterialTheme.typography.bodySmall
            )
            if (device.rootEnabled) {
                Text(
                    "Misafir root: açık (yalnızca sanal sistemi etkiler)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.tertiary
                )
            }
            if (!device.imageDownloaded) {
                Text(
                    "İmaj henüz indirilmedi",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}
