package com.androidvirtualmaster.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.androidvirtualmaster.data.SupportedAndroidVersion

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewVmScreen(
    onConfirm: (name: String, version: SupportedAndroidVersion, ramMb: Int, storageMb: Int) -> Unit
) {
    var name by remember { mutableStateOf("Sanal Android") }
    var selectedVersion by remember { mutableStateOf(SupportedAndroidVersion.ANDROID_9) }
    var ramMb by remember { mutableFloatStateOf(2048f) }
    var storageMb by remember { mutableFloatStateOf(8192f) }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        Text("Yeni Sanal Cihaz", style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(16.dp))

        OutlinedTextField(
            value = name, onValueChange = { name = it },
            label = { Text("Cihaz adı") }, modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(16.dp))
        Text("Android Sürümü", style = MaterialTheme.typography.titleMedium)
        Text(
            "Yalnızca gerçekten doğrulanmış imajı olan sürümler seçilebilir.",
            style = MaterialTheme.typography.bodySmall
        )
        Spacer(Modifier.height(8.dp))

        SupportedAndroidVersion.selectable().forEach { version ->
            VersionRow(
                version = version,
                selected = version == selectedVersion,
                available = true,
                onSelect = { selectedVersion = version }
            )
        }

        if (SupportedAndroidVersion.comingSoon().isNotEmpty()) {
            Spacer(Modifier.height(12.dp))
            Text(
                "Yakında eklenecek (henüz desteklenmiyor):",
                style = MaterialTheme.typography.bodySmall
            )
            SupportedAndroidVersion.comingSoon().forEach { version ->
                VersionRow(version = version, selected = false, available = false, onSelect = {})
            }
        }

        Spacer(Modifier.height(16.dp))
        Text("RAM: ${ramMb.toInt()} MB")
        Slider(value = ramMb, onValueChange = { ramMb = it }, valueRange = 512f..4096f, steps = 6)

        Text("Depolama: ${storageMb.toInt()} MB")
        Slider(value = storageMb, onValueChange = { storageMb = it }, valueRange = 2048f..32768f, steps = 14)

        Spacer(Modifier.height(24.dp))
        Button(
            onClick = { onConfirm(name, selectedVersion, ramMb.toInt(), storageMb.toInt()) },
            modifier = Modifier.fillMaxWidth()
        ) { Text("Oluştur") }
    }
}

@Composable
private fun VersionRow(
    version: SupportedAndroidVersion,
    selected: Boolean,
    available: Boolean,
    onSelect: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
    ) {
        RadioButton(selected = selected, onClick = onSelect, enabled = available)
        Column(Modifier.weight(1f)) {
            Text(version.displayName, style = MaterialTheme.typography.bodyLarge)
            Text(
                version.note,
                style = MaterialTheme.typography.bodySmall,
                color = if (available) MaterialTheme.colorScheme.onSurfaceVariant
                        else MaterialTheme.colorScheme.outline
            )
        }
    }
}
