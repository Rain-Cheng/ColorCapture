package com.colortell.app.feature.tools

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.colortell.app.core.color.deltaEInterpretation
import com.colortell.app.ui.components.ColorChip

private fun String.isValidHexColor(): Boolean =
    matches(Regex("^#[0-9A-Fa-f]{6}$"))

@Composable
fun ToolsScreen(onNavigate: (String) -> Unit = {}) {
    val vm: ToolsViewModel = viewModel()

    Column(
        Modifier.fillMaxSize().padding(16.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ConverterCard(vm)
        DeltaECard(vm)
        NearestCard(vm)
    }
}

@Composable
private fun ConverterCard(vm: ToolsViewModel) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("色值转换", style = MaterialTheme.typography.titleMedium)
            Row(verticalAlignment = Alignment.CenterVertically) {
                ColorChip(vm.hexField.takeIf { it.isValidHexColor() } ?: "#000000", size = 48.dp)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    FieldRow("HEX", vm.hexField) { vm.onFieldEdit(EditSource.HEX, it) }
                    FieldRow("RGB", vm.rgbField) { vm.onFieldEdit(EditSource.RGB, it) }
                }
            }
            FieldRow("Lab", vm.labField) { vm.onFieldEdit(EditSource.LAB, it) }
            FieldRow("LCH", vm.lchField) { vm.onFieldEdit(EditSource.LCH, it) }
            FieldRow("CMYK%", vm.cmykField) { vm.onFieldEdit(EditSource.CMYK, it) }
            FieldRow("HSV", vm.hsvField) { vm.onFieldEdit(EditSource.HSV, it) }
            FieldRow("HSL", vm.hslField) { vm.onFieldEdit(EditSource.HSL, it) }
        }
    }
}

@Composable
private fun FieldRow(label: String, value: String, onChange: (String) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.labelMedium, modifier = Modifier.width(64.dp))
        OutlinedTextField(value = value, onValueChange = onChange, singleLine = true, modifier = Modifier.fillMaxWidth())
    }
}

@Composable
private fun DeltaECard(vm: ToolsViewModel) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("色差计算", style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                ColorChip(vm.colorA.takeIf { it.isValidHexColor() } ?: "#000000")
                OutlinedTextField(vm.colorA, onValueChange = { vm.colorA = it.uppercase() }, singleLine = true, modifier = Modifier.weight(1f))
                ColorChip(vm.colorB.takeIf { it.isValidHexColor() } ?: "#000000")
                OutlinedTextField(vm.colorB, onValueChange = { vm.colorB = it.uppercase() }, singleLine = true, modifier = Modifier.weight(1f))
            }
            vm.deltaEResult()?.let { (de2000, de76) ->
                Text("ΔE2000：%.2f · ΔE76：%.2f".format(de2000, de76))
                Text(deltaEInterpretation(de2000), style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
private fun NearestCard(vm: ToolsViewModel) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("最接近的色库颜色", style = MaterialTheme.typography.titleMedium)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ColorChip(vm.queryColor.takeIf { it.isValidHexColor() } ?: "#000000")
                OutlinedTextField(vm.queryColor, onValueChange = { vm.queryColor = it.uppercase() }, singleLine = true, modifier = Modifier.weight(1f))
                Button(onClick = { vm.findNearest() }) { Text("查找") }
            }
            vm.nearest.forEach { (dE, bookName, entry) ->
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ColorChip(entry.hex, size = 36.dp)
                    Column(Modifier.weight(1f)) {
                        Text(entry.name, style = MaterialTheme.typography.bodyMedium)
                        Text("$bookName · ${entry.hex} · ΔE %.2f".format(dE), style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}
