package com.colortell.app.feature.library

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.colortell.app.core.color.hexToRgb
import com.colortell.app.core.color.rgbToCmyk
import com.colortell.app.core.color.rgbToLab
import com.colortell.app.data.colorbook.ColorEntry
import com.colortell.app.ui.components.ColorChip

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryScreen(onNavigate: (String) -> Unit = {}) {
    val vm: LibraryViewModel = viewModel()

    Column(Modifier.fillMaxSize().padding(16.dp)) {
        OutlinedTextField(
            value = vm.query,
            onValueChange = { vm.query = it },
            placeholder = { Text("搜索颜色名称 / 拼音 / HEX") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(8.dp))

        if (vm.query.isBlank()) {
            ScrollableTabRow(selectedTabIndex = vm.selectedBook) {
                vm.books.forEachIndexed { i, book ->
                    Tab(
                        selected = vm.selectedBook == i,
                        onClick = { vm.selectedBook = i },
                        text = { Text(book.bookName) },
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            ColorGrid(
                colors = vm.books[vm.selectedBook].colors.map { it.hex },
                onPick = { hex -> vm.detail = vm.books[vm.selectedBook].colors.first { it.hex == hex } },
                modifier = Modifier.weight(1f),
            )
        } else {
            val results = vm.searchResults
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f),
            ) {
                items(results) { (book, entry) ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        ColorChip(entry.hex, size = 40.dp, onClick = { vm.detail = entry })
                        Column(Modifier.weight(1f)) {
                            Text(entry.name, style = MaterialTheme.typography.bodyMedium)
                            Text(
                                "${book.bookName} · ${entry.hex}",
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                    }
                }
                if (results.isEmpty()) item { Text("未找到匹配的颜色") }
            }
        }
    }

    vm.detail?.let { entry ->
        ColorDetailSheet(
            entry,
            onDismiss = { vm.detail = null },
            onUse = { vm.setAsCurrent(entry.hex) },
        )
    }
}

@Composable
private fun ColorGrid(
    colors: List<String>,
    onPick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(modifier) {
        items(colors.chunked(6)) { row ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(vertical = 4.dp),
            ) {
                row.forEach { hex ->
                    ColorChip(hex, size = 48.dp, onClick = { onPick(hex) })
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ColorDetailSheet(
    entry: ColorEntry,
    onDismiss: () -> Unit,
    onUse: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                ColorChip(entry.hex, size = 64.dp)
                Column {
                    Text(entry.name, style = MaterialTheme.typography.titleLarge)
                    if (entry.alias.isNotBlank()) {
                        Text(entry.alias, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            val rgb = hexToRgb(entry.hex)
            val lab = rgbToLab(rgb)
            val cmyk = rgbToCmyk(rgb)
            Text("HEX：${entry.hex}")
            Text("RGB：${rgb.r}, ${rgb.g}, ${rgb.b}")
            Text("Lab：%.1f, %.1f, %.1f".format(lab.l, lab.a, lab.b))
            Text("CMYK：%.0f%%, %.0f%%, %.0f%%, %.0f%%".format(cmyk.c * 100, cmyk.m * 100, cmyk.y * 100, cmyk.k * 100))
            Button(
                onClick = { onUse(); onDismiss() },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("设为当前颜色")
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}
